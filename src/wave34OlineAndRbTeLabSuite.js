/**
 * Sideline Family — Waves 13 & 14 of 100:
 * Wave 13: Offensive Line Slide Protection & Run-Blocking Lab
 *   1. Pass-Protection Slide Call Board (Half-Slide, Full-Slide, Big-on-Big, Play-Action Max)
 *   2. Run-Scheme Blocking Assignment Canvas (Inside Zone, Outside Zone, Power, Counter GT, Pin-Pull)
 *   3. Blitz Pickup ID Trainer (Mike Declaration & Hot-Route Sight-Adjust Visualizer)
 *   4. Center-QB Cadence & Silent-Count Snap Discipline Timer (crowd-noise road prep)
 *   5. Unit Sacks-Allowed, Stuffed-Run & 2nd-Level Climb Efficiency Ledger (starts at 0 + .CSV)
 *
 * Wave 14: Running Back Vision, Ball Security & Tight End Hybrid Lab
 *   6. RB Track & Cutback Read Diagrammer (Frontside A/B -> Bang, Bend, or Bounce)
 *   7. 5-Points-of-Pressure Ball-Security & Fumble-Free Snap Counter (starts at 0 + .CSV)
 *   8. RB Pass-Pro Scan Sequence Trainer (Inside-Out: A-Gap -> B-Gap -> Edge Peel)
 *   9. Tight End Y / H / F Alignment Dictionary (In-Line, Wing, Sniffer, Slot, Nub)
 *  10. Yards-After-Contact & Broken-Tackle Effort Ledger (starts at 0 + .CSV)
 *
 * Zero pre-filled fake stats: all snap reps, trench ledgers, ball-security streaks & YAContact start at 0.
 */

const KEY_OL_CADENCE = 'sideline_w34_ol_cadence_v1';
const KEY_OL_LEDGER = 'sideline_w34_ol_unit_ledger_v1';
const KEY_RB_BALLSEC = 'sideline_w34_rb_ballsec_v1';
const KEY_RB_YACONTACT = 'sideline_w34_rb_yacontact_v1';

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

function drawTrenchBackdrop(ctx, w, h, losY) {
  ctx.fillStyle = '#091B14';
  ctx.fillRect(0, 0, w, h);
  ctx.strokeStyle = 'rgba(255,255,255,0.1)';
  ctx.lineWidth = 1;
  for (let y = 26; y < h; y += 38) {
    ctx.beginPath();
    ctx.moveTo(0, y);
    ctx.lineTo(w, y);
    ctx.stroke();
  }
  ctx.strokeStyle = '#38BDF8';
  ctx.lineWidth = 2.4;
  ctx.setLineDash([8, 6]);
  ctx.beginPath();
  ctx.moveTo(16, losY);
  ctx.lineTo(w - 16, losY);
  ctx.stroke();
  ctx.setLineDash([]);
}

function drawArrow(ctx, x1, y1, x2, y2, color, w = 3) {
  ctx.strokeStyle = color;
  ctx.fillStyle = color;
  ctx.lineWidth = w;
  ctx.beginPath();
  ctx.moveTo(x1, y1);
  ctx.lineTo(x2, y2);
  ctx.stroke();
  const ang = Math.atan2(y2 - y1, x2 - x1);
  const head = 8.5;
  ctx.beginPath();
  ctx.moveTo(x2, y2);
  ctx.lineTo(x2 - head * Math.cos(ang - Math.PI / 6), y2 - head * Math.sin(ang - Math.PI / 6));
  ctx.lineTo(x2 - head * Math.cos(ang + Math.PI / 6), y2 - head * Math.sin(ang + Math.PI / 6));
  ctx.closePath();
  ctx.fill();
}

function drawDot(ctx, x, y, lbl, bg, r = 14) {
  ctx.beginPath();
  ctx.arc(x, y, r, 0, Math.PI * 2);
  ctx.fillStyle = bg;
  ctx.fill();
  ctx.strokeStyle = 'rgba(255,255,255,0.45)';
  ctx.lineWidth = 1.5;
  ctx.stroke();
  ctx.fillStyle = '#08111C';
  ctx.font = 'bold 10.5px sans-serif';
  ctx.textAlign = 'center';
  ctx.textBaseline = 'middle';
  ctx.fillText(lbl, x, y);
}

// ============================================================================
// W13.1 — PASS-PROTECTION SLIDE CALL BOARD
// ============================================================================
const PASS_PRO_CALLS = [
  {
    name: 'Half-Slide Left (6-Man)',
    rule: 'LT-LG-C Zone-Slide Left Gaps (A/B/C) • RG-RT Locked Man on 3T & DE • RB Scans Mike -> Edge Right.',
    mode: 'half',
  },
  {
    name: 'Full-Slide Jet Left (6-Man)',
    rule: 'All 5 OL Slide Left One Gap • RB Steps Up Hard to Protect Backside Right C-Gap End!',
    mode: 'full',
  },
  {
    name: '5-0 Big-on-Big (BOB)',
    rule: '4 Down Linemen Taken Man-to-Man by Tackles/Guards • Center + RB Dual-Read Mike & Will Inside-Out.',
    mode: 'bob',
  },
  {
    name: '7-Man Play-Action Max',
    rule: 'In-Line TE + Play-Fake RB Both Stay In -> Solid 7-Hat Wall Against Heavy Edge/Safety Pressure.',
    mode: 'max',
  },
];

function openOlPassProSlideModal(ctx) {
  const { openModal } = ctx;
  let idx = 0;
  const body = openModal(
    'O-Line Pass-Protection Slide Call Board',
    'Half-Slide • Full-Slide Jet • Big-on-Big • 7-Man Play-Action Max'
  );
  if (!body) return;

  function render() {
    const p = PASS_PRO_CALLS[idx];
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:flex;flex-wrap:wrap;gap:6px;">
          ${PASS_PRO_CALLS.map(
            (c, i) => `
            <button type="button" class="w34-pp-btn" data-i="${i}"
              style="padding:7px 12px;border-radius:999px;border:1px solid rgba(255,255,255,0.16);font-size:11.5px;font-weight:800;cursor:pointer;background:${
                i === idx ? '#FCC934' : '#0F172A'
              };color:${i === idx ? '#09111C' : '#E2E8F0'};">
              ${esc(c.name)}
            </button>`
          ).join('')}
        </div>

        <canvas id="w34-pp-cv" width="540" height="270" style="width:100%;border-radius:20px;border:1px solid rgba(255,255,255,0.14);"></canvas>

        <div style="background:rgba(15,23,42,0.86);border:1px solid rgba(252,201,52,0.34);border-radius:20px;padding:13px;">
          <div style="font-size:13px;font-weight:900;color:#FCC934;margin-bottom:4px;">${esc(p.name)}</div>
          <div style="font-size:12.5px;color:#E2E8F0;line-height:1.45;">${esc(p.rule)}</div>
        </div>
      </div>
    `;

    const cv = body.querySelector('#w34-pp-cv');
    if (cv) {
      const c = cv.getContext('2d');
      const w = cv.width;
      const h = cv.height;
      const los = h * 0.56;
      drawTrenchBackdrop(c, w, h, los);

      const ol = [
        { x: 0.3, lbl: 'LT' },
        { x: 0.4, lbl: 'LG' },
        { x: 0.5, lbl: 'C' },
        { x: 0.6, lbl: 'RG' },
        { x: 0.7, lbl: 'RT' },
      ];
      const dl = [
        { x: 0.25, y: 0.44, lbl: 'DE' },
        { x: 0.43, y: 0.44, lbl: '1T' },
        { x: 0.61, y: 0.44, lbl: '3T' },
        { x: 0.75, y: 0.44, lbl: 'DE' },
        { x: 0.37, y: 0.27, lbl: 'W' },
        { x: 0.56, y: 0.27, lbl: 'M' },
      ];

      dl.forEach((d) => drawDot(c, w * d.x, h * d.y, d.lbl, '#F87171'));
      ol.forEach((o) => drawDot(c, w * o.x, los + 18, o.lbl, '#38BDF8'));
      drawDot(c, w * 0.5, los + 68, 'QB', '#FCC934');
      drawDot(c, w * 0.58, los + 66, 'RB', '#50E39A');
      if (p.mode === 'max') drawDot(c, w * 0.8, los + 20, 'TE', '#38BDF8');

      if (p.mode === 'half') {
        [0.3, 0.4, 0.5].forEach((ox) => drawArrow(c, w * ox, los + 6, w * (ox - 0.05), los - 18, '#FCC934', 3.2));
        drawArrow(c, w * 0.6, los + 6, w * 0.61, h * 0.47, '#38BDF8', 3.2);
        drawArrow(c, w * 0.7, los + 6, w * 0.75, h * 0.47, '#38BDF8', 3.2);
        drawArrow(c, w * 0.58, los + 54, w * 0.56, h * 0.32, '#50E39A', 3.2);
      } else if (p.mode === 'full') {
        [0.3, 0.4, 0.5, 0.6, 0.7].forEach((ox) =>
          drawArrow(c, w * ox, los + 6, w * (ox - 0.06), los - 18, '#FCC934', 3.2)
        );
        drawArrow(c, w * 0.58, los + 54, w * 0.75, h * 0.48, '#50E39A', 3.5);
      } else if (p.mode === 'bob') {
        drawArrow(c, w * 0.3, los + 6, w * 0.25, h * 0.47, '#38BDF8', 3);
        drawArrow(c, w * 0.4, los + 6, w * 0.43, h * 0.47, '#38BDF8', 3);
        drawArrow(c, w * 0.6, los + 6, w * 0.61, h * 0.47, '#38BDF8', 3);
        drawArrow(c, w * 0.7, los + 6, w * 0.75, h * 0.47, '#38BDF8', 3);
        drawArrow(c, w * 0.5, los + 6, w * 0.37, h * 0.31, '#FCC934', 3);
        drawArrow(c, w * 0.58, los + 54, w * 0.56, h * 0.31, '#50E39A', 3);
      } else {
        [0.3, 0.4, 0.5, 0.6].forEach((ox) =>
          drawArrow(c, w * ox, los + 6, w * (ox - 0.05), los - 18, '#FCC934', 3)
        );
        drawArrow(c, w * 0.7, los + 6, w * 0.61, h * 0.47, '#38BDF8', 3);
        drawArrow(c, w * 0.8, los + 8, w * 0.75, h * 0.47, '#38BDF8', 3);
        drawArrow(c, w * 0.58, los + 54, w * 0.86, los - 14, '#50E39A', 3.4);
      }
    }

    body.querySelectorAll('.w34-pp-btn').forEach((b) => {
      b.addEventListener('click', () => {
        idx = Number(b.getAttribute('data-i') || 0);
        render();
      });
    });
  }

  render();
}

// ============================================================================
// W13.2 — RUN-SCHEME BLOCKING ASSIGNMENT CANVAS
// ============================================================================
const RUN_SCHEMES = [
  {
    name: 'Inside Zone Right',
    cue: 'Covered/Uncovered Combo Climbs (Ace & Deuce) to Mike/Will; QB Reads Unblocked Backside DE!',
    id: 'iz',
  },
  {
    name: 'Outside Zone (Wide Zone)',
    cue: 'Play-Side Reach Step Aiming Outside Armpit; Force Horizontal Stretch & Cut Crease Behind Flow.',
    id: 'oz',
  },
  {
    name: 'Power Right (Gap + Backside G Wrap)',
    cue: 'Frontside Down-Blocks + H-Back/FB Kickout on EMOL + Backside Guard Pull-and-Wrap for Playside LB!',
    id: 'power',
  },
  {
    name: 'Counter GT (Guard-Tackle Pull)',
    cue: 'Backside Guard Pulls Flat to Kick Out Frontside EMOL; Backside Tackle Wraps Tight Inside to Playside LB!',
    id: 'counter',
  },
  {
    name: 'Pin-Pull Sweep',
    cue: 'TE/Tackle Pin Down Inside Defenders; Center & Playside Guard Pull Outside to Seal Alley & Corner.',
    id: 'pinpull',
  },
];

function openOlRunSchemeCanvasModal(ctx) {
  const { openModal } = ctx;
  let idx = 3; // Counter GT default showcase
  const body = openModal(
    'O-Line Run-Scheme Blocking Assignment Canvas',
    'Inside Zone • Wide Zone • Power • Counter GT • Pin-Pull Trench Rules'
  );
  if (!body) return;

  function render() {
    const sc = RUN_SCHEMES[idx];
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:flex;flex-wrap:wrap;gap:6px;">
          ${RUN_SCHEMES.map(
            (r, i) => `
            <button type="button" class="w34-rs-btn" data-i="${i}"
              style="padding:7px 11px;border-radius:999px;border:1px solid rgba(255,255,255,0.16);font-size:11.5px;font-weight:800;cursor:pointer;background:${
                i === idx ? '#FCC934' : '#0F172A'
              };color:${i === idx ? '#09111C' : '#E2E8F0'};">
              ${esc(r.name.split('(')[0].trim())}
            </button>`
          ).join('')}
        </div>

        <canvas id="w34-rs-cv" width="540" height="270" style="width:100%;border-radius:20px;border:1px solid rgba(255,255,255,0.14);"></canvas>

        <div style="background:rgba(15,23,42,0.86);border:1px solid rgba(80,227,154,0.34);border-radius:20px;padding:13px;">
          <div style="font-size:13px;font-weight:900;color:#50E39A;margin-bottom:4px;">${esc(sc.name)}</div>
          <div style="font-size:12.5px;color:#E2E8F0;line-height:1.45;">${esc(sc.cue)}</div>
        </div>
      </div>
    `;

    const cv = body.querySelector('#w34-rs-cv');
    if (cv) {
      const c = cv.getContext('2d');
      const w = cv.width;
      const h = cv.height;
      const los = h * 0.56;
      drawTrenchBackdrop(c, w, h, los);

      const olX = [0.28, 0.39, 0.5, 0.61, 0.72];
      const olL = ['LT', 'LG', 'C', 'RG', 'RT'];
      drawDot(c, w * 0.24, h * 0.44, 'DE', '#F87171');
      drawDot(c, w * 0.44, h * 0.44, '1T', '#F87171');
      drawDot(c, w * 0.63, h * 0.44, '3T', '#F87171');
      drawDot(c, w * 0.78, h * 0.44, 'EML', '#F87171');
      drawDot(c, w * 0.42, h * 0.26, 'W', '#FB923C');
      drawDot(c, w * 0.6, h * 0.26, 'M', '#FB923C');

      olX.forEach((x, i) => drawDot(c, w * x, los + 18, olL[i], '#38BDF8'));
      drawDot(c, w * 0.5, los + 68, 'QB', '#FCC934');
      drawDot(c, w * 0.42, los + 68, 'RB', '#50E39A');

      if (sc.id === 'iz' || sc.id === 'oz') {
        const dx = sc.id === 'oz' ? 0.08 : 0.03;
        olX.forEach((x) => drawArrow(c, w * x, los + 6, w * (x + dx), h * 0.38, '#38BDF8', 3));
        drawArrow(c, w * 0.42, los + 56, w * (sc.id === 'oz' ? 0.84 : 0.57), h * 0.22, '#50E39A', 3.6);
      } else if (sc.id === 'counter') {
        // Frontside down blocks
        drawArrow(c, w * 0.72, los + 6, w * 0.63, h * 0.45, '#38BDF8', 3);
        drawArrow(c, w * 0.61, los + 6, w * 0.44, h * 0.45, '#38BDF8', 3);
        drawArrow(c, w * 0.5, los + 6, w * 0.24, h * 0.45, '#38BDF8', 3);
        // LG Kickout + LT Wrap
        drawArrow(c, w * 0.39, los + 26, w * 0.78, h * 0.46, '#FCC934', 3.4);
        drawArrow(c, w * 0.28, los + 32, w * 0.62, h * 0.28, '#FCC934', 3.4);
        drawArrow(c, w * 0.42, los + 56, w * 0.69, h * 0.2, '#50E39A', 3.6);
      } else if (sc.id === 'power') {
        drawDot(c, w * 0.68, los + 42, 'H', '#38BDF8');
        drawArrow(c, w * 0.68, los + 34, w * 0.78, h * 0.46, '#FCC934', 3.4);
        drawArrow(c, w * 0.39, los + 28, w * 0.62, h * 0.28, '#FCC934', 3.4);
        drawArrow(c, w * 0.42, los + 56, w * 0.68, h * 0.2, '#50E39A', 3.6);
      } else {
        drawDot(c, w * 0.82, los + 18, 'TE', '#38BDF8');
        drawArrow(c, w * 0.82, los + 6, w * 0.78, h * 0.45, '#38BDF8', 3);
        drawArrow(c, w * 0.72, los + 6, w * 0.63, h * 0.45, '#38BDF8', 3);
        drawArrow(c, w * 0.61, los + 28, w * 0.88, h * 0.34, '#FCC934', 3.4);
        drawArrow(c, w * 0.5, los + 28, w * 0.76, h * 0.28, '#FCC934', 3.4);
        drawArrow(c, w * 0.42, los + 56, w * 0.9, h * 0.22, '#50E39A', 3.6);
      }
    }

    body.querySelectorAll('.w34-rs-btn').forEach((b) => {
      b.addEventListener('click', () => {
        idx = Number(b.getAttribute('data-i') || 0);
        render();
      });
    });
  }

  render();
}

// ============================================================================
// W13.3 — BLITZ PICKUP ID TRAINER (MIKE DECLARATION & HOT SIGHT-ADJUST)
// ============================================================================
const BLITZ_PUZZLES = [
  {
    front: 'Over Front + Weak Nickel Cat Blitz (6 Rushers vs 6 Blockers)',
    options: ['ID #54 Mike (Strong Inside LB)', 'ID #23 Nickel Blitzer', 'ID #41 Will LB'],
    correctIdx: 2,
    explain:
      'Correct! Pointing #41 Will sets the 3-man OL slide weak toward Will + Edge while RG/RT lock frontside & RB picks up #54 Mike — if Nickel #23 also comes (7th rusher), QB throws HOT Slant behind #23!',
  },
  {
    front: 'Double A-Gap Mug Look (Sugar Walk-Up)',
    options: ['ID #55 Right Mug LB', 'ID #90 Left DE', 'ID #22 Deep Safety'],
    correctIdx: 0,
    explain:
      'Correct! Declaring #55 sets Center-LG-LT sliding to Left A-gap/B-gap/Edge while RG-RT fan right & RB steps straight up into #55 Right A-gap!',
  },
  {
    front: '3-4 Odd Bear + Strong Sam/SS Overload',
    options: ['ID #50 Nose Tackle', 'ID #44 Sam OLB (Slide Strong)', 'ID #31 Weak CB'],
    correctIdx: 1,
    explain:
      'Correct! Slide protection toward the 2-man strong overload (#44 Sam) and let QB hold HOT backside slant/hitch if weakside LB triggers!',
  },
];

function openBlitzPickupTrainerModal(ctx) {
  const { openModal } = ctx;
  let pIdx = 0;
  let picked = -1;
  const body = openModal(
    'O-Line & QB Blitz Pickup Mike-ID Trainer',
    'Declare the MIKE Point • Verify 6-Man Pickup & Unblocked HOT Sight-Adjust'
  );
  if (!body) return;

  function render() {
    const pz = BLITZ_PUZZLES[pIdx];
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:flex;gap:6px;">
          ${BLITZ_PUZZLES.map(
            (_, i) => `
            <button type="button" class="w34-bp-tab" data-i="${i}"
              style="flex:1;padding:8px;border-radius:999px;border:none;font-weight:900;font-size:12px;cursor:pointer;background:${
                i === pIdx ? '#FCC934' : '#0F172A'
              };color:${i === pIdx ? '#09111C' : '#CBD5E1'};">
              Blitz Look #${i + 1}
            </button>`
          ).join('')}
        </div>

        <div style="background:rgba(15,23,42,0.85);border:1px solid rgba(255,255,255,0.14);border-radius:22px;padding:15px;">
          <div style="font-size:11px;font-weight:900;color:#38BDF8;margin-bottom:6px;">PRE-SNAP PRESSURE LOOK</div>
          <div style="font-size:15px;font-weight:900;color:#F8FAFC;margin-bottom:12px;">${esc(pz.front)}</div>
          <div style="display:flex;flex-direction:column;gap:7px;">
            ${pz.options
              .map((opt, oi) => {
                const isSel = picked === oi;
                const isRight = oi === pz.correctIdx;
                const bg = !isSel ? '#0B1320' : isRight ? 'rgba(80,227,154,0.2)' : 'rgba(248,113,113,0.2)';
                const col = !isSel ? '#E2E8F0' : isRight ? '#50E39A' : '#FCA5A5';
                return `
                  <button type="button" class="w34-bp-opt" data-i="${oi}"
                    style="padding:11px 14px;border-radius:14px;border:1px solid rgba(255,255,255,0.16);background:${bg};color:${col};font-weight:800;text-align:left;cursor:pointer;">
                    ${esc(opt)}
                  </button>`;
              })
              .join('')}
          </div>
          ${
            picked >= 0
              ? `<div style="margin-top:12px;padding:11px;border-radius:14px;background:#09111C;color:${
                  picked === pz.correctIdx ? '#50E39A' : '#FCC934'
                };font-size:12.5px;line-height:1.45;font-weight:700;">
                  ${esc(pz.explain)}
                 </div>`
              : ''
          }
        </div>
      </div>
    `;

    body.querySelectorAll('.w34-bp-tab').forEach((b) => {
      b.addEventListener('click', () => {
        pIdx = Number(b.getAttribute('data-i') || 0);
        picked = -1;
        render();
      });
    });

    body.querySelectorAll('.w34-bp-opt').forEach((b) => {
      b.addEventListener('click', () => {
        picked = Number(b.getAttribute('data-i') || 0);
        render();
      });
    });
  }

  render();
}

// ============================================================================
// W13.4 — CENTER-QB CADENCE & SILENT-COUNT SNAP DISCIPLINE TIMER
// ============================================================================
function openSilentCountCadenceModal(ctx) {
  const { openModal } = ctx;
  const stats = loadJson(KEY_OL_CADENCE, { clean: 0, falseStart: 0 });
  let phase = 'SET — TAP "GUARD TAP" FOR SILENT COUNT';
  let flashColor = '#0F172A';
  let t1 = null;
  let t2 = null;

  const body = openModal(
    'Center-QB Silent-Count & Cadence Discipline Timer',
    'Road Crowd-Noise Visual Strobe • Guard Tap -> Center Head Lift -> Snap! (Starts at 0)'
  );
  if (!body) return;

  function clearTimers() {
    if (t1) clearTimeout(t1);
    if (t2) clearTimeout(t2);
  }

  function render() {
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div id="w34-sc-strobe" style="background:${flashColor};border:2px solid rgba(255,255,255,0.2);border-radius:26px;padding:28px 16px;text-align:center;transition:background 0.12s;">
          <div style="font-size:18px;font-weight:900;color:#FFFFFF;">${esc(phase)}</div>
        </div>

        <div style="display:flex;gap:8px;">
          <button type="button" id="w34-sc-run" style="flex:1.4;padding:12px;border-radius:999px;border:none;background:#FCC934;color:#08111C;font-weight:900;cursor:pointer;">
            Trigger Silent-Count Sequence
          </button>
          <button type="button" id="w34-sc-freeze" style="flex:1;padding:12px;border-radius:999px;border:1px solid rgba(248,113,113,0.5);background:#1E1218;color:#FCA5A5;font-weight:900;cursor:pointer;">
            Hard-Count "FREEZE!"
          </button>
        </div>

        <div style="background:rgba(15,23,42,0.82);border:1px solid rgba(255,255,255,0.12);border-radius:20px;padding:14px;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div style="font-size:13px;font-weight:800;color:#E2E8F0;">
            Clean Snaps: <span style="color:#50E39A;">${stats.clean}</span>  •  Flinches / False Starts: <span style="color:#F87171;">${stats.falseStart}</span>
          </div>
          <div style="display:flex;gap:6px;">
            <button type="button" id="w34-sc-ok" style="padding:7px 12px;border-radius:999px;border:none;background:#50E39A;color:#08111C;font-weight:900;cursor:pointer;">+ Clean Rep</button>
            <button type="button" id="w34-sc-fs" style="padding:7px 12px;border-radius:999px;border:none;background:#F87171;color:#08111C;font-weight:900;cursor:pointer;">+ False Start</button>
            <button type="button" id="w34-sc-rst" style="padding:7px 12px;border-radius:999px;border:1px solid rgba(255,255,255,0.2);background:transparent;color:#94A3B8;font-weight:800;cursor:pointer;">0</button>
          </div>
        </div>
      </div>
    `;

    body.querySelector('#w34-sc-run')?.addEventListener('click', () => {
      clearTimers();
      phase = '1. GUARD TAP — CENTER HEAD UP!';
      flashColor = '#1E3A5F';
      render();
      t1 = setTimeout(() => {
        phase = '2. SET PAUSE (HOLD WATER...)';
        flashColor = '#78350F';
        render();
      }, 650);
      t2 = setTimeout(() => {
        phase = '3. SNAP BALL NOW! (EXPLODE OFF LOS)';
        flashColor = '#065F46';
        render();
      }, 1550);
    });

    body.querySelector('#w34-sc-freeze')?.addEventListener('click', () => {
      clearTimers();
      phase = 'DUMMY HARD-COUNT — DO NOT FLINCH! CHECK SIDELINE!';
      flashColor = '#7F1D1D';
      render();
    });

    body.querySelector('#w34-sc-ok')?.addEventListener('click', () => {
      stats.clean += 1;
      saveJson(KEY_OL_CADENCE, stats);
      render();
    });
    body.querySelector('#w34-sc-fs')?.addEventListener('click', () => {
      stats.falseStart += 1;
      saveJson(KEY_OL_CADENCE, stats);
      render();
    });
    body.querySelector('#w34-sc-rst')?.addEventListener('click', () => {
      stats.clean = 0;
      stats.falseStart = 0;
      saveJson(KEY_OL_CADENCE, stats);
      render();
    });
  }

  render();
}

// ============================================================================
// W13.5 — O-LINE UNIT SACKS-ALLOWED, STUFFED-RUN & 2ND-LEVEL CLIMB LEDGER
// ============================================================================
function openOlUnitEfficiencyModal(ctx) {
  const { openModal, showToast } = ctx;
  const st = loadJson(KEY_OL_LEDGER, { cleanPocket: 0, hurry: 0, sack: 0, climb: 0, stuffed: 0 });
  const body = openModal(
    'O-Line Unit Trench Efficiency Ledger',
    'Clean Pockets • Hurries • Sacks Allowed • 2nd-Level LB Climbs • Stuffed Runs (Starts at 0)'
  );
  if (!body) return;

  const METRICS = [
    { k: 'cleanPocket', label: 'Clean Pass Pockets', col: '#50E39A' },
    { k: 'climb', label: '2nd-Level LB Climbs / Pancakes', col: '#FCC934' },
    { k: 'hurry', label: 'QB Hurries Allowed', col: '#FB923C' },
    { k: 'sack', label: 'Sacks Allowed', col: '#F87171' },
    { k: 'stuffed', label: 'Stuffed Runs (≤ 0 Yds)', col: '#F87171' },
  ];

  function render() {
    const passDrops = st.cleanPocket + st.hurry + st.sack;
    const cleanPct = passDrops > 0 ? `${((st.cleanPocket * 100) / passDrops).toFixed(1)}%` : '0.0%';

    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="background:rgba(15,23,42,0.85);border:1px solid rgba(80,227,154,0.3);border-radius:20px;padding:13px;display:flex;justify-content:space-between;">
          <span style="font-size:12.5px;font-weight:800;color:#94A3B8;">CLEAN-POCKET RATE (${passDrops} PASS SNAPS)</span>
          <span style="font-size:18px;font-weight:900;color:#50E39A;">${cleanPct}</span>
        </div>

        ${METRICS.map(
          (m) => `
          <div style="display:flex;justify-content:space-between;align-items:center;background:rgba(15,23,42,0.8);border:1px solid rgba(255,255,255,0.11);border-radius:18px;padding:11px 14px;">
            <span style="font-size:13px;font-weight:800;color:${m.col};">${esc(m.label)}</span>
            <div style="display:flex;align-items:center;gap:8px;">
              <button type="button" class="w34-ol-m" data-k="${m.k}" data-d="-1" style="width:30px;height:30px;border-radius:999px;border:1px solid rgba(255,255,255,0.2);background:#0F172A;color:#fff;cursor:pointer;">−</button>
              <span style="min-width:28px;text-align:center;font-size:15px;font-weight:900;color:#fff;">${Number(st[m.k] || 0)}</span>
              <button type="button" class="w34-ol-m" data-k="${m.k}" data-d="1" style="width:30px;height:30px;border-radius:999px;border:none;background:${m.col};color:#08111C;font-weight:900;cursor:pointer;">+</button>
            </div>
          </div>`
        ).join('')}

        <div style="display:flex;gap:8px;">
          <button type="button" id="w34-ol-csv" style="flex:1;padding:10px;border-radius:999px;border:none;background:#FCC934;color:#08111C;font-weight:900;cursor:pointer;">
            Export Trench Efficiency .CSV
          </button>
          <button type="button" id="w34-ol-rst" style="padding:10px 16px;border-radius:999px;border:1px solid rgba(248,113,113,0.4);background:transparent;color:#FCA5A5;font-weight:800;cursor:pointer;">
            Reset 0
          </button>
        </div>
      </div>
    `;

    body.querySelectorAll('.w34-ol-m').forEach((b) => {
      b.addEventListener('click', () => {
        const k = b.getAttribute('data-k');
        const d = Number(b.getAttribute('data-d') || 0);
        st[k] = Math.max(0, Number(st[k] || 0) + d);
        saveJson(KEY_OL_LEDGER, st);
        render();
      });
    });

    body.querySelector('#w34-ol-rst')?.addEventListener('click', () => {
      METRICS.forEach((m) => {
        st[m.k] = 0;
      });
      saveJson(KEY_OL_LEDGER, st);
      render();
    });

    body.querySelector('#w34-ol-csv')?.addEventListener('click', () => {
      downloadCsv('oline_trench_efficiency.csv', [
        ['CleanPockets', '2ndLevelClimbs', 'Hurries', 'SacksAllowed', 'StuffedRuns', 'CleanPocketPct'],
        [st.cleanPocket, st.climb, st.hurry, st.sack, st.stuffed, cleanPct],
      ]);
      showToast?.('Exported O-Line Trench Efficiency .CSV!');
    });
  }

  render();
}

// ============================================================================
// W14.1 — RB TRACK & CUTBACK READ DIAGRAMMER (BANG, BEND, BOUNCE)
// ============================================================================
const RB_READS = [
  {
    id: 'bang',
    title: 'BANG • Frontside Vertical Crease',
    cue: '3-Technique widens & Mike stays backside -> Plant one foot & hit the frontside A/B gap north-south at full speed!',
  },
  {
    id: 'bend',
    title: 'BEND • Backside Cutback Seam',
    cue: 'Playside 3-Tech & Mike wash hard across center -> Jump-cut behind Center/LG hip into wide-open backside B-gap!',
  },
  {
    id: 'bounce',
    title: 'BOUNCE • Perimeter Alley Escape',
    cue: 'ONLY bounce outside when Frontside DE/EMOL crashes down insideRT’s inside hip leaving C/D perimeter uncapped!',
  },
];

function openRbBangBendBounceModal(ctx) {
  const { openModal } = ctx;
  let idx = 0;
  const body = openModal(
    'RB Vision & Cutback Read Lab (Bang • Bend • Bounce)',
    'Inside/Wide Zone Pressing the Aiming Point & Reading 1st Down-Lineman Past Center'
  );
  if (!body) return;

  function render() {
    const rd = RB_READS[idx];
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:flex;gap:6px;">
          ${RB_READS.map(
            (r, i) => `
            <button type="button" class="w34-rb-btn" data-i="${i}"
              style="flex:1;padding:9px 8px;border-radius:999px;border:none;font-size:12px;font-weight:900;cursor:pointer;background:${
                i === idx ? '#50E39A' : '#0F172A'
              };color:${i === idx ? '#08111C' : '#E2E8F0'};">
              ${esc(r.id.toUpperCase())}
            </button>`
          ).join('')}
        </div>

        <canvas id="w34-rb-cv" width="540" height="260" style="width:100%;border-radius:20px;border:1px solid rgba(255,255,255,0.14);"></canvas>

        <div style="background:rgba(15,23,42,0.85);border:1px solid rgba(80,227,154,0.35);border-radius:18px;padding:13px;">
          <div style="font-size:13.5px;font-weight:900;color:#50E39A;margin-bottom:4px;">${esc(rd.title)}</div>
          <div style="font-size:12.5px;color:#E2E8F0;line-height:1.45;">${esc(rd.cue)}</div>
        </div>
      </div>
    `;

    const cv = body.querySelector('#w34-rb-cv');
    if (cv) {
      const c = cv.getContext('2d');
      const w = cv.width;
      const h = cv.height;
      const los = h * 0.58;
      drawTrenchBackdrop(c, w, h, los);

      [0.3, 0.4, 0.5, 0.6, 0.7].forEach((x, i) => drawDot(c, w * x, los + 16, i === 2 ? 'C' : 'OL', '#38BDF8'));
      drawDot(c, w * 0.5, los + 64, 'QB', '#FCC934');
      drawDot(c, w * 0.41, los + 64, 'RB', '#50E39A');

      if (rd.id === 'bang') {
        drawDot(c, w * 0.66, h * 0.44, '3T', '#F87171');
        drawDot(c, w * 0.45, h * 0.28, 'M', '#FB923C');
        drawArrow(c, w * 0.41, los + 52, w * 0.56, h * 0.16, '#50E39A', 4);
      } else if (rd.id === 'bend') {
        drawDot(c, w * 0.55, h * 0.44, '3T', '#F87171');
        drawDot(c, w * 0.62, h * 0.3, 'M', '#FB923C');
        drawArrow(c, w * 0.41, los + 52, w * 0.53, los + 18, '#50E39A', 3.5);
        drawArrow(c, w * 0.53, los + 18, w * 0.34, h * 0.16, '#FCC934', 4);
      } else {
        drawDot(c, w * 0.67, h * 0.47, 'DE', '#F87171');
        drawArrow(c, w * 0.41, los + 52, w * 0.58, los + 24, '#50E39A', 3.5);
        drawArrow(c, w * 0.58, los + 24, w * 0.88, h * 0.18, '#38BDF8', 4);
      }
    }

    body.querySelectorAll('.w34-rb-btn').forEach((b) => {
      b.addEventListener('click', () => {
        idx = Number(b.getAttribute('data-i') || 0);
        render();
      });
    });
  }

  render();
}

// ============================================================================
// W14.2 — 5-POINTS-OF-PRESSURE BALL-SECURITY & FUMBLE-FREE COUNTER
// ============================================================================
const FIVE_POINTS = [
  '1. Eagle-Claw Index/Middle Fingers Split Over Nose Tip of Football',
  '2. Palm & Wrist Firmly Cupped (Wrist Higher Than Elbow!)',
  '3. Forearm Sealed Along Outer Panel',
  '4. Bicep Tight Against Upper Half of Ball',
  '5. High-and-Tight Against Ribcage / Sternum (Two Hands in Traffic!)',
];

function openBallSecurityCounterModal(ctx) {
  const { openModal, getRoster, showToast } = ctx;
  const roster = getRoster() || [];
  const store = loadJson(KEY_RB_BALLSEC, { checks: {}, touches: {}, fumbles: {} });

  const body = openModal(
    '5-Points-of-Pressure Ball-Security & Fumble-Free Streak',
    'Technique Checkoffs + Per-Ballcarrier Clean Touches Streak (Starts at 0)'
  );
  if (!body) return;

  function render() {
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="background:rgba(15,23,42,0.84);border:1px solid rgba(252,201,52,0.3);border-radius:20px;padding:13px;">
          <div style="font-size:11px;font-weight:900;color:#FCC934;margin-bottom:6px;">5-POINTS-OF-PRESSURE DRILL CHECKOFF</div>
          ${FIVE_POINTS.map((pt, i) => {
            const done = Boolean(store.checks?.[i]);
            return `
              <label style="display:flex;align-items:center;gap:9px;padding:5px 0;cursor:pointer;">
                <input type="checkbox" class="w34-bs-chk" data-i="${i}" ${done ? 'checked' : ''} style="accent-color:#50E39A;" />
                <span style="font-size:12.5px;color:${done ? '#50E39A' : '#E2E8F0'};font-weight:${done ? '800' : '600'};">${esc(pt)}</span>
              </label>`;
          }).join('')}
        </div>

        <div style="background:rgba(15,23,42,0.8);border:1px solid rgba(255,255,255,0.12);border-radius:20px;padding:13px;">
          <div style="font-size:11px;font-weight:900;color:#38BDF8;margin-bottom:8px;">BALLCARRIER FUMBLE-FREE TOUCH STREAK</div>
          ${
            roster.length === 0
              ? '<div style="font-size:12.5px;color:#94A3B8;">0 ballcarriers loaded. Load a roster to track consecutive fumble-free touches starting at 0.</div>'
              : roster
                  .slice(0, 12)
                  .map((p) => {
                    const k = `${p.jersey}_${p.name}`;
                    const t = Number(store.touches?.[k] || 0);
                    const f = Number(store.fumbles?.[k] || 0);
                    return `
                      <div style="display:flex;justify-content:space-between;align-items:center;padding:7px 0;border-bottom:1px solid rgba(255,255,255,0.06);">
                        <span style="font-size:13px;font-weight:800;color:#fff;">${esc(
                          p.jersey ? `#${p.jersey} ${p.name}` : p.name
                        )} <span style="color:#50E39A;">(${t} Clean • ${f} Fum)</span></span>
                        <div style="display:flex;gap:5px;">
                          <button type="button" class="w34-bs-t" data-k="${esc(k)}" style="padding:5px 10px;border-radius:999px;border:none;background:#50E39A;color:#08111C;font-weight:900;font-size:11.5px;cursor:pointer;">+1 Clean Touch</button>
                          <button type="button" class="w34-bs-f" data-k="${esc(k)}" style="padding:5px 10px;border-radius:999px;border:none;background:#F87171;color:#08111C;font-weight:900;font-size:11.5px;cursor:pointer;">Fumble</button>
                        </div>
                      </div>`;
                  })
                  .join('')
          }
        </div>

        <button type="button" id="w34-bs-csv" style="padding:10px;border-radius:999px;border:none;background:#38BDF8;color:#08111C;font-weight:900;cursor:pointer;">
          Export Ball-Security Ledger .CSV
        </button>
      </div>
    `;

    body.querySelectorAll('.w34-bs-chk').forEach((c) => {
      c.addEventListener('change', () => {
        store.checks[c.getAttribute('data-i')] = c.checked;
        saveJson(KEY_RB_BALLSEC, store);
        render();
      });
    });

    body.querySelectorAll('.w34-bs-t').forEach((b) => {
      b.addEventListener('click', () => {
        const k = b.getAttribute('data-k');
        store.touches[k] = Number(store.touches[k] || 0) + 1;
        saveJson(KEY_RB_BALLSEC, store);
        render();
      });
    });

    body.querySelectorAll('.w34-bs-f').forEach((b) => {
      b.addEventListener('click', () => {
        const k = b.getAttribute('data-k');
        store.touches[k] = 0;
        store.fumbles[k] = Number(store.fumbles[k] || 0) + 1;
        saveJson(KEY_RB_BALLSEC, store);
        render();
      });
    });

    body.querySelector('#w34-bs-csv')?.addEventListener('click', () => {
      const rows = [['Player', 'Jersey', 'CleanTouchStreak', 'Fumbles']];
      roster.forEach((p) => {
        const k = `${p.jersey}_${p.name}`;
        rows.push([p.name, p.jersey, store.touches[k] || 0, store.fumbles[k] || 0]);
      });
      downloadCsv('rb_ball_security_streaks.csv', rows);
      showToast?.('Exported Ball-Security Streak .CSV!');
    });
  }

  render();
}

// ============================================================================
// W14.3 — RB PASS-PRO SCAN SEQUENCE TRAINER (INSIDE-OUT)
// ============================================================================
function openRbPassProScanModal(ctx) {
  const { openModal } = ctx;
  const body = openModal(
    'RB Pass-Pro Inside-Out Scan Trainer',
    'Shortest Threat to QB Wins First: 1) A-Gap Plug -> 2) B-Gap -> 3) Edge Peel -> 4) Check-Release'
  );
  if (!body) return;

  body.innerHTML = `
    <div style="display:flex;flex-direction:column;gap:11px;">
      <canvas id="w34-rbpp-cv" width="540" height="250" style="width:100%;border-radius:20px;border:1px solid rgba(255,255,255,0.14);"></canvas>
      <div style="display:grid;grid-template-columns:1fr;gap:8px;">
        <div style="padding:11px 13px;border-radius:16px;background:rgba(248,113,113,0.14);border-left:4px solid #F87171;color:#F8FAFC;font-size:12.5px;">
          <strong>1st Priority — A-Gap Mike Plug:</strong> Step up to guard depth; meet LB square with low pad level & inside leverage (never turn shoulders!).
        </div>
        <div style="padding:11px 13px;border-radius:16px;background:rgba(252,201,52,0.14);border-left:4px solid #FCC934;color:#F8FAFC;font-size:12.5px;">
          <strong>2nd Priority — B-Gap Twist / Will Insert:</strong> If A-gap is clean, scan eyes immediately to B-gap stunt or second-level insert.
        </div>
        <div style="padding:11px 13px;border-radius:16px;background:rgba(56,189,248,0.14);border-left:4px solid #38BDF8;color:#F8FAFC;font-size:12.5px;">
          <strong>3rd Priority — C/D Edge Corner/Safety Blitz -> Check-Release:</strong> Attack blitzer’s inside hip so he cannot bend to QB’s throwing arm; if nobody comes, check-release into flat!
        </div>
      </div>
    </div>
  `;

  const cv = body.querySelector('#w34-rbpp-cv');
  if (cv) {
    const c = cv.getContext('2d');
    const w = cv.width;
    const h = cv.height;
    const los = h * 0.54;
    drawTrenchBackdrop(c, w, h, los);
    [0.32, 0.41, 0.5, 0.59, 0.68].forEach((x, i) => drawDot(c, w * x, los + 16, i === 2 ? 'C' : 'OL', '#38BDF8'));
    drawDot(c, w * 0.5, los + 68, 'QB', '#FCC934');
    drawDot(c, w * 0.58, los + 62, 'RB', '#50E39A');

    drawDot(c, w * 0.54, h * 0.28, '1:A', '#F87171');
    drawDot(c, w * 0.65, h * 0.3, '2:B', '#FCC934');
    drawDot(c, w * 0.82, h * 0.36, '3:EDG', '#38BDF8');

    drawArrow(c, w * 0.58, los + 50, w * 0.55, h * 0.36, '#F87171', 3.4);
    drawArrow(c, w * 0.58, los + 50, w * 0.64, h * 0.38, '#FCC934', 2.8);
    drawArrow(c, w * 0.58, los + 50, w * 0.79, h * 0.43, '#38BDF8', 2.6);
  }
}

// ============================================================================
// W14.4 — TIGHT END Y / H / F ALIGNMENT DICTIONARY
// ============================================================================
const TE_ALIGNMENTS = [
  {
    name: 'In-Line Y (Attached On-LOS)',
    tx: 0.76,
    tyOff: 16,
    onLos: true,
    note: 'Creates C/D-gap extra surface! Eligible unless covered by outside WR also on the Line of Scrimmage.',
  },
  {
    name: 'Wing Off-Ball (1×1 Outside Tackle)',
    tx: 0.78,
    tyOff: 32,
    onLos: false,
    note: '1 yd off LOS & 1 yd outside RT — free pre-snap jet/orbit motion & clean Kickout/Arc leverage.',
  },
  {
    name: 'Backfield Sniffer / H-Back',
    tx: 0.62,
    tyOff: 42,
    onLos: false,
    note: 'Tucked behind Guard/Tackle hip — premier hybrid alignment for Split-Zone slice, Counter kickout & Flat leak!',
  },
  {
    name: 'Detached Flex Slot (F)',
    tx: 0.84,
    tyOff: 26,
    onLos: false,
    note: 'Forces defense to reveal Man (LB/SS walks out) vs Zone before snap; elite seam & fade mismatch.',
  },
  {
    name: 'Backside Nub Y-Iso',
    tx: 0.24,
    tyOff: 16,
    onLos: true,
    note: 'Single attached TE on boundary side with 3 WRs opposite — isolates TE 1-on-1 vs Corner or Safety.',
  },
];

function openTeAlignmentDictionaryModal(ctx) {
  const { openModal } = ctx;
  let idx = 0;
  const body = openModal(
    'Tight End Y / H / F Hybrid Alignment Dictionary',
    'In-Line Y • Wing • Backfield Sniffer • Detached Flex Slot • Nub Boundary'
  );
  if (!body) return;

  function render() {
    const al = TE_ALIGNMENTS[idx];
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:flex;flex-wrap:wrap;gap:6px;">
          ${TE_ALIGNMENTS.map(
            (a, i) => `
            <button type="button" class="w34-te-btn" data-i="${i}"
              style="padding:7px 11px;border-radius:999px;border:1px solid rgba(255,255,255,0.16);font-size:11.5px;font-weight:800;cursor:pointer;background:${
                i === idx ? '#FCC934' : '#0F172A'
              };color:${i === idx ? '#09111C' : '#E2E8F0'};">
              ${esc(a.name.split('(')[0].trim())}
            </button>`
          ).join('')}
        </div>

        <canvas id="w34-te-cv" width="540" height="240" style="width:100%;border-radius:20px;border:1px solid rgba(255,255,255,0.14);"></canvas>

        <div style="background:rgba(15,23,42,0.85);border:1px solid rgba(252,201,52,0.35);border-radius:18px;padding:13px;">
          <div style="font-size:13.5px;font-weight:900;color:#FCC934;margin-bottom:4px;">
            ${esc(al.name)} • ${al.onLos ? 'ON LINE OF SCRIMMAGE' : 'OFF BALL (MOTION ELIGIBLE)'}
          </div>
          <div style="font-size:12.5px;color:#E2E8F0;line-height:1.45;">${esc(al.note)}</div>
        </div>
      </div>
    `;

    const cv = body.querySelector('#w34-te-cv');
    if (cv) {
      const c = cv.getContext('2d');
      const w = cv.width;
      const h = cv.height;
      const los = h * 0.48;
      drawTrenchBackdrop(c, w, h, los);

      [0.34, 0.42, 0.5, 0.58, 0.66].forEach((x, i) => drawDot(c, w * x, los + 16, i === 2 ? 'C' : 'OL', '#38BDF8'));
      drawDot(c, w * 0.5, los + 64, 'QB', '#94A3B8');
      drawDot(c, w * 0.42, los + 64, 'RB', '#50E39A');
      drawDot(c, w * 0.12, los + 16, 'X', '#38BDF8');
      drawDot(c, w * 0.92, los + (al.onLos && al.tx > 0.5 ? 28 : 16), 'Z', '#38BDF8');

      drawDot(c, w * al.tx, los + al.tyOff, 'TE', '#FCC934', 16);
    }

    body.querySelectorAll('.w34-te-btn').forEach((b) => {
      b.addEventListener('click', () => {
        idx = Number(b.getAttribute('data-i') || 0);
        render();
      });
    });
  }

  render();
}

// ============================================================================
// W14.5 — YARDS-AFTER-CONTACT & BROKEN-TACKLE EFFORT LEDGER
// ============================================================================
function openYardsAfterContactLedgerModal(ctx) {
  const { openModal, getRoster, showToast } = ctx;
  const roster = getRoster() || [];
  const store = loadJson(KEY_RB_YACONTACT, {});

  const body = openModal(
    'RB & TE Yards-After-Contact & Broken-Tackle Ledger',
    'Touches • Yards After Contact (YAContact) • Broken Tackles • 10+ Yd Explosives (Starts at 0)'
  );
  if (!body) return;

  function pKey(p) {
    return `${p.side || 'home'}_${p.jersey || ''}_${p.name}`;
  }

  function render() {
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        ${
          roster.length === 0
            ? '<div style="padding:14px;border-radius:20px;background:rgba(15,23,42,0.8);color:#94A3B8;font-size:13px;">0 players loaded. Add RBs/TEs in Family & Pro Rosters to track Yards After Contact & Broken Tackles (starts at 0).</div>'
            : roster
                .slice(0, 14)
                .map((p) => {
                  const k = pKey(p);
                  const st = store[k] || { touches: 0, yac: 0, broken: 0, exp10: 0 };
                  const avg = st.touches > 0 ? (st.yac / st.touches).toFixed(1) : '0.0';
                  return `
                    <div style="background:rgba(15,23,42,0.82);border:1px solid rgba(255,255,255,0.12);border-radius:20px;padding:13px;">
                      <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:7px;">
                        <span style="font-size:13.5px;font-weight:900;color:#fff;">${esc(
                          p.jersey ? `#${p.jersey} ${p.name}` : p.name
                        )} (${esc(p.position)})</span>
                        <span style="font-size:11.5px;font-weight:800;color:#50E39A;">${st.yac} YAContact (${avg}/Touch) • ${st.broken} BT</span>
                      </div>
                      <div style="display:flex;flex-wrap:wrap;gap:6px;">
                        <button type="button" class="w34-yac-b" data-k="${esc(k)}" data-a="touch" style="padding:6px 10px;border-radius:999px;border:none;background:#38BDF8;color:#08111C;font-weight:900;font-size:11.5px;cursor:pointer;">+ Touch (${st.touches})</button>
                        <button type="button" class="w34-yac-b" data-k="${esc(k)}" data-a="yac3" style="padding:6px 10px;border-radius:999px;border:none;background:#50E39A;color:#08111C;font-weight:900;font-size:11.5px;cursor:pointer;">+3 YAContact</button>
                        <button type="button" class="w34-yac-b" data-k="${esc(k)}" data-a="bt" style="padding:6px 10px;border-radius:999px;border:none;background:#FCC934;color:#08111C;font-weight:900;font-size:11.5px;cursor:pointer;">+ Broken Tackle (${st.broken})</button>
                        <button type="button" class="w34-yac-b" data-k="${esc(k)}" data-a="exp" style="padding:6px 10px;border-radius:999px;border:none;background:#C084FC;color:#08111C;font-weight:900;font-size:11.5px;cursor:pointer;">+ 10+ Yd Run (${st.exp10})</button>
                      </div>
                    </div>`;
                })
                .join('')
        }
        <div style="display:flex;gap:8px;">
          <button type="button" id="w34-yac-csv" style="flex:1;padding:10px;border-radius:999px;border:none;background:#FCC934;color:#08111C;font-weight:900;cursor:pointer;">
            Export YAContact & Broken-Tackle .CSV
          </button>
          <button type="button" id="w34-yac-rst" style="padding:10px 16px;border-radius:999px;border:1px solid rgba(248,113,113,0.4);background:transparent;color:#FCA5A5;font-weight:800;cursor:pointer;">
            Reset 0
          </button>
        </div>
      </div>
    `;

    body.querySelectorAll('.w34-yac-b').forEach((b) => {
      b.addEventListener('click', () => {
        const k = b.getAttribute('data-k');
        const a = b.getAttribute('data-a');
        if (!store[k]) store[k] = { touches: 0, yac: 0, broken: 0, exp10: 0 };
        if (a === 'touch') store[k].touches += 1;
        else if (a === 'yac3') store[k].yac += 3;
        else if (a === 'bt') store[k].broken += 1;
        else if (a === 'exp') {
          store[k].touches += 1;
          store[k].exp10 += 1;
        }
        saveJson(KEY_RB_YACONTACT, store);
        render();
      });
    });

    body.querySelector('#w34-yac-rst')?.addEventListener('click', () => {
      Object.keys(store).forEach((k) => delete store[k]);
      saveJson(KEY_RB_YACONTACT, store);
      render();
    });

    body.querySelector('#w34-yac-csv')?.addEventListener('click', () => {
      const rows = [['Name', 'Jersey', 'Pos', 'Touches', 'YardsAfterContact', 'BrokenTackles', 'Explosive10Plus']];
      roster.forEach((p) => {
        const st = store[pKey(p)] || { touches: 0, yac: 0, broken: 0, exp10: 0 };
        rows.push([p.name, p.jersey, p.position, st.touches, st.yac, st.broken, st.exp10]);
      });
      downloadCsv('rb_te_yards_after_contact.csv', rows);
      showToast?.('Exported Yards-After-Contact .CSV!');
    });
  }

  render();
}

export function initWave34OlineAndRbTeLabSuite(ctx) {
  const bind = (id, fn) => {
    const el = document.getElementById(id);
    if (el) el.addEventListener('click', () => fn(ctx));
  };

  // Wave 13 — Offensive Line Lab
  bind('oach-open-ol-passpro', openOlPassProSlideModal);
  bind('oach-open-ol-runschemes', openOlRunSchemeCanvasModal);
  bind('oach-open-ol-blitzid', openBlitzPickupTrainerModal);
  bind('oach-open-ol-silentcount', openSilentCountCadenceModal);
  bind('oach-open-ol-ledger', openOlUnitEfficiencyModal);

  // Wave 14 — Running Back & Tight End Hybrid Lab
  bind('oach-open-rb-vision', openRbBangBendBounceModal);
  bind('oach-open-rb-ballsec', openBallSecurityCounterModal);
  bind('oach-open-rb-passpro', openRbPassProScanModal);
  bind('oach-open-te-alignments', openTeAlignmentDictionaryModal);
  bind('oach-open-rb-yacontact', openYardsAfterContactLedgerModal);
}
