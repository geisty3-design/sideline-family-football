/**
 * Sideline Family — Wave 2 of 10 (v9.2.0):
 * Defensive Coordinator (DC) & Front-7 War Room Suite
 *
 * Slotted cleanly across Sideline Studio Hub 3 (Coaching) & Hub 4 (Position Units & Stats):
 * 1. Opponent Formation Recognition Tagger (Hub 3: coaching — starts at 0 snaps + .CSV)
 * 2. Defensive Call-Sheet Matrix: 6-Box DC Card (Hub 3: coaching — live situation highlight + 1080x1350 .PNG)
 * 3. Run-Fit & Gap-Integrity Diagrammer (Hub 3: coaching — interactive A/B/C/D gap + Force/Alley canvas)
 * 4. Coverage Disguise & Pre-Snap Rotation Animator (Hub 3: coaching — animated 2-High -> 1-High shells)
 * 5. Missed-Tackle & Explosive-Play (15+ Yd) Leak Tracker (Hub 4: positions — starts at 0 + .CSV)
 * 6. Third-Down "Get Off The Field" Stop Tracker & Grade (Hub 4: positions — starts at 0/0)
 */

const STORAGE_KEY_DC_FORMATIONS = 'sideline_v92_dc_formations_v1';
const STORAGE_KEY_DC_6BOX = 'sideline_v92_dc_6box_v1';
const STORAGE_KEY_DC_LEAKS = 'sideline_v92_dc_leaks_v1';
const STORAGE_KEY_DC_3RDDOWN = 'sideline_v92_dc_3rddown_v1';

const FORMATIONS = [
  'Trips (3x1)',
  'Doubles (2x2)',
  'Empty (3x2)',
  'I-Form / Pro',
  'Wing-T / Double-Wing',
  'Heavy / Goal-Line',
];

const DEFAULT_DC_6BOX = [
  { id: '1st_10', title: '1ST & 10 BASE', front: '4-2-5 Over', blitz: 'Base 4-Man Rush', shell: 'Cover 4 Quarters' },
  { id: '2nd_short', title: '2ND & SHORT (1–3)', front: '4-3 Under Pinch', blitz: 'Will Run-Through', shell: 'Cover 3 Sky' },
  { id: '3rd_long', title: '3RD & LONG (7+)', front: 'Nickel Mint / Sub', blitz: 'Sim Creeper / Twist', shell: '2-Man / Tampa 2' },
  { id: 'red_zone', title: 'RED ZONE (INSIDE 20)', front: '4-2-5 Tight', blitz: 'Sam Edge Fire', shell: 'Cover 1 Robber / Match' },
  { id: 'goal_line', title: 'GOAL LINE (INSIDE 5)', front: '5-3 Bear / 6-2', blitz: 'All-Gap Pinch', shell: 'Cover 0 Inside Leverage' },
  { id: 'two_min', title: '2-MINUTE HURRY-UP', front: 'Nickel Even', blitz: 'Contain Spy Rush', shell: '2-High Disguise -> Cov 3' },
];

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
    // ignore storage quota errors
  }
}

function csvEscape(raw) {
  const s = String(raw ?? '').replace(/"/g, '""');
  return /[",\n]/.test(s) ? `"${s}"` : s;
}

function downloadTextFile(filename, mime, content) {
  const blob = new Blob([content], { type: mime });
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
// 1. OPPONENT FORMATION RECOGNITION TAGGER (STARTS AT 0 SNAPS)
// ============================================================================
export function openOpponentFormationTaggerModal(game, openModal, opts = {}) {
  const body = openModal(
    'Opponent Formation Tagger',
    '1-tap opponent formation & Run/Pass tendency tracker (starts cleanly at 0 snaps)'
  );
  if (!body) return;

  let activeForm = FORMATIONS[0];
  let activeDown = Math.min(4, Math.max(1, Number(game?.down) || 1));

  function render() {
    const logs = loadJson(STORAGE_KEY_DC_FORMATIONS, []);
    const summary = FORMATIONS.map((fm) => {
      const matching = logs.filter((r) => r.formation === fm);
      const runs = matching.filter((r) => r.call === 'Run').length;
      const passes = matching.filter((r) => r.call === 'Pass').length;
      const total = runs + passes;
      const runPct = total > 0 ? Math.round((runs / total) * 100) : 0;
      const passPct = total > 0 ? 100 - runPct : 0;
      return { fm, runs, passes, total, runPct, passPct };
    });

    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:12px;border-radius:13px;background:#0f1926;border:1px solid rgba(252,201,52,0.35);">
          <div style="font-size:0.73rem;font-weight:800;color:#fcc934;">1. PICK OPPONENT FORMATION &amp; DOWN</div>
          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(135px,1fr));gap:6px;margin-top:8px;">
            ${FORMATIONS.map(
              (fm) =>
                `<button type="button" data-dc-fm="${esc(fm)}" class="secondary-btn" style="border-color:${activeForm === fm ? '#fcc934' : 'rgba(255,255,255,0.14)'};color:${activeForm === fm ? '#fcc934' : '#f8fafc'};font-weight:800;">${esc(fm)}</button>`
            ).join('')}
          </div>
          <div style="display:flex;gap:6px;margin-top:8px;">
            ${[1, 2, 3, 4]
              .map(
                (d) =>
                  `<button type="button" data-dc-dn="${d}" class="secondary-btn" style="flex:1;border-color:${activeDown === d ? '#38bdf8' : 'rgba(255,255,255,0.14)'};color:${activeDown === d ? '#7dd3fc' : '#cbd5e1'};">Down ${d}</button>`
              )
              .join('')}
          </div>
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-top:10px;">
            <button type="button" id="btn-dc-log-run" style="padding:11px;border-radius:12px;border:none;background:#50e39a;color:#09131c;font-weight:900;cursor:pointer;">+ Log RUN (${esc(activeForm)})</button>
            <button type="button" id="btn-dc-log-pass" style="padding:11px;border-radius:12px;border:none;background:#38bdf8;color:#09131c;font-weight:900;cursor:pointer;">+ Log PASS (${esc(activeForm)})</button>
          </div>
        </div>

        <div style="padding:12px;border-radius:13px;background:#0c1420;border:1px solid rgba(255,255,255,0.1);">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
            <strong style="font-size:0.8rem;color:#fcc934;">LIVE RUN / PASS TENDENCY BY FORMATION (${logs.length} SNAPS)</strong>
          </div>
          ${
            logs.length === 0
              ? `<div style="font-size:0.82rem;color:#94a3b8;">0 opponent snaps logged yet — tap + Log RUN or + Log PASS above as plays unfold.</div>`
              : summary
                  .filter((s) => s.total > 0)
                  .map(
                    (s) => `
                    <div style="margin-bottom:9px;">
                      <div style="display:flex;justify-content:space-between;font-size:0.8rem;color:#f8fafc;">
                        <strong>${esc(s.fm)} (${s.total})</strong>
                        <span><strong style="color:#50e39a;">Run ${s.runPct}% (${s.runs})</strong> • <strong style="color:#38bdf8;">Pass ${s.passPct}% (${s.passes})</strong></span>
                      </div>
                      <div style="height:8px;border-radius:999px;background:#1e293b;overflow:hidden;display:flex;margin-top:4px;">
                        <div style="width:${s.runPct}%;background:#50e39a;"></div>
                        <div style="width:${s.passPct}%;background:#38bdf8;"></div>
                      </div>
                    </div>
                  `
                  )
                  .join('')
          }
          ${
            logs.length > 0
              ? `<div style="display:flex;gap:8px;margin-top:10px;">
                  <button type="button" id="btn-dc-fm-csv" class="secondary-btn" style="flex:1;color:#7dd3fc;border-color:rgba(56,189,248,0.4);">Export Tendencies .CSV</button>
                  <button type="button" id="btn-dc-fm-clear" class="secondary-btn" style="color:#ff5c6c;border-color:rgba(255,92,108,0.4);">Reset (0)</button>
                </div>`
              : ''
          }
        </div>
      </div>
    `;

    body.querySelectorAll('[data-dc-fm]').forEach((b) => {
      b.addEventListener('click', () => {
        activeForm = b.getAttribute('data-dc-fm');
        render();
      });
    });
    body.querySelectorAll('[data-dc-dn]').forEach((b) => {
      b.addEventListener('click', () => {
        activeDown = Number(b.getAttribute('data-dc-dn'));
        render();
      });
    });
    const appendSnap = (callType) => {
      const next = [
        ...loadJson(STORAGE_KEY_DC_FORMATIONS, []),
        {
          formation: activeForm,
          down: activeDown,
          call: callType,
          period: game?.period || 1,
        },
      ];
      saveJson(STORAGE_KEY_DC_FORMATIONS, next);
      opts.onNotify?.(`Logged ${activeForm} → ${callType} (Down ${activeDown})`);
      render();
    };
    body.querySelector('#btn-dc-log-run')?.addEventListener('click', () => appendSnap('Run'));
    body.querySelector('#btn-dc-log-pass')?.addEventListener('click', () => appendSnap('Pass'));
    body.querySelector('#btn-dc-fm-csv')?.addEventListener('click', () => {
      const rows = ['Snap,Period,Down,Formation,PlayType'];
      logs.forEach((r, idx) => {
        rows.push(
          `${idx + 1},${r.period},${r.down},${csvEscape(r.formation)},${csvEscape(r.call)}`
        );
      });
      downloadTextFile('dc-formation-tendencies.csv', 'text/csv', rows.join('\n'));
    });
    body.querySelector('#btn-dc-fm-clear')?.addEventListener('click', () => {
      saveJson(STORAGE_KEY_DC_FORMATIONS, []);
      render();
    });
  }

  render();
}

// ============================================================================
// 2. DEFENSIVE CALL-SHEET MATRIX (6-BOX DC CARD + LIVE HIGHLIGHT + .PNG)
// ============================================================================
function resolveActiveDcBoxId(game) {
  const fl = Math.max(40, Number(game?.fieldLength) || 100);
  const ball = Number(game?.ballOn) || Math.floor(fl / 2);
  const defSide = game?.possession === 'home' ? 'away' : 'home';
  const distToDefGoal = defSide === 'away' ? ball : fl - ball;
  const clk = Number(game?.clockSeconds ?? 720);
  const totalP = Math.max(2, Number(game?.totalPeriods) || 4);
  const p = Number(game?.period) || 1;
  if (distToDefGoal <= 5) return 'goal_line';
  if (distToDefGoal <= (fl <= 60 ? 10 : 20)) return 'red_zone';
  if ((p === Math.floor(totalP / 2) || p === totalP) && clk <= 120) return 'two_min';
  if (Number(game?.down) >= 3 && Number(game?.yardsToGo) >= 7) return '3rd_long';
  if (Number(game?.down) === 2 && Number(game?.yardsToGo) <= 3) return '2nd_short';
  return '1st_10';
}

export function openDc6BoxCallMatrixModal(game, openModal, opts = {}) {
  const body = openModal(
    'DC 6-Box Defensive Call Matrix',
    'Auto-highlights live defensive situation & exports 1080×1350 sideline PNG'
  );
  if (!body) return;

  function loadBoxes() {
    const saved = loadJson(STORAGE_KEY_DC_6BOX, null);
    if (Array.isArray(saved) && saved.length === 6) return saved;
    return DEFAULT_DC_6BOX.map((b) => ({ ...b }));
  }

  function exportPng(boxes, liveId) {
    const canvas = document.createElement('canvas');
    canvas.width = 1080;
    canvas.height = 1350;
    const ctx = canvas.getContext('2d');
    ctx.fillStyle = '#070b10';
    ctx.fillRect(0, 0, 1080, 1350);

    ctx.fillStyle = '#111d2d';
    ctx.fillRect(40, 40, 1000, 130);
    ctx.strokeStyle = '#fcc934';
    ctx.lineWidth = 3;
    ctx.strokeRect(40, 40, 1000, 130);

    ctx.fillStyle = '#fcc934';
    ctx.font = 'bold 24px sans-serif';
    ctx.fillText('SIDELINE FAMILY • DEFENSIVE COORDINATOR 6-BOX CALL MATRIX', 70, 90);
    ctx.fillStyle = '#ffffff';
    ctx.font = 'bold 34px sans-serif';
    ctx.fillText(`${game?.awayName || 'Away'} vs ${game?.homeName || 'Home'}`, 70, 140);

    boxes.forEach((bx, idx) => {
      const col = idx % 2;
      const row = Math.floor(idx / 2);
      const x = 40 + col * 510;
      const y = 205 + row * 365;
      const isLive = bx.id === liveId;
      ctx.fillStyle = isLive ? '#132a22' : '#0f1824';
      ctx.fillRect(x, y, 490, 340);
      ctx.strokeStyle = isLive ? '#50e39a' : '#334155';
      ctx.lineWidth = isLive ? 4 : 2;
      ctx.strokeRect(x, y, 490, 340);

      ctx.fillStyle = isLive ? '#50e39a' : '#fcc934';
      ctx.font = 'bold 23px sans-serif';
      ctx.fillText(bx.title + (isLive ? '  ★ LIVE' : ''), x + 26, y + 48);

      ctx.fillStyle = '#94a3b8';
      ctx.font = 'bold 18px sans-serif';
      ctx.fillText('BASE FRONT:', x + 26, y + 105);
      ctx.fillStyle = '#ffffff';
      ctx.font = 'bold 28px sans-serif';
      ctx.fillText(String(bx.front || '').slice(0, 26), x + 26, y + 140);

      ctx.fillStyle = '#94a3b8';
      ctx.font = 'bold 18px sans-serif';
      ctx.fillText('PRESSURE / STUNT:', x + 26, y + 195);
      ctx.fillStyle = '#38bdf8';
      ctx.font = 'bold 26px sans-serif';
      ctx.fillText(String(bx.blitz || '').slice(0, 28), x + 26, y + 230);

      ctx.fillStyle = '#94a3b8';
      ctx.font = 'bold 18px sans-serif';
      ctx.fillText('COVERAGE SHELL:', x + 26, y + 282);
      ctx.fillStyle = '#50e39a';
      ctx.font = 'bold 26px sans-serif';
      ctx.fillText(String(bx.shell || '').slice(0, 28), x + 26, y + 317);
    });

    const a = document.createElement('a');
    a.href = canvas.toDataURL('image/png');
    a.download = 'dc-6box-call-matrix.png';
    a.click();
    opts.onNotify?.('Downloaded 1080×1350 DC 6-Box Call Matrix .PNG!');
  }

  function render() {
    const boxes = loadBoxes();
    const liveId = resolveActiveDcBoxId(game);

    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:10px;">
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(235px,1fr));gap:8px;">
          ${boxes
            .map((bx, i) => {
              const isLive = bx.id === liveId;
              return `
                <div style="padding:11px;border-radius:13px;background:${isLive ? 'rgba(19,44,34,0.92)' : '#0f1824'};border:${isLive ? '2px solid #50e39a' : '1px solid rgba(255,255,255,0.12)'};display:flex;flex-direction:column;gap:6px;">
                  <div style="font-size:0.75rem;font-weight:900;color:${isLive ? '#50e39a' : '#fcc934'};">${esc(bx.title)}${isLive ? ' • ★ LIVE NOW' : ''}</div>
                  <input data-dc6-idx="${i}" data-dc6-field="front" value="${esc(bx.front)}" placeholder="Front" style="padding:6px 9px;border-radius:8px;background:#131f2f;color:#fff;border:1px solid rgba(255,255,255,0.16);font-size:0.8rem;" />
                  <input data-dc6-idx="${i}" data-dc6-field="blitz" value="${esc(bx.blitz)}" placeholder="Blitz / Stunt" style="padding:6px 9px;border-radius:8px;background:#131f2f;color:#7dd3fc;border:1px solid rgba(255,255,255,0.16);font-size:0.8rem;" />
                  <input data-dc6-idx="${i}" data-dc6-field="shell" value="${esc(bx.shell)}" placeholder="Coverage Shell" style="padding:6px 9px;border-radius:8px;background:#131f2f;color:#50e39a;border:1px solid rgba(255,255,255,0.16);font-size:0.8rem;" />
                </div>
              `;
            })
            .join('')}
        </div>
        <div style="display:flex;gap:8px;">
          <button type="button" id="btn-dc6-save" class="secondary-btn" style="flex:1;">Save Edits</button>
          <button type="button" id="btn-dc6-png" class="primary-btn" style="flex:1.4;font-weight:900;">Export 1080×1350 .PNG</button>
        </div>
      </div>
    `;

    const collect = () => {
      const next = loadBoxes();
      body.querySelectorAll('[data-dc6-idx]').forEach((inp) => {
        const idx = Number(inp.getAttribute('data-dc6-idx'));
        const f = inp.getAttribute('data-dc6-field');
        next[idx][f] = inp.value.trim();
      });
      saveJson(STORAGE_KEY_DC_6BOX, next);
      return next;
    };

    body.querySelector('#btn-dc6-save')?.addEventListener('click', () => {
      collect();
      opts.onNotify?.('Saved DC 6-Box Call Matrix!');
    });
    body.querySelector('#btn-dc6-png')?.addEventListener('click', () => {
      const updated = collect();
      exportPng(updated, liveId);
    });
  }

  render();
}

// ============================================================================
// 3. RUN-FIT & GAP-INTEGRITY DIAGRAMMER (INTERACTIVE CANVAS)
// ============================================================================
const FRONT_SCHEMES = [
  {
    name: '4-2-5 Nickel Over',
    notes: '3-Tech strong B-gap, Nose weak A-gap, Mike strong A, Will weak B, Nickel Sam C/Force, Safeties Alley.',
    defenders: [
      { lbl: 'DE', x: 0.28, y: 0.50, gapX: 0.28, role: 'C-Contain' },
      { lbl: 'NT', x: 0.44, y: 0.50, gapX: 0.46, role: 'Weak A' },
      { lbl: '3T', x: 0.58, y: 0.50, gapX: 0.58, role: 'Strong B' },
      { lbl: 'DE', x: 0.70, y: 0.50, gapX: 0.66, role: 'Strong C' },
      { lbl: 'W', x: 0.40, y: 0.36, gapX: 0.38, role: 'Weak B' },
      { lbl: 'M', x: 0.53, y: 0.36, gapX: 0.52, role: 'Strong A' },
      { lbl: 'NI', x: 0.77, y: 0.39, gapX: 0.77, role: 'D-Force' },
      { lbl: 'FS', x: 0.34, y: 0.20, gapX: 0.22, role: 'Alley' },
      { lbl: 'SS', x: 0.68, y: 0.20, gapX: 0.82, role: 'Alley' },
    ],
  },
  {
    name: '4-3 Base Under',
    notes: 'Sam sets strong D-edge, 3-Tech & Nose control A/B, Mike & Will scrape clean inside-out.',
    defenders: [
      { lbl: 'DE', x: 0.30, y: 0.50, gapX: 0.28, role: 'Weak C' },
      { lbl: '3T', x: 0.42, y: 0.50, gapX: 0.40, role: 'Weak B' },
      { lbl: '1T', x: 0.54, y: 0.50, gapX: 0.53, role: 'Strong A' },
      { lbl: 'DE', x: 0.66, y: 0.50, gapX: 0.64, role: 'Strong C' },
      { lbl: 'SAM', x: 0.76, y: 0.48, gapX: 0.76, role: 'D-Force' },
      { lbl: 'M', x: 0.50, y: 0.35, gapX: 0.47, role: 'Weak A' },
      { lbl: 'W', x: 0.36, y: 0.35, gapX: 0.59, role: 'Strong B' },
      { lbl: 'FS', x: 0.48, y: 0.18, gapX: 0.83, role: 'Alley' },
    ],
  },
  {
    name: '3-4 Tite Front (4i-0-4i)',
    notes: 'Eliminates inside zone B-gaps with dual 4i tackles & 0-Nose; OLBs set hard D-gap force edges.',
    defenders: [
      { lbl: 'OLB', x: 0.26, y: 0.47, gapX: 0.25, role: 'Weak Force' },
      { lbl: '4i', x: 0.41, y: 0.50, gapX: 0.40, role: 'Weak B' },
      { lbl: '0N', x: 0.50, y: 0.50, gapX: 0.50, role: 'A-Control' },
      { lbl: '4i', x: 0.59, y: 0.50, gapX: 0.60, role: 'Strong B' },
      { lbl: 'JACK', x: 0.74, y: 0.47, gapX: 0.75, role: 'Strong Force' },
      { lbl: 'W', x: 0.43, y: 0.34, gapX: 0.33, role: 'Weak C' },
      { lbl: 'M', x: 0.57, y: 0.34, gapX: 0.67, role: 'Strong C' },
    ],
  },
  {
    name: '5-3 Youth Bear (DoubleWing Stop)',
    notes: 'Covers Center & both Guards + Tackles immediately to choke Youth Wing-T / Wedge runs.',
    defenders: [
      { lbl: 'DE', x: 0.27, y: 0.50, gapX: 0.24, role: 'Contain' },
      { lbl: '3T', x: 0.41, y: 0.50, gapX: 0.40, role: 'Weak B' },
      { lbl: '0N', x: 0.50, y: 0.50, gapX: 0.50, role: 'Center A' },
      { lbl: '3T', x: 0.59, y: 0.50, gapX: 0.60, role: 'Strong B' },
      { lbl: 'DE', x: 0.73, y: 0.50, gapX: 0.76, role: 'Contain' },
      { lbl: 'W', x: 0.35, y: 0.35, gapX: 0.33, role: 'Weak C' },
      { lbl: 'M', x: 0.50, y: 0.34, gapX: 0.47, role: 'Scrape A' },
      { lbl: 'S', x: 0.65, y: 0.35, gapX: 0.67, role: 'Strong C' },
    ],
  },
  {
    name: '3-3-5 Stack Blitz Fit',
    notes: 'Stacked LBs hide A/B/C gap slants until snap; dual overhang safeties trigger fast into D-alley.',
    defenders: [
      { lbl: 'DE', x: 0.38, y: 0.50, gapX: 0.33, role: 'Slant C' },
      { lbl: 'NT', x: 0.50, y: 0.50, gapX: 0.47, role: 'Slant A' },
      { lbl: 'DE', x: 0.62, y: 0.50, gapX: 0.67, role: 'Slant C' },
      { lbl: 'W', x: 0.38, y: 0.36, gapX: 0.40, role: 'Fill B' },
      { lbl: 'M', x: 0.50, y: 0.36, gapX: 0.53, role: 'Fill A' },
      { lbl: 'S', x: 0.62, y: 0.36, gapX: 0.60, role: 'Fill B' },
      { lbl: 'SPUR', x: 0.77, y: 0.38, gapX: 0.78, role: 'Force' },
      { lbl: 'BAND', x: 0.23, y: 0.38, gapX: 0.22, role: 'Force' },
    ],
  },
];

export function openRunFitGapDiagrammerModal(_game, openModal) {
  const body = openModal(
    'Run-Fit & Gap-Integrity Diagrammer',
    'Interactive A / B / C / D gap fits, spill vs box-force & alley leverage'
  );
  if (!body) return;

  let frontIdx = 0;

  function drawDiagram(canvas) {
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    const w = canvas.width;
    const h = canvas.height;
    ctx.fillStyle = '#123d24';
    ctx.fillRect(0, 0, w, h);

    // Line of scrimmage
    const losY = h * 0.58;
    ctx.strokeStyle = 'rgba(255,255,255,0.45)';
    ctx.lineWidth = 2;
    ctx.setLineDash([7, 5]);
    ctx.beginPath();
    ctx.moveTo(20, losY);
    ctx.lineTo(w - 20, losY);
    ctx.stroke();
    ctx.setLineDash([]);

    // O-Line + TE circles
    const olX = [0.36, 0.43, 0.50, 0.57, 0.64, 0.71];
    const olLbl = ['LT', 'LG', 'C', 'RG', 'RT', 'TE'];
    olX.forEach((rx, idx) => {
      const cx = rx * w;
      const cy = h * 0.64;
      ctx.fillStyle = '#1e293b';
      ctx.beginPath();
      ctx.arc(cx, cy, 15, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = '#cbd5e1';
      ctx.lineWidth = 2;
      ctx.stroke();
      ctx.fillStyle = '#ffffff';
      ctx.font = 'bold 11px sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText(olLbl[idx], cx, cy + 4);
    });

    // Gap tags along LOS
    const gaps = [
      ['D', 0.25],
      ['C', 0.33],
      ['B', 0.40],
      ['A', 0.465],
      ['A', 0.535],
      ['B', 0.60],
      ['C', 0.675],
      ['D', 0.76],
    ];
    gaps.forEach(([g, gx]) => {
      ctx.fillStyle = '#fcc934';
      ctx.font = 'bold 12px sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText(g, gx * w, losY + 4);
    });

    // Defenders + Gap fit arrows
    const scheme = FRONT_SCHEMES[frontIdx];
    scheme.defenders.forEach((d) => {
      const sx = d.x * w;
      const sy = d.y * h;
      const tx = d.gapX * w;
      const ty = losY - 8;

      ctx.strokeStyle = d.role.includes('Force') ? '#ff5c6c' : d.role.includes('Alley') ? '#38bdf8' : '#50e39a';
      ctx.lineWidth = 2.6;
      ctx.beginPath();
      ctx.moveTo(sx, sy + 13);
      ctx.lineTo(tx, ty);
      ctx.stroke();

      ctx.fillStyle = '#0b1522';
      ctx.beginPath();
      ctx.arc(sx, sy, 15, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = ctx.strokeStyle;
      ctx.lineWidth = 2.4;
      ctx.stroke();

      ctx.fillStyle = '#ffffff';
      ctx.font = 'bold 10.5px sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText(d.lbl, sx, sy + 4);
    });
  }

  function render() {
    const scheme = FRONT_SCHEMES[frontIdx];
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:10px;">
        <div style="display:flex;flex-wrap:wrap;gap:6px;">
          ${FRONT_SCHEMES.map(
            (f, idx) =>
              `<button type="button" data-rf-idx="${idx}" class="secondary-btn" style="flex:1 1 130px;border-color:${frontIdx === idx ? '#fcc934' : 'rgba(255,255,255,0.14)'};color:${frontIdx === idx ? '#fcc934' : '#f8fafc'};font-weight:800;">${esc(f.name)}</button>`
          ).join('')}
        </div>
        <canvas id="dc-runfit-canvas" width="600" height="300" style="width:100%;border-radius:14px;border:1px solid rgba(255,255,255,0.18);"></canvas>
        <div style="padding:11px;border-radius:12px;background:#0f1824;border:1px solid rgba(255,255,255,0.1);font-size:0.82rem;color:#cbd5e1;">
          <strong style="color:#50e39a;">Coaching Fit Key:</strong> ${esc(scheme.notes)}
          <div style="margin-top:5px;font-size:0.75rem;color:#94a3b8;">
            <span style="color:#50e39a;font-weight:800;">■ Green = Primary A/B/C Gap</span> •
            <span style="color:#ff5c6c;font-weight:800;">■ Red = Box / Force Edge</span> •
            <span style="color:#38bdf8;font-weight:800;">■ Blue = Secondary Alley Fill</span>
          </div>
        </div>
      </div>
    `;
    drawDiagram(body.querySelector('#dc-runfit-canvas'));
    body.querySelectorAll('[data-rf-idx]').forEach((b) => {
      b.addEventListener('click', () => {
        frontIdx = Number(b.getAttribute('data-rf-idx'));
        render();
      });
    });
  }

  render();
}

// ============================================================================
// 4. COVERAGE DISGUISE & PRE-SNAP ROTATION ANIMATOR
// ============================================================================
const ROTATION_SHELLS = [
  {
    name: '2-High Show -> Cover 3 Sky Buzz',
    qbRead: 'Shows symmetrical 2-High MOFO pre-snap; at snap SS rotates hard into strong Curl/Flat while FS spins to middle 1/3.',
    nodes: [
      { lbl: 'CB', x0: 0.14, y0: 0.56, x1: 0.12, y1: 0.24, c: '#38bdf8' },
      { lbl: 'CB', x0: 0.86, y0: 0.56, x1: 0.88, y1: 0.24, c: '#38bdf8' },
      { lbl: 'FS', x0: 0.36, y0: 0.24, x1: 0.50, y1: 0.18, c: '#fcc934' },
      { lbl: 'SS', x0: 0.64, y0: 0.24, x1: 0.74, y1: 0.48, c: '#ff5c6c' },
      { lbl: 'W', x0: 0.38, y0: 0.54, x1: 0.28, y1: 0.48, c: '#50e39a' },
      { lbl: 'M', x0: 0.52, y0: 0.54, x1: 0.50, y1: 0.46, c: '#50e39a' },
      { lbl: 'NI', x0: 0.72, y0: 0.55, x1: 0.62, y1: 0.46, c: '#50e39a' },
    ],
  },
  {
    name: '2-High Show -> Cover 1 Robber',
    qbRead: 'baits RPO/Slant/Crosser by showing 2-High; SS drops into low-hole Robber window at 8 yds to jump in-breakers.',
    nodes: [
      { lbl: 'CB', x0: 0.14, y0: 0.58, x1: 0.15, y1: 0.42, c: '#38bdf8' },
      { lbl: 'CB', x0: 0.86, y0: 0.58, x1: 0.85, y1: 0.42, c: '#38bdf8' },
      { lbl: 'FS', x0: 0.36, y0: 0.24, x1: 0.50, y1: 0.16, c: '#fcc934' },
      { lbl: 'SS', x0: 0.64, y0: 0.24, x1: 0.52, y1: 0.44, c: '#ff5c6c' },
      { lbl: 'W', x0: 0.40, y0: 0.56, x1: 0.33, y1: 0.50, c: '#50e39a' },
      { lbl: 'M', x0: 0.54, y0: 0.56, x1: 0.66, y1: 0.48, c: '#50e39a' },
    ],
  },
  {
    name: '1-High Show -> Tampa 2 Invert',
    qbRead: 'Looks like Cover 1/3 single-high pre-snap; walked-up Nickel bails to Deep Half while Mike runs the deep middle pole!',
    nodes: [
      { lbl: 'CB', x0: 0.14, y0: 0.55, x1: 0.13, y1: 0.48, c: '#50e39a' },
      { lbl: 'CB', x0: 0.86, y0: 0.55, x1: 0.87, y1: 0.48, c: '#50e39a' },
      { lbl: 'FS', x0: 0.50, y0: 0.20, x1: 0.30, y1: 0.20, c: '#fcc934' },
      { lbl: 'SS', x0: 0.70, y0: 0.50, x1: 0.72, y1: 0.20, c: '#ff5c6c' },
      { lbl: 'M', x0: 0.50, y0: 0.54, x1: 0.50, y1: 0.28, c: '#38bdf8' },
      { lbl: 'W', x0: 0.38, y0: 0.54, x1: 0.35, y1: 0.48, c: '#50e39a' },
    ],
  },
  {
    name: '7v7 / Flag Quarters Pattern-Match',
    qbRead: '4-across match shell: outside CBs lock #1 vertical; safeties rob #1 under if #2 goes flat.',
    nodes: [
      { lbl: 'CB', x0: 0.15, y0: 0.50, x1: 0.15, y1: 0.25, c: '#38bdf8' },
      { lbl: 'CB', x0: 0.85, y0: 0.50, x1: 0.85, y1: 0.25, c: '#38bdf8' },
      { lbl: 'FS', x0: 0.37, y0: 0.28, x1: 0.35, y1: 0.24, c: '#fcc934' },
      { lbl: 'SS', x0: 0.63, y0: 0.28, x1: 0.65, y1: 0.24, c: '#fcc934' },
      { lbl: 'STAR', x0: 0.70, y0: 0.54, x1: 0.76, y1: 0.46, c: '#50e39a' },
      { lbl: 'M', x0: 0.50, y0: 0.54, x1: 0.48, y1: 0.46, c: '#50e39a' },
    ],
  },
];

export function openCoverageDisguiseAnimatorModal(openModal) {
  const body = openModal(
    'Coverage Disguise & Rotation Animator',
    'Animate pre-snap 2-High / 1-High disguise shells into post-snap safety rotations'
  );
  if (!body) return;

  let shellIdx = 0;
  let tProgress = 0;
  let animReq = null;

  function drawShell(canvas, t) {
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    const w = canvas.width;
    const h = canvas.height;
    ctx.fillStyle = '#0e2d1d';
    ctx.fillRect(0, 0, w, h);

    const losY = h * 0.72;
    ctx.strokeStyle = 'rgba(252,201,52,0.55)';
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.moveTo(16, losY);
    ctx.lineTo(w - 16, losY);
    ctx.stroke();

    const sh = ROTATION_SHELLS[shellIdx];
    sh.nodes.forEach((n) => {
      const sx = n.x0 * w;
      const sy = n.y0 * h;
      const ex = n.x1 * w;
      const ey = n.y1 * h;
      const cx = sx + (ex - sx) * t;
      const cy = sy + (ey - sy) * t;

      ctx.strokeStyle = 'rgba(255,255,255,0.28)';
      ctx.setLineDash([5, 4]);
      ctx.beginPath();
      ctx.moveTo(sx, sy);
      ctx.lineTo(ex, ey);
      ctx.stroke();
      ctx.setLineDash([]);

      ctx.fillStyle = '#09131d';
      ctx.beginPath();
      ctx.arc(cx, cy, 15, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = n.c;
      ctx.lineWidth = 2.6;
      ctx.stroke();
      ctx.fillStyle = '#ffffff';
      ctx.font = 'bold 10.5px sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText(n.lbl, cx, cy + 4);
    });
  }

  function render() {
    if (animReq) cancelAnimationFrame(animReq);
    const sh = ROTATION_SHELLS[shellIdx];
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:10px;">
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(175px,1fr));gap:6px;">
          ${ROTATION_SHELLS.map(
            (s, idx) =>
              `<button type="button" data-sh-idx="${idx}" class="secondary-btn" style="border-color:${shellIdx === idx ? '#fcc934' : 'rgba(255,255,255,0.14)'};color:${shellIdx === idx ? '#fcc934' : '#f8fafc'};font-weight:800;">${esc(s.name)}</button>`
          ).join('')}
        </div>
        <canvas id="dc-disguise-canvas" width="600" height="290" style="width:100%;border-radius:14px;border:1px solid rgba(255,255,255,0.18);"></canvas>
        <div style="display:flex;gap:8px;">
          <button type="button" id="btn-dc-presnap" class="secondary-btn" style="flex:1;">Pre-Snap Look (0.0s)</button>
          <button type="button" id="btn-dc-animate" class="primary-btn" style="flex:1.4;font-weight:900;">▶ Snap &amp; Rotate Shell</button>
        </div>
        <div style="padding:11px;border-radius:12px;background:#0f1824;border:1px solid rgba(255,255,255,0.1);font-size:0.82rem;color:#cbd5e1;">
          <strong style="color:#fcc934;">Disguise Coaching Point:</strong> ${esc(sh.qbRead)}
        </div>
      </div>
    `;

    const cv = body.querySelector('#dc-disguise-canvas');
    drawShell(cv, tProgress);

    body.querySelectorAll('[data-sh-idx]').forEach((b) => {
      b.addEventListener('click', () => {
        shellIdx = Number(b.getAttribute('data-sh-idx'));
        tProgress = 0;
        render();
      });
    });
    body.querySelector('#btn-dc-presnap')?.addEventListener('click', () => {
      if (animReq) cancelAnimationFrame(animReq);
      tProgress = 0;
      drawShell(cv, 0);
    });
    body.querySelector('#btn-dc-animate')?.addEventListener('click', () => {
      if (animReq) cancelAnimationFrame(animReq);
      const start = performance.now();
      const dur = 950;
      function step(now) {
        if (!document.body.contains(cv)) return;
        const p = Math.min(1, (now - start) / dur);
        tProgress = 1 - Math.pow(1 - p, 3);
        drawShell(cv, tProgress);
        if (p < 1) animReq = requestAnimationFrame(step);
      }
      animReq = requestAnimationFrame(step);
    });
  }

  render();
}

// ============================================================================
// 5. MISSED-TACKLE & EXPLOSIVE-PLAY (15+ YD) LEAK TRACKER (STARTS AT 0)
// ============================================================================
const LEAK_CAUSES = [
  'Missed Open-Field Tackle',
  'Lost Outside Force / Contain',
  'Gap Wash / Cutback Seam',
  'Blown Zone / Eye Violation',
  'Missed Flag-Belt Pull',
];
const LEAK_UNITS = ['D-Line', 'Linebackers', 'Defensive Backs', 'Special Teams'];

export function openExplosiveLeakTrackerModal(game, openModal, opts = {}) {
  const body = openModal(
    'Missed-Tackle & Explosive Leak Tracker',
    'Pinpoint where 15+ yd plays and missed tackles are leaking (starts cleanly at 0)'
  );
  if (!body) return;

  let selCause = LEAK_CAUSES[0];
  let selUnit = LEAK_UNITS[1];

  function render() {
    const leaks = loadJson(STORAGE_KEY_DC_LEAKS, []);
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:12px;border-radius:13px;background:#0f1926;border:1px solid rgba(255,92,108,0.35);">
          <div style="font-size:0.74rem;font-weight:800;color:#ff5c6c;">LOG MISSED TACKLE OR 15+ YD EXPLOSIVE LEAK</div>
          <div style="display:flex;flex-wrap:wrap;gap:6px;margin-top:8px;">
            ${LEAK_UNITS.map(
              (u) =>
                `<button type="button" data-lk-unit="${esc(u)}" class="secondary-btn" style="flex:1 1 110px;border-color:${selUnit === u ? '#fcc934' : 'rgba(255,255,255,0.14)'};color:${selUnit === u ? '#fcc934' : '#f8fafc'};">${esc(u)}</button>`
            ).join('')}
          </div>
          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(160px,1fr));gap:6px;margin-top:8px;">
            ${LEAK_CAUSES.map(
              (c) =>
                `<button type="button" data-lk-cause="${esc(c)}" class="secondary-btn" style="border-color:${selCause === c ? '#ff5c6c' : 'rgba(255,255,255,0.14)'};color:${selCause === c ? '#ff8a96' : '#cbd5e1'};font-size:0.77rem;">${esc(c)}</button>`
            ).join('')}
          </div>
          <div style="display:flex;gap:8px;margin-top:9px;">
            <input id="inp-lk-yds" type="number" min="1" max="99" placeholder="Yds Allowed (e.g. 18)" style="flex:1;padding:8px 10px;border-radius:10px;background:#131f2f;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
            <button type="button" id="btn-lk-add" class="primary-btn" style="font-weight:900;">+ Log Leak</button>
          </div>
        </div>

        <div style="padding:12px;border-radius:13px;background:#0c1420;border:1px solid rgba(255,255,255,0.1);">
          <strong style="font-size:0.8rem;color:#fcc934;">VERIFIED LEAK LEDGER (${leaks.length} LOGGED)</strong>
          ${
            leaks.length === 0
              ? `<div style="font-size:0.82rem;color:#94a3b8;margin-top:6px;">0 missed tackles or explosive leaks logged — zero artificial stats.</div>`
              : `<div style="display:flex;flex-direction:column;gap:6px;margin-top:8px;">
                  ${leaks
                    .slice()
                    .reverse()
                    .map(
                      (l) =>
                        `<div style="padding:8px 10px;border-radius:9px;background:#131d2b;font-size:0.8rem;color:#f8fafc;display:flex;justify-content:space-between;">
                          <span><strong>P${l.period} • ${esc(l.unit)}</strong> — ${esc(l.cause)}</span>
                          <strong style="color:#ff5c6c;">+${l.yards} yds</strong>
                        </div>`
                    )
                    .join('')}
                </div>
                <div style="display:flex;gap:8px;margin-top:10px;">
                  <button type="button" id="btn-lk-csv" class="secondary-btn" style="flex:1;color:#7dd3fc;">Export Leak Audit .CSV</button>
                  <button type="button" id="btn-lk-clear" class="secondary-btn" style="color:#ff5c6c;">Clear (0)</button>
                </div>`
          }
        </div>
      </div>
    `;

    body.querySelectorAll('[data-lk-unit]').forEach((b) => {
      b.addEventListener('click', () => {
        selUnit = b.getAttribute('data-lk-unit');
        render();
      });
    });
    body.querySelectorAll('[data-lk-cause]').forEach((b) => {
      b.addEventListener('click', () => {
        selCause = b.getAttribute('data-lk-cause');
        render();
      });
    });
    body.querySelector('#btn-lk-add')?.addEventListener('click', () => {
      const yds = Math.max(1, Number(body.querySelector('#inp-lk-yds')?.value) || 15);
      const next = [
        ...loadJson(STORAGE_KEY_DC_LEAKS, []),
        { period: game?.period || 1, unit: selUnit, cause: selCause, yards: yds },
      ];
      saveJson(STORAGE_KEY_DC_LEAKS, next);
      opts.onNotify?.(`Logged ${selUnit} leak (+${yds} yds)`);
      render();
    });
    body.querySelector('#btn-lk-csv')?.addEventListener('click', () => {
      const rows = ['Entry,Period,Unit,Cause,YardsAllowed'];
      leaks.forEach((l, i) => {
        rows.push(`${i + 1},${l.period},${csvEscape(l.unit)},${csvEscape(l.cause)},${l.yards}`);
      });
      downloadTextFile('dc-leak-audit.csv', 'text/csv', rows.join('\n'));
    });
    body.querySelector('#btn-lk-clear')?.addEventListener('click', () => {
      saveJson(STORAGE_KEY_DC_LEAKS, []);
      render();
    });
  }

  render();
}

// ============================================================================
// 6. THIRD-DOWN "GET OFF THE FIELD" STOP TRACKER & GRADE (STARTS AT 0/0)
// ============================================================================
const STOP_BUCKETS = [
  { id: 'short', label: '3rd & Short (1–2 Yds)' },
  { id: 'med', label: '3rd & Medium (3–6 Yds)' },
  { id: 'long', label: '3rd & Long (7+ Yds)' },
  { id: 'fourth', label: '4th-Down Money Stop' },
];

function computeStopGrade(stops, total) {
  if (total === 0) return { grade: '—', color: '#94a3b8', note: '0/0 Money Downs logged' };
  const pct = Math.round((stops / total) * 100);
  if (pct >= 70) return { grade: 'A+', color: '#50e39a', note: `${pct}% Championship Stop Rate!` };
  if (pct >= 62) return { grade: 'A', color: '#50e39a', note: `${pct}% Elite Get-Off-The-Field Rate` };
  if (pct >= 54) return { grade: 'B', color: '#fcc934', note: `${pct}% Solid Sideline Stop Rate` };
  if (pct >= 45) return { grade: 'C', color: '#38bdf8', note: `${pct}% Needs Tighter 3rd-Down Rush/Shell` };
  return { grade: 'D', color: '#ff5c6c', note: `${pct}% Opponent Converting Money Downs` };
}

export function openThirdDownStopGradeModal(_game, openModal) {
  const body = openModal(
    '3rd-Down "Get Off The Field" Grade',
    'Track defensive 3rd & 4th down stops by distance bucket (starts cleanly at 0/0)'
  );
  if (!body) return;

  function loadData() {
    const d = loadJson(STORAGE_KEY_DC_3RDDOWN, {});
    const out = {};
    STOP_BUCKETS.forEach((b) => {
      out[b.id] = {
        stops: Number(d?.[b.id]?.stops || 0),
        conv: Number(d?.[b.id]?.conv || 0),
      };
    });
    return out;
  }

  function render() {
    const state = loadData();
    let totStops = 0;
    let totAtt = 0;
    STOP_BUCKETS.forEach((b) => {
      totStops += state[b.id].stops;
      totAtt += state[b.id].stops + state[b.id].conv;
    });
    const g = computeStopGrade(totStops, totAtt);

    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:14px;border-radius:14px;background:linear-gradient(135deg,#0f231d,#0b1320);border:1px solid ${g.color};text-align:center;">
          <div style="font-size:0.73rem;font-weight:900;color:#fcc934;letter-spacing:0.08em;">DEFENSIVE MONEY-DOWN GRADE</div>
          <div style="font-size:2.4rem;font-weight:900;color:${g.color};margin:2px 0;">${g.grade}  (${totStops}/${totAtt} STOPS)</div>
          <div style="font-size:0.82rem;color:#cbd5e1;">${esc(g.note)}</div>
        </div>

        ${STOP_BUCKETS.map((b) => {
          const st = state[b.id].stops;
          const cv = state[b.id].conv;
          const tot = st + cv;
          const pct = tot > 0 ? `${Math.round((st / tot) * 100)}%` : '0/0';
          return `
            <div style="padding:11px;border-radius:12px;background:#0f1824;border:1px solid rgba(255,255,255,0.1);display:flex;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:8px;">
              <div>
                <strong style="font-size:0.86rem;color:#ffffff;">${esc(b.label)}</strong>
                <div style="font-size:0.77rem;color:#94a3b8;">Stops: <strong style="color:#50e39a;">${st}</strong> • Converted: <strong style="color:#ff5c6c;">${cv}</strong> (${pct})</div>
              </div>
              <div style="display:flex;gap:6px;">
                <button type="button" data-3d-bucket="${b.id}" data-3d-res="stops" style="padding:7px 11px;border-radius:9px;border:none;background:#50e39a;color:#09131c;font-weight:900;cursor:pointer;">+ Stop!</button>
                <button type="button" data-3d-bucket="${b.id}" data-3d-res="conv" style="padding:7px 11px;border-radius:9px;border:1px solid rgba(255,92,108,0.5);background:rgba(255,92,108,0.14);color:#ff8a96;font-weight:800;cursor:pointer;">+ Allowed 1st</button>
              </div>
            </div>
          `;
        }).join('')}

        ${
          totAtt > 0
            ? `<button type="button" id="btn-3d-reset" class="secondary-btn" style="color:#ff5c6c;">Reset All Buckets (0/0)</button>`
            : ''
        }
      </div>
    `;

    body.querySelectorAll('[data-3d-bucket]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const bk = btn.getAttribute('data-3d-bucket');
        const res = btn.getAttribute('data-3d-res');
        const cur = loadData();
        cur[bk][res] += 1;
        saveJson(STORAGE_KEY_DC_3RDDOWN, cur);
        render();
      });
    });
    body.querySelector('#btn-3d-reset')?.addEventListener('click', () => {
      saveJson(STORAGE_KEY_DC_3RDDOWN, {});
      render();
    });
  }

  render();
}
