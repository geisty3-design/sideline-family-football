// Sideline Family — Wave 7 of 10 (Wave 24 / v8.6.0):
// QB & Offensive Coordinator Intelligence Suite (Hub 3: Coach & Playbook)
// 1. Scripted Opening-12 Plays Sequencer
// 2. 6-Box Situational Call-Sheet Matrix (Auto-highlights live down/yardline + 1080x1350 PNG)
// 3. Youth / HS RPO & Read-Option Decision Trainer (Starts cleanly at 0/0 reps)
// 4. Pass-Protection Slide Board (Half-Slide, Full-Slide, Big-on-Big, Sprint-Out SVG + Hot Read)
// 5. Motion & Shift Timing Choreographer (Jet, Orbit, Return, TE Trade + Division Legality Check)
// 6. Dynamic 2-Point Conversion Chart (+2 Youth/BAYFL Kicked PAT vs +1/+2 Standard)
// 7. Real-Time Down-and-Distance Self-Scout Efficiency Grade (Starts cleanly at 0 plays + .CSV)

import { getLevelById } from './presets.js';

const OPENING_12_KEY = 'sideline_v86_opening12_script_v1';
const MATRIX_6BOX_KEY = 'sideline_v86_situational_6box_v1';
const RPO_TRAINER_KEY = 'sideline_v86_rpo_trainer_v1';
const PASS_PROT_KEY = 'sideline_v86_pass_prot_board_v1';
const MOTION_TIMING_KEY = 'sideline_v86_motion_timing_v1';
const SELF_SCOUT_KEY = 'sideline_v86_self_scout_eff_v1';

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
    // ignore storage errors
  }
}

function downloadTextFile(content, filename, mime = 'text/csv;charset=utf-8;') {
  const blob = new Blob([content], { type: mime });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1800);
}

// ============================================================================
// 1. SCRIPTED OPENING-12 PLAYS SEQUENCER
// ============================================================================

export function openScriptedOpening12Modal(game, openModal, opts = {}) {
  const st = loadJson(OPENING_12_KEY, {
    activeIdx: 0,
    slots: Array.from({ length: 12 }, (_, i) => ({
      num: i + 1,
      personnel: '11',
      hash: 'M',
      formation: '',
      playCall: '',
      ran: false,
      yards: 0,
    })),
  });

  const render = () => {
    const ranSlots = st.slots.filter((s) => s.ran);
    const totalYds = ranSlots.reduce((acc, s) => acc + Number(s.yards || 0), 0);

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:12px 14px;border-radius:14px;background:linear-gradient(135deg,rgba(19,43,33,0.88),rgba(12,18,28,0.96));border:1px solid rgba(80,227,154,0.35);display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div>
            <div style="font-size:0.72rem;font-weight:900;color:#50e39a;text-transform:uppercase;letter-spacing:0.08em;">Opening Drive Sequencer</div>
            <div style="font-size:1.02rem;font-weight:900;color:#fff;margin-top:2px;">Scripted Opening-12 Plays • Next Up: #${
              st.activeIdx + 1
            }</div>
          </div>
          <span style="padding:4px 10px;border-radius:999px;background:#0b121b;border:1px solid rgba(252,201,52,0.4);color:#fcc934;font-size:0.76rem;font-weight:900;">
            Executed: ${ranSlots.length}/12 • Net: ${totalYds >= 0 ? `+${totalYds}` : totalYds} yds
          </span>
        </div>

        <div style="display:flex;flex-direction:column;gap:6px;max-height:360px;overflow-y:auto;">
          ${st.slots
            .map((s, idx) => {
              const isNext = idx === st.activeIdx;
              return `
                <div style="padding:8px 10px;border-radius:11px;background:${
                  isNext ? 'rgba(252,201,52,0.12)' : 'rgba(12,18,28,0.9)'
                };border:1px solid ${
                isNext ? '#fcc934' : s.ran ? 'rgba(80,227,154,0.35)' : 'rgba(255,255,255,0.09)'
              };display:grid;grid-template-columns:34px 58px 50px 1fr 1.3fr auto;gap:6px;align-items:center;">
                  <button type="button" data-v86-op-next="${idx}" style="padding:5px 0;border-radius:8px;background:${
                isNext ? '#fcc934' : '#16202e'
              };color:${isNext ? '#10161e' : '#fff'};font-weight:900;border:none;cursor:pointer;font-size:0.76rem;">#${
                s.num
              }</button>
                  <select data-v86-op-pers="${idx}" style="padding:5px;border-radius:7px;background:#0a1018;color:#cbd5e1;border:1px solid rgba(255,255,255,0.12);font-size:0.75rem;">
                    ${['11', '12', '21', '10', '22', 'Flag'].map((p) => `<option value="${p}" ${s.personnel === p ? 'selected' : ''}>${p}</option>`).join('')}
                  </select>
                  <select data-v86-op-hash="${idx}" style="padding:5px;border-radius:7px;background:#0a1018;color:#cbd5e1;border:1px solid rgba(255,255,255,0.12);font-size:0.75rem;">
                    ${['L', 'M', 'R'].map((h) => `<option value="${h}" ${s.hash === h ? 'selected' : ''}>${h}</option>`).join('')}
                  </select>
                  <input type="text" data-v86-op-form="${idx}" value="${esc(s.formation)}" placeholder="Formation" style="padding:6px 8px;border-radius:8px;background:#0a1018;color:#fff;border:1px solid rgba(255,255,255,0.12);font-size:0.78rem;" />
                  <input type="text" data-v86-op-call="${idx}" value="${esc(s.playCall)}" placeholder="Play Call &amp; Tag" style="padding:6px 8px;border-radius:8px;background:#0a1018;color:#fff;border:1px solid rgba(255,255,255,0.12);font-size:0.78rem;" />
                  <div style="display:flex;align-items:center;gap:4px;">
                    <input type="number" data-v86-op-yds="${idx}" value="${s.ran ? s.yards : ''}" placeholder="Yds" style="width:52px;padding:5px;border-radius:7px;background:#0a1018;color:#50e39a;border:1px solid rgba(255,255,255,0.12);font-size:0.76rem;" />
                    <button type="button" data-v86-op-ran="${idx}" style="padding:5px 8px;border-radius:7px;background:${
                s.ran ? 'rgba(80,227,154,0.22)' : '#172332'
              };color:${s.ran ? '#50e39a' : '#cbd5e1'};border:1px solid rgba(255,255,255,0.12);cursor:pointer;font-size:0.73rem;font-weight:800;">${
                s.ran ? '✓' : 'Log'
              }</button>
                  </div>
                </div>`;
            })
            .join('')}
        </div>

        <div style="display:flex;justify-content:space-between;flex-wrap:wrap;gap:8px;">
          <button id="v86-op-reset-run" type="button" class="secondary-btn" style="padding:7px 12px;font-size:0.78rem;">Reset Results to 0</button>
          <button id="v86-op-csv" type="button" class="primary-btn" style="padding:7px 14px;font-size:0.79rem;">Export Opening-12 .CSV</button>
        </div>
      </div>
    `;

    openModal('Scripted Opening-12 Plays Sequencer', html);

    const syncRow = (idx) => {
      const slot = st.slots[idx];
      if (!slot) return;
      slot.personnel = document.querySelector(`[data-v86-op-pers="${idx}"]`)?.value || '11';
      slot.hash = document.querySelector(`[data-v86-op-hash="${idx}"]`)?.value || 'M';
      slot.formation = document.querySelector(`[data-v86-op-form="${idx}"]`)?.value || '';
      slot.playCall = document.querySelector(`[data-v86-op-call="${idx}"]`)?.value || '';
      const rawY = document.querySelector(`[data-v86-op-yds="${idx}"]`)?.value;
      if (rawY !== '' && rawY !== undefined) {
        slot.yards = parseInt(rawY, 10) || 0;
      }
      saveJson(OPENING_12_KEY, st);
    };

    st.slots.forEach((_, idx) => {
      ['pers', 'hash', 'form', 'call', 'yds'].forEach((f) => {
        document.querySelector(`[data-v86-op-${f}="${idx}"]`)?.addEventListener('change', () => syncRow(idx));
      });
    });

    document.querySelectorAll('[data-v86-op-next]').forEach((b) => {
      b.addEventListener('click', () => {
        st.activeIdx = Number(b.getAttribute('data-v86-op-next'));
        saveJson(OPENING_12_KEY, st);
        render();
      });
    });

    document.querySelectorAll('[data-v86-op-ran]').forEach((b) => {
      b.addEventListener('click', () => {
        const idx = Number(b.getAttribute('data-v86-op-ran'));
        syncRow(idx);
        st.slots[idx].ran = !st.slots[idx].ran;
        if (st.slots[idx].ran && st.activeIdx === idx && idx < 11) {
          st.activeIdx = idx + 1;
        }
        saveJson(OPENING_12_KEY, st);
        render();
      });
    });

    document.getElementById('v86-op-reset-run')?.addEventListener('click', () => {
      st.activeIdx = 0;
      st.slots.forEach((s) => {
        s.ran = false;
        s.yards = 0;
      });
      saveJson(OPENING_12_KEY, st);
      render();
    });

    document.getElementById('v86-op-csv')?.addEventListener('click', () => {
      const rows = ['Play_Num,Personnel,Hash,Formation,Play_Call,Executed,Yards'];
      st.slots.forEach((s) => {
        rows.push(
          `${s.num},"${s.personnel}","${s.hash}","${String(s.formation).replace(/"/g, '""')}","${String(
            s.playCall
          ).replace(/"/g, '""')}",${s.ran ? 'YES' : 'NO'},${s.ran ? s.yards : 0}`
        );
      });
      downloadTextFile(rows.join('\n'), 'opening-12-script.csv');
    });
  };

  render();
}

// ============================================================================
// 2. 6-BOX SITUATIONAL CALL-SHEET MATRIX
// ============================================================================

const SIX_BOX_DEFS = [
  { key: 'backed_up', title: '1. Backed Up (Own 1–10)', color: '#ff5c6c', hint: 'Max protect, quick game, A/B gap safe' },
  { key: 'open_1st', title: '2. Open Field (1st & 2nd)', color: '#50e39a', hint: 'Base run, RPO & play-action shots' },
  { key: 'third_short', title: '3. 3rd / 4th & Short (1–3)', color: '#fcc934', hint: 'QB sneak, heavy power, rub flat' },
  { key: 'third_long', title: '4. 3rd & Medium / Long (4+)', color: '#38bdf8', hint: 'Sticks mesh, flood, screen vs blitz' },
  { key: 'red_zone', title: '5. Red Zone (Inside Opp 20)', color: '#c084fc', hint: 'Compressed spacing, corner/whip, fade' },
  { key: 'goalline_2pt', title: '6. Goal-Line & Must-Have 2-Pt', color: '#fb923c', hint: 'Best 3 money calls for +2 or TD' },
];

function detectLiveBoxKey(game) {
  const ballOn = Number(game?.ballOn ?? 25);
  const down = Number(game?.down ?? 1);
  const toGo = Number(game?.toGo ?? 10);
  if (ballOn >= 95 || (ballOn <= 5 && game?.possession === 'home')) return 'goalline_2pt';
  if (ballOn >= 80) return 'red_zone';
  if (ballOn <= 10) return 'backed_up';
  if (down >= 3 && toGo <= 3) return 'third_short';
  if (down >= 3) return 'third_long';
  return 'open_1st';
}

export function openSituational6BoxMatrixModal(game, openModal, opts = {}) {
  const st = loadJson(MATRIX_6BOX_KEY, {
    boxes: {
      backed_up: '',
      open_1st: '',
      third_short: '',
      third_long: '',
      red_zone: '',
      goalline_2pt: '',
    },
  });

  const activeBox = detectLiveBoxKey(game);
  const html = `
    <div style="display:flex;flex-direction:column;gap:12px;">
      <div style="padding:11px 14px;border-radius:13px;background:rgba(15,23,34,0.94);border:1px solid rgba(252,201,52,0.4);">
        <div style="font-size:0.72rem;font-weight:900;color:#fcc934;text-transform:uppercase;">Live Situational Auto-Highlight</div>
        <div style="font-size:0.95rem;font-weight:900;color:#fff;margin-top:2px;">
          Live Down ${game?.down || 1} &amp; ${game?.toGo || 10} @ ${game?.ballOn ?? 25}-Yd → Active Box: <span style="color:#50e39a;">${esc(
    SIX_BOX_DEFS.find((b) => b.key === activeBox)?.title || ''
  )}</span>
        </div>
      </div>

      <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(235px,1fr));gap:9px;">
        ${SIX_BOX_DEFS.map((b) => {
          const isLiveBox = b.key === activeBox;
          return `
            <div style="padding:10px;border-radius:12px;background:rgba(12,18,28,0.92);border:${
              isLiveBox ? `2px solid ${b.color}` : '1px solid rgba(255,255,255,0.1)'
            };display:flex;flex-direction:column;gap:6px;">
              <div style="display:flex;justify-content:space-between;align-items:center;">
                <span style="font-size:0.8rem;font-weight:900;color:${b.color};">${esc(b.title)}</span>
                ${
                  isLiveBox
                    ? `<span style="padding:2px 7px;border-radius:999px;background:${b.color};color:#10161e;font-size:0.66rem;font-weight:900;">LIVE</span>`
                    : ''
                }
              </div>
              <div style="font-size:0.71rem;color:#94a3b8;">${esc(b.hint)}</div>
              <textarea data-v86-box="${b.key}" rows="3" placeholder="Enter top 3–4 calls (1 per line)..." style="width:100%;padding:7px 9px;border-radius:8px;background:#080e16;color:#fff;border:1px solid rgba(255,255,255,0.12);font-size:0.78rem;resize:vertical;">${esc(
            st.boxes[b.key] || ''
          )}</textarea>
            </div>`;
        }).join('')}
      </div>

      <div style="display:flex;justify-content:flex-end;gap:8px;">
        <button id="v86-box-save" type="button" class="secondary-btn" style="padding:7px 14px;font-size:0.78rem;">Save Call Sheet</button>
        <button id="v86-box-png" type="button" class="primary-btn" style="padding:7px 14px;font-size:0.78rem;">Download 1080×1350 .PNG</button>
      </div>
    </div>
  `;

  openModal('6-Box Situational Call-Sheet Matrix', html);

  const syncAll = () => {
    SIX_BOX_DEFS.forEach((b) => {
      st.boxes[b.key] = document.querySelector(`[data-v86-box="${b.key}"]`)?.value || '';
    });
    saveJson(MATRIX_6BOX_KEY, st);
  };

  document.querySelectorAll('[data-v86-box]').forEach((ta) => ta.addEventListener('change', syncAll));
  document.getElementById('v86-box-save')?.addEventListener('click', () => {
    syncAll();
    if (typeof opts.onNotify === 'function') opts.onNotify('Saved 6-Box Call-Sheet Matrix');
  });

  document.getElementById('v86-box-png')?.addEventListener('click', () => {
    syncAll();
    const canvas = document.createElement('canvas');
    canvas.width = 1080;
    canvas.height = 1350;
    const ctx = canvas.getContext('2d');
    ctx.fillStyle = '#070e18';
    ctx.fillRect(0, 0, 1080, 1350);
    ctx.fillStyle = '#fcc934';
    ctx.fillRect(0, 0, 1080, 12);
    ctx.font = '900 38px system-ui, sans-serif';
    ctx.fillText('6-BOX OFFENSIVE COORDINATOR CALL SHEET', 54, 78);
    ctx.fillStyle = '#94a3b8';
    ctx.font = '700 22px system-ui, sans-serif';
    ctx.fillText(`${game?.homeName || 'Home'} vs ${game?.awayName || 'Away'} • Laminated Gameday Matrix`, 54, 114);

    SIX_BOX_DEFS.forEach((b, i) => {
      const col = i % 2;
      const row = Math.floor(i / 2);
      const x = 48 + col * 500;
      const y = 152 + row * 375;
      ctx.fillStyle = '#0f1826';
      ctx.fillRect(x, y, 484, 352);
      ctx.fillStyle = b.color;
      ctx.fillRect(x, y, 484, 8);
      ctx.font = '900 23px system-ui, sans-serif';
      ctx.fillText(b.title, x + 20, y + 42);
      ctx.fillStyle = '#ffffff';
      ctx.font = '700 21px system-ui, sans-serif';
      const lines = String(st.boxes[b.key] || '—').split('\n').slice(0, 8);
      lines.forEach((ln, li) => {
        ctx.fillText(ln.slice(0, 40), x + 20, y + 84 + li * 32);
      });
    });

    canvas.toBlob((blob) => {
      if (!blob) return;
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = '6-box-coordinator-callsheet.png';
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(url), 1800);
    }, 'image/png');
  });
}

// ============================================================================
// 3. YOUTH / HS RPO & READ-OPTION DECISION TRAINER
// ============================================================================

const RPO_SCENARIOS = [
  {
    concept: 'Inside Zone Read (1st-Level C-Gap DE Key)',
    cue: 'Unblocked backside DE squeezes hard down the line toward RB mesh point.',
    correct: 'pull_qb',
    options: [
      ['give_rb', 'Give to RB Inside Zone'],
      ['pull_qb', 'QB Pull & Replace C-Gap Outside'],
      ['throw_bubble', 'Throw Pre-Snap Bubble'],
    ],
    coachingPoint: 'When the unblocked C-gap end crashes flat down the LOS, QB pulls and replaces his vacated contain lane.',
  },
  {
    concept: 'Inside Zone + Slot Bubble RPO (2nd-Level Apex Overhang Key)',
    cue: '6 defenders in box; nickel/overhang defender creeps inside B-gap at snap leaving 2-on-1 outside.',
    correct: 'throw_bubble',
    options: [
      ['give_rb', 'Hand Off Inside Zone Into 7-Man Box'],
      ['throw_bubble', 'Pull & Fire Quick Slot Bubble Outside'],
      ['pull_qb', 'QB Keep Around Backside'],
    ],
    coachingPoint: 'Apex overhang cheated into run fit—take the free perimeter leverage with an immediate catch-and-throw.',
  },
  {
    concept: 'Power Read / Inverted Veer (Play-Side EMOL Key)',
    cue: 'Play-side defensive end widens upfield to take away RB jet sweep.',
    correct: 'qb_power',
    options: [
      ['give_sweep', 'Give Outside Jet Sweep'],
      ['qb_power', 'QB Pull & Follow Pulling Guard Inside'],
      ['throw_fade', 'Check Fade'],
    ],
    coachingPoint: 'Play-side end widened with sweep motion—QB pulls and follows pulling backside guard downhill.',
  },
  {
    concept: 'Glance / Slant RPO (3rd-Level Safety Fit Key)',
    cue: 'Single-high or quarters safety triggers downhill at snap to fill alley; CB aligned 7 yds outside leverage.',
    correct: 'throw_glance',
    options: [
      ['give_rb', 'Give Inside Run Into Triggering Safety'],
      ['throw_glance', 'Pull & Drill Skinny Glance Behind LB'],
      ['throw_dirt', 'Throw Ball Away'],
    ],
    coachingPoint: 'Safety vacated the middle window and CB has outside leverage—hit the 5-step skinny Glance in stride.',
  },
];

export function openRpoReadOptionTrainerModal(openModal) {
  const st = loadJson(RPO_TRAINER_KEY, {
    idx: 0,
    correctReps: 0,
    totalReps: 0,
    lastFeedback: '',
    lastOk: true,
  });

  const render = () => {
    const sc = RPO_SCENARIOS[st.idx % RPO_SCENARIOS.length];
    const pct = st.totalReps > 0 ? Math.round((st.correctReps * 100) / st.totalReps) : 0;

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:12px 14px;border-radius:14px;background:rgba(15,23,34,0.94);border:1px solid rgba(56,189,248,0.4);display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div>
            <div style="font-size:0.72rem;font-weight:900;color:#38bdf8;text-transform:uppercase;">QB Conflict-Defender Key Lab</div>
            <div style="font-size:1.0rem;font-weight:900;color:#fff;">RPO &amp; Read-Option Decision Trainer</div>
          </div>
          <span style="padding:4px 10px;border-radius:999px;background:#0a1018;border:1px solid rgba(80,227,154,0.45);color:#50e39a;font-size:0.76rem;font-weight:900;">
            QB Reps: ${st.correctReps}/${st.totalReps} (${pct}%)
          </span>
        </div>

        <div style="padding:14px;border-radius:12px;background:#0b121c;border:1px solid rgba(252,201,52,0.35);">
          <div style="font-size:0.76rem;font-weight:900;color:#fcc934;">CONCEPT ${
            (st.idx % RPO_SCENARIOS.length) + 1
          }/${RPO_SCENARIOS.length}: ${esc(sc.concept)}</div>
          <div style="font-size:0.92rem;font-weight:800;color:#fff;margin-top:6px;">Defensive Key Read: “${esc(sc.cue)}”</div>
          <div style="display:flex;flex-direction:column;gap:7px;margin-top:12px;">
            ${sc.options
              .map(
                ([code, lbl]) => `
                <button type="button" data-v86-rpo-ans="${code}" style="text-align:left;padding:10px 12px;border-radius:10px;background:#142030;color:#fff;border:1px solid rgba(255,255,255,0.14);font-weight:800;font-size:0.83rem;cursor:pointer;">
                  ▸ ${esc(lbl)}
                </button>`
              )
              .join('')}
          </div>
        </div>

        ${
          st.lastFeedback
            ? `<div style="padding:10px 12px;border-radius:11px;background:rgba(12,19,29,0.9);border:1px solid ${
                st.lastOk ? '#50e39a' : '#ff5c6c'
              };font-size:0.8rem;color:${st.lastOk ? '#50e39a' : '#fca5a5'};font-weight:700;">
                ${esc(st.lastFeedback)}
              </div>`
            : ''
        }

        <div style="display:flex;justify-content:space-between;">
          <button id="v86-rpo-reset" type="button" class="secondary-btn" style="padding:7px 12px;font-size:0.78rem;">Reset Reps to 0/0</button>
          <button id="v86-rpo-next" type="button" class="primary-btn" style="padding:7px 14px;font-size:0.78rem;">Next Read Key ›</button>
        </div>
      </div>
    `;

    openModal('RPO & Read-Option Decision Trainer', html);

    document.querySelectorAll('[data-v86-rpo-ans]').forEach((b) => {
      b.addEventListener('click', () => {
        const pick = b.getAttribute('data-v86-rpo-ans');
        const ok = pick === sc.correct;
        st.totalReps += 1;
        if (ok) st.correctReps += 1;
        st.lastOk = ok;
        st.lastFeedback = `${ok ? '✓ CORRECT READ: ' : '✕ WRONG KEY: '}${sc.coachingPoint}`;
        saveJson(RPO_TRAINER_KEY, st);
        render();
      });
    });

    document.getElementById('v86-rpo-next')?.addEventListener('click', () => {
      st.idx = (st.idx + 1) % RPO_SCENARIOS.length;
      st.lastFeedback = '';
      saveJson(RPO_TRAINER_KEY, st);
      render();
    });

    document.getElementById('v86-rpo-reset')?.addEventListener('click', () => {
      st.correctReps = 0;
      st.totalReps = 0;
      st.lastFeedback = '';
      saveJson(RPO_TRAINER_KEY, st);
      render();
    });
  };

  render();
}

// ============================================================================
// 4. PASS-PROTECTION SLIDE BOARD (Half-Slide, Full-Slide, RB Check)
// ============================================================================

const PROT_SCHEMES = [
  {
    key: 'half_left',
    name: 'Half-Slide Left (Man Right + RB Check)',
    rules: 'LT-LG-C zone-slide 3 gaps left (A/B/C). RG & RT lock Big-on-Big man right. RB checks Mike-to-Sam right; QB hot off weak edge overload.',
    arrows: [-28, -28, -28, 0, 14],
    rbDir: 'Right Check-Release',
  },
  {
    key: 'half_right',
    name: 'Half-Slide Right (Man Left + RB Check)',
    rules: 'C-RG-RT zone-slide 3 gaps right. LT & LG lock Big-on-Big man left. RB checks Will-to-Edge left; QB sights hot slant if 3 rushers overload man side.',
    arrows: [-14, 0, 28, 28, 28],
    rbDir: 'Left Check-Release',
  },
  {
    key: 'full_jet',
    name: 'Full-Slide 6-Man Jet Protection',
    rules: 'All 5 O-Linemen full-slide gap-left; RB seals backside play-side C-gap end without releasing. Solid vs interior twists & stunts.',
    arrows: [-30, -30, -30, -30, -30],
    rbDir: 'Firm Backside DE Block',
  },
  {
    key: 'bob_pa',
    name: 'Big-on-Big 7-Man Play-Action Max',
    rules: '5 O-Linemen + inline TE lock 4 down + 2 LBs; RB play-fakes and scans inside-out for delayed green-dog blitzer.',
    arrows: [0, 0, 0, 0, 0],
    rbDir: 'Play-Fake -> Middle Scan',
  },
  {
    key: 'sprint_right',
    name: 'Sprint-Out Roll Right',
    rules: 'RT & RG reach-hook play-side edge; C-LG-LT hinge backside to cut off pursuit; RB logs/pins play-side contain edge at 5 yds.',
    arrows: [18, 20, 24, 32, 36],
    rbDir: 'Lead Pin Play-Side Edge',
  },
];

export function openPassProtectionSlideBoardModal(openModal) {
  const st = loadJson(PASS_PROT_KEY, { schemeKey: 'half_left', front: '4-3 Over' });

  const render = () => {
    const scheme = PROT_SCHEMES.find((s) => s.key === st.schemeKey) || PROT_SCHEMES[0];
    const olNames = ['LT', 'LG', 'C', 'RG', 'RT'];
    const xs = [110, 175, 240, 305, 370];

    const svg = `
      <svg viewBox="0 0 480 210" style="width:100%;height:auto;border-radius:12px;background:#091712;border:1px solid rgba(80,227,154,0.3);">
        <line x1="20" y1="105" x2="460" y2="105" stroke="rgba(252,201,52,0.45)" stroke-dasharray="6 4" stroke-width="2" />
        <text x="26" y="24" fill="#fcc934" font-size="12" font-weight="800">DEF FRONT: ${esc(st.front)} • ${esc(scheme.name)}</text>
        ${xs
          .map((x, i) => {
            const dx = scheme.arrows[i] || 0;
            return `
              <line x1="${x}" y1="125" x2="${x + dx}" y2="82" stroke="#50e39a" stroke-width="3.5" stroke-linecap="round" />
              <circle cx="${x + dx}" cy="82" r="4" fill="#50e39a" />
              <circle cx="${x}" cy="128" r="17" fill="#13263a" stroke="#fcc934" stroke-width="2.2" />
              <text x="${x}" y="133" text-anchor="middle" fill="#fff" font-size="11" font-weight="900">${olNames[i]}</text>
            `;
          })
          .join('')}
        <circle cx="240" cy="176" r="15" fill="#3b1822" stroke="#ff5c6c" stroke-width="2" />
        <text x="240" y="180" text-anchor="middle" fill="#fff" font-size="11" font-weight="900">QB</text>
        <circle cx="292" cy="176" r="15" fill="#152b22" stroke="#38bdf8" stroke-width="2" />
        <text x="292" y="180" text-anchor="middle" fill="#38bdf8" font-size="11" font-weight="900">RB</text>
        <text x="240" y="203" text-anchor="middle" fill="#94a3b8" font-size="11" font-weight="700">RB Rule: ${esc(scheme.rbDir)}</text>
      </svg>
    `;

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:grid;grid-template-columns:1.5fr 1fr;gap:8px;">
          <select id="v86-prot-scheme" style="padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);">
            ${PROT_SCHEMES.map((s) => `<option value="${s.key}" ${s.key === scheme.key ? 'selected' : ''}>${esc(s.name)}</option>`).join('')}
          </select>
          <select id="v86-prot-front" style="padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);">
            ${['4-3 Over', '3-4 Odd Okie', 'Bear / 5-2 Youth', 'Nickel Double-A Blitz'].map((f) => `<option value="${f}" ${st.front === f ? 'selected' : ''}>${f}</option>`).join('')}
          </select>
        </div>
        ${svg}
        <div style="padding:11px 13px;border-radius:12px;background:rgba(12,18,28,0.92);border:1px solid rgba(255,255,255,0.1);font-size:0.81rem;color:#e2e8f0;">
          <strong style="color:#fcc934;">Coaching Rules &amp; QB Hot Key:</strong> ${esc(scheme.rules)}
        </div>
      </div>
    `;

    openModal('Pass-Protection Slide Board', html);

    document.getElementById('v86-prot-scheme')?.addEventListener('change', (e) => {
      st.schemeKey = e.target.value;
      saveJson(PASS_PROT_KEY, st);
      render();
    });
    document.getElementById('v86-prot-front')?.addEventListener('change', (e) => {
      st.front = e.target.value;
      saveJson(PASS_PROT_KEY, st);
      render();
    });
  };

  render();
}

// ============================================================================
// 5. MOTION & SHIFT TIMING CHOREOGRAPHER
// ============================================================================

const MOTION_PRESETS = [
  {
    key: 'jet_sweep',
    name: 'Full-Speed Jet Sweep Motion',
    cadence: 'Set (1.0s pause) → Slot starts on "READY" → Hits C-gap/QB mesh at full speed on "GO"',
    forwardAtSnap: false,
    note: 'Motion player MUST travel parallel or backward to LOS at the snap (turning upfield prior to snap = 5-yd Illegal Motion).',
  },
  {
    key: 'orbit_return',
    name: 'Orbit Behind QB (RPO / Screen)',
    cadence: 'Set (1.0s) → Motion starts on "SET-HUT 1" → Loops 4 yds behind QB heels on "HUT 2"',
    forwardAtSnap: false,
    note: 'Creates instant 3x1 leverage swing without crossing QB mesh point.',
  },
  {
    key: 'te_trade',
    name: 'TE Trade / Shift (Full 1-Sec Set Rule)',
    cadence: 'Shift on "SHIFT" → Entire 11-man offense freezes 1.0 full second → Snap on "GO"',
    forwardAtSnap: false,
    note: 'Because 2+ players or an inline TE resets stance, all 11 offensive players must come to a complete 1-second stop before the snap.',
  },
  {
    key: 'cfl_waggle',
    name: 'High-Speed Forward Waggle toward LOS',
    cadence: 'Receiver sprints downhill toward LOS prior to snap',
    forwardAtSnap: true,
    note: 'LEGAL ONLY IN CANADIAN (CFL) RULES — 5-yard Illegal Motion foul in BAYFL, Youth, NFHS, NCAA & NFL!',
  },
];

export function openMotionShiftChoreographerModal(game, openModal) {
  const st = loadJson(MOTION_TIMING_KEY, { key: 'jet_sweep' });
  const render = () => {
    const lvl = getLevelById(game?.levelId);
    const isCfl = String(game?.levelId || '').includes('cfl');
    const m = MOTION_PRESETS.find((x) => x.key === st.key) || MOTION_PRESETS[0];
    const legal = !m.forwardAtSnap || isCfl;

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <select id="v86-mot-pick" style="padding:9px 11px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);">
          ${MOTION_PRESETS.map((p) => `<option value="${p.key}" ${p.key === m.key ? 'selected' : ''}>${esc(p.name)}</option>`).join('')}
        </select>

        <div style="padding:12px 14px;border-radius:12px;background:rgba(15,23,34,0.94);border:1px solid ${
          legal ? '#50e39a' : '#ff5c6c'
        };">
          <div style="font-size:0.74rem;font-weight:900;color:${legal ? '#50e39a' : '#ff5c6c'};text-transform:uppercase;">
            ${legal ? `✓ LEGAL IN ${(lvl?.name || 'ACTIVE DIVISION').toUpperCase()}` : `⚠ ILLEGAL MOTION IN ${(lvl?.name || 'AMERICAN RULES').toUpperCase()} (5-YD FOUL)`}
          </div>
          <div style="font-size:0.9rem;font-weight:900;color:#fcc934;margin-top:6px;">Cadence Beat: ${esc(m.cadence)}</div>
          <div style="font-size:0.8rem;color:#cbd5e1;margin-top:6px;">${esc(m.note)}</div>
        </div>
      </div>
    `;
    openModal('Motion & Shift Timing Choreographer', html);
    document.getElementById('v86-mot-pick')?.addEventListener('change', (e) => {
      st.key = e.target.value;
      saveJson(MOTION_TIMING_KEY, st);
      render();
    });
  };
  render();
}

// ============================================================================
// 6. DYNAMIC 2-POINT CONVERSION CHART (+2 Youth Kick vs +1/+2 Standard)
// ============================================================================

export function openDynamicTwoPointChartModal(game, openModal) {
  const lvl = getLevelById(game?.levelId);
  const id = String(game?.levelId || '');
  const isYouth2PtKick = id.startsWith('bayfl_') && id !== 'bayfl_flag';
  const mySide = game?.possession === 'home' ? 'home' : 'away';
  const myScore = mySide === 'home' ? Number(game?.homeScore || 0) : Number(game?.awayScore || 0);
  const oppScore = mySide === 'home' ? Number(game?.awayScore || 0) : Number(game?.homeScore || 0);
  const diff = myScore - oppScore; // post-TD margin relative to opponent

  let recTitle = '';
  let recDetail = '';
  if (isYouth2PtKick) {
    recTitle = 'BAYFL / Youth +2 Kicked PAT vs +2 5-Yd Try vs +1 Std Try';
    if (diff === -2 || diff === -1 || diff === 1 || diff === 5 || diff === 6) {
      recDetail = `Current Margin (${diff >= 0 ? `+${diff}` : diff}): GO FOR +2 (Either Kicked PAT = +2 pts OR 5-Yd Run/Pass Try = +2 pts under BAYFL Bylaws!).`;
    } else {
      recDetail = `Current Margin (${diff >= 0 ? `+${diff}` : diff}): Kicked PAT is worth +2 pts in BAYFL Tackle; standard 3-yd Run/Pass PAT is +1 pt.`;
    }
  } else {
    recTitle = 'Standard +2 Run/Pass Conversion vs +1 Kicked PAT Chart';
    const go2Diffs = new Set([-15, -13, -10, -9, -8, -5, -2, 1, 5, 12, 19]);
    if (go2Diffs.has(diff)) {
      recDetail = `Post-TD Margin (${diff >= 0 ? `+${diff}` : diff}): GO FOR 2 (+2 Conversion improves possession math to ${
        diff + 2 >= 0 ? `+${diff + 2}` : diff + 2
      }).`;
    } else {
      recDetail = `Post-TD Margin (${diff >= 0 ? `+${diff}` : diff}): KICK 1-PT PAT (+1 moves margin cleanly to ${
        diff + 1 >= 0 ? `+${diff + 1}` : diff + 1
      }).`;
    }
  }

  const chartRows = isYouth2PtKick
    ? [
        ['Down 2 (-2)', 'GO +2 (Kick or 5-Yd Try)', 'Ties game immediately'],
        ['Down 1 (-1)', 'GO +2 (Kick or 5-Yd Try)', 'Takes +1 lead (Std Run/Pass ties)'],
        ['Up 1 (+1)', 'GO +2 (Kick or 5-Yd Try)', 'Pushes lead to FG-proof +3'],
        ['Up 5 (+5)', 'GO +2 (Kick or 5-Yd Try)', 'Pushes lead to +7'],
        ['Up 6 (+6)', 'GO +2 (Kick or 5-Yd Try)', 'Pushes lead to +8 (full TD + 2)'],
      ]
    : [
        ['Down 2 (-2)', 'GO FOR 2', 'Ties game (0)'],
        ['Down 5 (-5)', 'GO FOR 2', 'Cuts deficit to 3 (FG range)'],
        ['Down 8 / 9 (-8 / -9)', 'GO FOR 2', 'Analytics edge: know early if 2nd score wins/ties'],
        ['Up 1 (+1)', 'GO FOR 2', 'Protects against opponent FG (+3)'],
        ['Up 4 (+4)', 'KICK 1-PT', 'Up 5 forces TD (2-pt miss stays 4)'],
        ['Up 5 (+5)', 'GO FOR 2', 'Pushes lead to +7 (TD tie ceiling)'],
      ];

  const html = `
    <div style="display:flex;flex-direction:column;gap:12px;">
      <div style="padding:12px 14px;border-radius:14px;background:linear-gradient(135deg,rgba(38,30,12,0.92),rgba(12,18,28,0.96));border:1px solid rgba(252,201,52,0.45);">
        <div style="font-size:0.72rem;font-weight:900;color:#fcc934;text-transform:uppercase;">${esc(lvl?.name || 'Active Rulebook')} • ${esc(recTitle)}</div>
        <div style="font-size:0.96rem;font-weight:900;color:#50e39a;margin-top:4px;">${esc(recDetail)}</div>
      </div>

      <table style="width:100%;border-collapse:collapse;font-size:0.8rem;color:#e2e8f0;">
        <thead>
          <tr style="border-bottom:1px solid rgba(255,255,255,0.14);color:#94a3b8;text-align:left;">
            <th style="padding:6px;">Score Margin</th>
            <th style="padding:6px;">Call</th>
            <th style="padding:6px;">Strategic Rationale</th>
          </tr>
        </thead>
        <tbody>
          ${chartRows
            .map(
              ([m, call, why]) => `
              <tr style="border-bottom:1px solid rgba(255,255,255,0.06);">
                <td style="padding:7px 6px;font-weight:800;color:#fff;">${esc(m)}</td>
                <td style="padding:7px 6px;font-weight:900;color:#fcc934;">${esc(call)}</td>
                <td style="padding:7px 6px;color:#cbd5e1;">${esc(why)}</td>
              </tr>`
            )
            .join('')}
        </tbody>
      </table>
    </div>
  `;

  openModal('Dynamic 2-Point Conversion Chart', html);
}

// ============================================================================
// 7. REAL-TIME DOWN-AND-DISTANCE SELF-SCOUT EFFICIENCY GRADE
// ============================================================================

function isSuccessfulSnap(down, toGo, gained) {
  const need = Math.max(1, Number(toGo || 10));
  const yds = Number(gained || 0);
  if (down === 1) return yds >= 0.4 * need;
  if (down === 2) return yds >= 0.6 * need;
  return yds >= need;
}

function gradeFromSuccessPct(pct, count) {
  if (count === 0) return { letter: '—', color: '#94a3b8' };
  if (pct >= 55) return { letter: 'A', color: '#50e39a' };
  if (pct >= 46) return { letter: 'B', color: '#38bdf8' };
  if (pct >= 38) return { letter: 'C', color: '#fcc934' };
  return { letter: 'D', color: '#ff5c6c' };
}

export function openSelfScoutEfficiencyGradeModal(game, openModal) {
  const st = loadJson(SELF_SCOUT_KEY, { snaps: [] });

  const render = () => {
    const total = st.snaps.length;
    const succ = st.snaps.filter((s) => s.success).length;
    const pct = total > 0 ? Math.round((succ * 100) / total) : 0;
    const gr = gradeFromSuccessPct(pct, total);
    const runs = st.snaps.filter((s) => s.type === 'Run');
    const passes = st.snaps.filter((s) => s.type === 'Pass');
    const runSucc = runs.length > 0 ? Math.round((runs.filter((s) => s.success).length * 100) / runs.length) : 0;
    const passSucc = passes.length > 0 ? Math.round((passes.filter((s) => s.success).length * 100) / passes.length) : 0;

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:12px 14px;border-radius:14px;background:rgba(15,23,34,0.94);border:1px solid rgba(80,227,154,0.35);display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
          <div>
            <div style="font-size:0.72rem;font-weight:900;color:#50e39a;text-transform:uppercase;">40% / 60% / 100% Success-Rate Formula</div>
            <div style="font-size:1.0rem;font-weight:900;color:#fff;margin-top:2px;">
              Snaps Logged: ${total} • Success Rate: ${pct}% (Run ${runSucc}% / Pass ${passSucc}%)
            </div>
          </div>
          <div style="padding:6px 14px;border-radius:12px;background:#090f17;border:1px solid ${gr.color};font-size:1.25rem;font-weight:900;color:${gr.color};">
            Grade: ${gr.letter}
          </div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(105px,1fr));gap:7px;align-items:end;">
          <label style="font-size:0.73rem;color:#94a3b8;font-weight:700;">Down
            <select id="v86-ss-down" style="width:100%;padding:7px;border-radius:8px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);">
              ${[1, 2, 3, 4].map((d) => `<option value="${d}" ${Number(game?.down || 1) === d ? 'selected' : ''}>${d} Down</option>`).join('')}
            </select>
          </label>
          <label style="font-size:0.73rem;color:#94a3b8;font-weight:700;">Yds To Go
            <input id="v86-ss-togo" type="number" min="1" max="99" value="${Number(game?.toGo || 10)}" style="width:100%;padding:7px;border-radius:8px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);" />
          </label>
          <label style="font-size:0.73rem;color:#94a3b8;font-weight:700;">Play Type
            <select id="v86-ss-type" style="width:100%;padding:7px;border-radius:8px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);">
              <option value="Run">Run</option>
              <option value="Pass">Pass</option>
            </select>
          </label>
          <label style="font-size:0.73rem;color:#94a3b8;font-weight:700;">Yds Gained
            <input id="v86-ss-gain" type="number" min="-30" max="99" value="0" style="width:100%;padding:7px;border-radius:8px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);" />
          </label>
          <button id="v86-ss-add" type="button" class="primary-btn" style="padding:8px 12px;font-size:0.8rem;">+ Log Snap</button>
        </div>

        <div style="display:flex;flex-direction:column;gap:5px;max-height:220px;overflow-y:auto;">
          ${
            st.snaps.length === 0
              ? `<div style="padding:12px;color:#94a3b8;font-size:0.8rem;">No offensive snaps logged yet (starts cleanly at 0).</div>`
              : st.snaps
                  .map(
                    (s, idx) => `
                  <div style="padding:6px 10px;border-radius:9px;background:#0b121b;border:1px solid ${
                    s.success ? 'rgba(80,227,154,0.35)' : 'rgba(255,92,108,0.35)'
                  };display:flex;justify-content:space-between;align-items:center;font-size:0.79rem;">
                    <span style="color:#fff;font-weight:800;">${s.down} &amp; ${s.toGo} • ${esc(s.type)} for ${
                      s.gained >= 0 ? `+${s.gained}` : s.gained
                    } yds</span>
                    <span style="display:flex;align-items:center;gap:8px;">
                      <strong style="color:${s.success ? '#50e39a' : '#ff5c6c'};">${s.success ? 'SUCCESS' : 'OFF-SCHED'}</strong>
                      <button type="button" data-v86-ss-del="${idx}" style="background:transparent;border:none;color:#94a3b8;cursor:pointer;">✕</button>
                    </span>
                  </div>`
                  )
                  .join('')
          }
        </div>

        <div style="display:flex;justify-content:space-between;">
          <button id="v86-ss-clear" type="button" class="secondary-btn" style="padding:7px 12px;font-size:0.78rem;">Clear Snaps</button>
          <button id="v86-ss-csv" type="button" class="primary-btn" style="padding:7px 14px;font-size:0.78rem;">Export Self-Scout .CSV</button>
        </div>
      </div>
    `;

    openModal('Down & Distance Self-Scout Efficiency', html);

    document.getElementById('v86-ss-add')?.addEventListener('click', () => {
      const down = parseInt(document.getElementById('v86-ss-down')?.value || '1', 10);
      const toGo = parseInt(document.getElementById('v86-ss-togo')?.value || '10', 10);
      const type = document.getElementById('v86-ss-type')?.value || 'Run';
      const gained = parseInt(document.getElementById('v86-ss-gain')?.value || '0', 10);
      st.snaps.unshift({
        down,
        toGo,
        type,
        gained,
        success: isSuccessfulSnap(down, toGo, gained),
      });
      saveJson(SELF_SCOUT_KEY, st);
      render();
    });

    document.querySelectorAll('[data-v86-ss-del]').forEach((b) => {
      b.addEventListener('click', () => {
        st.snaps.splice(Number(b.getAttribute('data-v86-ss-del')), 1);
        saveJson(SELF_SCOUT_KEY, st);
        render();
      });
    });

    document.getElementById('v86-ss-clear')?.addEventListener('click', () => {
      st.snaps = [];
      saveJson(SELF_SCOUT_KEY, st);
      render();
    });

    document.getElementById('v86-ss-csv')?.addEventListener('click', () => {
      const rows = ['Down,Yards_To_Go,Play_Type,Yards_Gained,Efficient_Snap'];
      st.snaps.forEach((s) => rows.push(`${s.down},${s.toGo},${s.type},${s.gained},${s.success ? 'YES' : 'NO'}`));
      downloadTextFile(rows.join('\n'), 'self-scout-efficiency.csv');
    });
  };

  render();
}
