// Sideline Family — Pro Officiating Crew & Rules Mastery Suite (Wave 9 of 10 / v8.8.0)
// All 6 tools slot cleanly into Hub 1: 1. Game Control, Clocks & Officiating (officiating)
// 1. All-In-One Penalty Enforcement Spot Calculator (Previous Spot / Spot of Foul / End of Run / Half-Dist + Apply)
// 2. 2-to-7-Man Officiating Crew Position Mechanics SVG Diagram (2-Man Flag to 7-Man NCAA/NFL)
// 3. Dual-Foul & Offsetting Penalty Resolver (Live Offsetting, Clean-Hands Change of Possession, Dead-Ball UNS)
// 4. Sideline Warning & 2-UNS Disqualification Tracker (Starts at 0 + BAYFL Art. XV Suspension Alert)
// 5. Step-by-Step Overtime Shootout / Kansas-Plan Wizard (NFHS/BAYFL 10-Yd, NCAA 2-Pt 3OT, Flag, NFL)
// 6. Postgame White-Hat Official's Game-Report Exporter (Copy Formal Report + .CSV)

import { getLevelById } from './presets.js';

const UNS_LOG_KEY = 'sideline_v88_uns_sideline_log_v1';
const OT_WIZARD_KEY = 'sideline_v88_ot_shootout_v1';
const REF_REPORT_KEY = 'sideline_v88_whitehat_report_v1';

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
// 1. ALL-IN-ONE PENALTY ENFORCEMENT SPOT CALCULATOR
// ============================================================================
export function openAllInOneEnforcementSpotModal(game, openModal, opts = {}) {
  const fieldLen = Number(game?.fieldLength || 100);
  const st = {
    against: 'offense', // 'offense' | 'defense'
    yards: 10,
    basis: 'previous', // 'previous' | 'foul_spot' | 'end_of_run'
    foulSpot: Number(game?.ballOn ?? 35),
    endOfRunSpot: Number(game?.ballOn ?? 35),
    effect: 'replay', // 'replay' | 'loss_of_down' | 'auto_first'
  };

  const computeEnforcement = () => {
    const prevSpot = Math.max(1, Math.min(fieldLen - 1, Number(game?.ballOn ?? 35)));
    const baseSpot =
      st.basis === 'foul_spot'
        ? Math.max(1, Math.min(fieldLen - 1, Number(st.foulSpot || prevSpot)))
        : st.basis === 'end_of_run'
        ? Math.max(1, Math.min(fieldLen - 1, Number(st.endOfRunSpot || prevSpot)))
        : prevSpot;

    // away marches 0 -> fieldLen; home marches fieldLen -> 0
    const offDir = game?.possession === 'home' ? -1 : 1;
    const moveDir = st.against === 'offense' ? -offDir : offDir;
    const distToOffendedGoal = moveDir > 0 ? fieldLen - baseSpot : baseSpot;
    const halfDistTriggered = st.yards > Math.floor(distToOffendedGoal / 2);
    const actualYards = halfDistTriggered ? Math.max(1, Math.floor(distToOffendedGoal / 2)) : st.yards;
    const nextSpot = Math.max(1, Math.min(fieldLen - 1, baseSpot + moveDir * actualYards));

    const curDown = Number(game?.down || 1);
    const curToGo = Number(game?.toGo ?? game?.yardsToGo ?? 10);
    const lineToGain = prevSpot + offDir * curToGo;

    let nextDown = curDown;
    let nextToGo = Math.max(1, Math.abs(lineToGain - nextSpot));

    if (st.effect === 'auto_first' || (moveDir === offDir && (offDir > 0 ? nextSpot >= lineToGain : nextSpot <= lineToGain))) {
      nextDown = 1;
      const distGoal = offDir > 0 ? fieldLen - nextSpot : nextSpot;
      nextToGo = Math.min(10, Math.max(1, distGoal));
    } else if (st.effect === 'loss_of_down') {
      nextDown = Math.min(4, curDown + 1);
    }

    return {
      baseSpot,
      nextSpot,
      actualYards,
      halfDistTriggered,
      nextDown,
      nextToGo,
    };
  };

  const render = () => {
    const res = computeEnforcement();

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:13px 14px;border-radius:14px;background:linear-gradient(135deg,rgba(45,35,14,0.92),rgba(10,16,26,0.96));border:1px solid rgba(252,201,52,0.45);">
          <div style="font-size:0.72rem;font-weight:900;color:#fcc934;text-transform:uppercase;letter-spacing:0.08em;">All-In-One Basic Spot & Half-Distance Engine</div>
          <div style="font-size:1.15rem;font-weight:900;color:#fff;margin-top:3px;">Enforced Spot: ${res.nextSpot}-Yd Line • ${res.nextDown} & ${res.nextToGo}</div>
          <div style="font-size:0.78rem;color:${res.halfDistTriggered ? '#50e39a' : '#cbd5e1'};margin-top:3px;">
            From Basic Spot ${res.baseSpot} → ${res.actualYards} yds (${res.halfDistTriggered ? 'HALF-THE-DISTANCE CEILING ACTIVE' : `${st.yards}-yd full step-off`})
          </div>
        </div>

        <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
          <button type="button" class="btn-enf-side" data-side="offense" style="padding:10px;border-radius:10px;font-weight:900;cursor:pointer;border:1px solid ${st.against === 'offense' ? '#fcc934' : 'rgba(255,255,255,0.15)'};background:${st.against === 'offense' ? 'rgba(252,201,52,0.18)' : '#0f1824'};color:${st.against === 'offense' ? '#fcc934' : '#cbd5e1'};">Foul on Offense</button>
          <button type="button" class="btn-enf-side" data-side="defense" style="padding:10px;border-radius:10px;font-weight:900;cursor:pointer;border:1px solid ${st.against === 'defense' ? '#50e39a' : 'rgba(255,255,255,0.15)'};background:${st.against === 'defense' ? 'rgba(80,227,154,0.18)' : '#0f1824'};color:${st.against === 'defense' ? '#50e39a' : '#cbd5e1'};">Foul on Defense</button>
        </div>

        <div style="display:flex;gap:8px;">
          ${[5, 10, 15]
            .map(
              (y) => `
            <button type="button" class="btn-enf-yds" data-yds="${y}" style="flex:1;padding:10px;border-radius:10px;font-weight:900;cursor:pointer;border:1px solid ${st.yards === y ? '#38bdf8' : 'rgba(255,255,255,0.15)'};background:${st.yards === y ? 'rgba(56,189,248,0.18)' : '#0f1824'};color:${st.yards === y ? '#38bdf8' : '#fff'};">${y} Yards</button>`
            )
            .join('')}
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(145px,1fr));gap:8px;">
          <select id="enf-basis" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.18);font-weight:800;">
            <option value="previous" ${st.basis === 'previous' ? 'selected' : ''}>Previous Spot (${game?.ballOn ?? 35})</option>
            <option value="foul_spot" ${st.basis === 'foul_spot' ? 'selected' : ''}>Spot of Foul (Behind Basic)</option>
            <option value="end_of_run" ${st.basis === 'end_of_run' ? 'selected' : ''}>End of Related Run</option>
          </select>
          <select id="enf-effect" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.18);font-weight:800;">
            <option value="replay" ${st.effect === 'replay' ? 'selected' : ''}>Replay Down</option>
            <option value="loss_of_down" ${st.effect === 'loss_of_down' ? 'selected' : ''}>Loss of Down (IG / Illegal Pass)</option>
            <option value="auto_first" ${st.effect === 'auto_first' ? 'selected' : ''}>Automatic 1st Down</option>
          </select>
        </div>

        ${
          st.basis !== 'previous'
            ? `<div style="display:flex;align-items:center;gap:8px;">
                <label style="font-size:0.8rem;color:#cbd5e1;font-weight:800;">${st.basis === 'foul_spot' ? 'Spot of Foul Yardline:' : 'End of Run Yardline:'}</label>
                <input id="enf-custom-spot" type="number" min="1" max="${fieldLen - 1}" value="${st.basis === 'foul_spot' ? st.foulSpot : st.endOfRunSpot}" style="width:95px;padding:8px 10px;border-radius:9px;background:#0f1824;color:#fcc934;border:1px solid rgba(252,201,52,0.4);font-weight:900;" />
              </div>`
            : ''
        }

        <button id="btn-enf-apply" type="button" style="padding:12px 16px;border-radius:999px;border:none;background:#fcc934;color:#10161e;font-weight:900;cursor:pointer;">
          ✓ Apply Enforced Spot (${res.nextSpot}-Yd • ${res.nextDown} & ${res.nextToGo}) to Live Scoreboard
        </button>
      </div>
    `;

    openModal('Penalty Enforcement Spot Calculator', html);

    document.querySelectorAll('.btn-enf-side').forEach((b) => {
      b.addEventListener('click', () => {
        st.against = b.getAttribute('data-side');
        render();
      });
    });

    document.querySelectorAll('.btn-enf-yds').forEach((b) => {
      b.addEventListener('click', () => {
        st.yards = Number(b.getAttribute('data-yds'));
        render();
      });
    });

    document.getElementById('enf-basis')?.addEventListener('change', (e) => {
      st.basis = e.target.value;
      render();
    });

    document.getElementById('enf-effect')?.addEventListener('change', (e) => {
      st.effect = e.target.value;
      render();
    });

    document.getElementById('enf-custom-spot')?.addEventListener('input', (e) => {
      const val = Math.max(1, Math.min(fieldLen - 1, Number(e.target.value || 35)));
      if (st.basis === 'foul_spot') st.foulSpot = val;
      else st.endOfRunSpot = val;
      render();
    });

    document.getElementById('btn-enf-apply')?.addEventListener('click', () => {
      const r = computeEnforcement();
      opts.onApplyEnforcement?.(r.nextSpot, r.nextDown, r.nextToGo);
      opts.onNotify?.(`Enforced spot applied: Ball on ${r.nextSpot}, ${r.nextDown} & ${r.nextToGo}`);
    });
  };

  render();
}

// ============================================================================
// 2. 2-TO-7-MAN OFFICIATING CREW POSITION MECHANICS DIAGRAM
// ============================================================================
const CREW_MECHANICS = [
  {
    id: '2man',
    label: '2-Man Youth Flag Crew (R + LJ)',
    notes: 'R (White Hat) takes QB, 7-sec pass clock & rusher 7-yd cone; LJ holds LOS, offside & downfield flag-guarding.',
    officials: [
      { tag: 'R', x: 185, y: 155, role: 'QB, 7s Sack Clock & Rusher Line' },
      { tag: 'LJ', x: 260, y: 28, role: 'Line of Scrimmage, Chains & Boundary' },
    ],
  },
  {
    id: '3man',
    label: '3-Man Youth Tackle Crew (R + HL + LJ)',
    notes: 'R works 12 yds deep on throwing-arm side; HL runs chains on press-box side; LJ mirrors opposite sideline & deep threat.',
    officials: [
      { tag: 'R', x: 195, y: 162, role: 'Throwing Arm Behind QB/RB' },
      { tag: 'HL', x: 260, y: 24, role: 'Chain Crew & Press-Box LOS' },
      { tag: 'LJ', x: 260, y: 196, role: 'Home Sideline LOS & Deep Wing' },
    ],
  },
  {
    id: '4man',
    label: '4-Man BAYFL / JV Crew (R + U + HL + LJ)',
    notes: 'Umpire (U) locks interior A/B-gap holding & snap infractions at 5–7 yds; wings split sideline goal-line pylons inside the 10.',
    officials: [
      { tag: 'R', x: 190, y: 162, role: 'QB Protection & Backfield' },
      { tag: 'U', x: 295, y: 110, role: 'Interior Line Holding & Snap' },
      { tag: 'HL', x: 260, y: 24, role: 'Chains & Top Sideline Wing' },
      { tag: 'LJ', x: 260, y: 196, role: 'Bottom Sideline Wing & Forward Progress' },
    ],
  },
  {
    id: '5man',
    label: '5-Man NFHS Varsity Crew (R + U + HL + LJ + BJ)',
    notes: 'Back Judge (BJ) sits 20–22 yds deep owning play clock, goal line inside 15, and deep middle/post DPI.',
    officials: [
      { tag: 'R', x: 190, y: 160, role: 'White Hat • QB & Tackle Box' },
      { tag: 'U', x: 295, y: 110, role: 'Interior Guards/Center' },
      { tag: 'HL', x: 260, y: 24, role: 'Chain Box & Press-Box LOS' },
      { tag: 'LJ', x: 260, y: 196, role: 'Opposite LOS & Cutback' },
      { tag: 'BJ', x: 405, y: 110, role: '22 Yds Deep • Play Clock & Deep Post' },
    ],
  },
  {
    id: '7man',
    label: '7-Man NCAA / NFL Crew (R + U + DJ + LJ + FJ + SJ + BJ)',
    notes: 'Full 7-official triangle coverage: FJ & SJ sit 20 yds deep on sidelines owning #1 widest receivers; DJ & LJ stay locked on LOS.',
    officials: [
      { tag: 'R', x: 185, y: 156, role: 'White Hat • QB & Pass Pro' },
      { tag: 'U', x: 292, y: 108, role: 'Interior Trench (or Backfield in NFL)' },
      { tag: 'DJ', x: 260, y: 22, role: 'Down Judge • Chains & LOS' },
      { tag: 'LJ', x: 260, y: 198, role: 'Line Judge • LOS & Clock' },
      { tag: 'SJ', x: 390, y: 34, role: 'Side Judge • Deep #1 Top Receiver' },
      { tag: 'FJ', x: 390, y: 186, role: 'Field Judge • Deep #1 Bottom Receiver' },
      { tag: 'BJ', x: 432, y: 110, role: 'Back Judge • 25 Yds Deep Middle & FG' },
    ],
  },
];

export function openCrewMechanicsDiagramModal(game, openModal) {
  let idx = 3; // Default 5-Man NFHS

  const render = () => {
    const cur = CREW_MECHANICS[idx];
    const svg = `
      <svg viewBox="0 0 500 220" style="width:100%;height:auto;border-radius:14px;background:#0a2419;border:1px solid rgba(252,201,52,0.35);">
        <line x1="260" y1="10" x2="260" y2="210" stroke="#fcc934" stroke-width="2.5" stroke-dasharray="5 4" />
        <text x="252" y="206" fill="#fcc934" font-size="10" font-weight="900" text-anchor="end">LOS</text>
        <circle cx="248" cy="110" r="8" fill="#92400e" stroke="#fcc934" stroke-width="1.5" />
        ${cur.officials
          .map(
            (o) => `
          <g>
            <circle cx="${o.x}" cy="${o.y}" r="16" fill="${o.tag === 'R' ? '#ffffff' : '#101d2e'}" stroke="#fcc934" stroke-width="2.5" />
            <text x="${o.x}" y="${o.y + 4}" fill="${o.tag === 'R' ? '#09111a' : '#fcc934'}" font-size="11" font-weight="900" text-anchor="middle">${esc(o.tag)}</text>
          </g>`
          )
          .join('')}
      </svg>
    `;

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <select id="crew-size-select" style="padding:10px 12px;border-radius:11px;background:#0f1824;color:#fcc934;border:1px solid rgba(252,201,52,0.4);font-weight:900;">
          ${CREW_MECHANICS.map((c, i) => `<option value="${i}" ${i === idx ? 'selected' : ''}>${esc(c.label)}</option>`).join('')}
        </select>
        ${svg}
        <div style="padding:11px 12px;border-radius:12px;background:rgba(15,24,36,0.92);border:1px solid rgba(255,255,255,0.09);">
          <div style="font-size:0.8rem;font-weight:900;color:#50e39a;margin-bottom:4px;">PRE-SNAP KEYS & COVERAGE ZONES</div>
          <div style="font-size:0.8rem;color:#e2e8f0;margin-bottom:8px;">${esc(cur.notes)}</div>
          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(190px,1fr));gap:6px;">
            ${cur.officials
              .map(
                (o) => `<div style="font-size:0.76rem;color:#cbd5e1;padding:6px 8px;border-radius:8px;background:rgba(255,255,255,0.04);"><strong style="color:#fcc934;">${esc(o.tag)}</strong> — ${esc(o.role)}</div>`
              )
              .join('')}
          </div>
        </div>
      </div>
    `;

    openModal('2-to-7-Man Officiating Crew Mechanics', html);

    document.getElementById('crew-size-select')?.addEventListener('change', (e) => {
      idx = Number(e.target.value);
      render();
    });
  };

  render();
}

// ============================================================================
// 3. DUAL-FOUL & OFFSETTING PENALTY RESOLVER
// ============================================================================
const DUAL_FOUL_CASES = [
  {
    title: '1. Both Teams Commit Live-Ball Fouls (No Change of Possession)',
    ruling: 'FOULS OFFSET — REPLAY THE DOWN',
    detail:
      'In Youth, NFHS & NCAA, live-ball fouls by both teams offset at the previous spot and the down is replayed (NFL exception: a 5-yd simple foul vs a 15-yd personal foul may enforce the 15-yd major foul in NFL rules only).',
  },
  {
    title: '2. Change of Possession ("Clean Hands" Rule)',
    ruling: 'TEAM B MAY DECLINE TEAM A FOUL TO KEEP THE BALL',
    detail:
      'If Team A fouls BEFORE an interception/fumble recovery and Team B fouls AFTER gaining possession ("clean hands" at time of turnover), Team B may decline Team A\'s foul, keep the football, and have Team B\'s post-possession foul enforced.',
  },
  {
    title: '3. Live-Ball Foul Followed by Dead-Ball UNS / Personal Foul',
    ruling: 'DO NOT OFFSET — ENFORCE BOTH IN ORDER OF OCCURRENCE',
    detail:
      'A live-ball foul NEVER offsets with a dead-ball foul in NFHS, NCAA, or NFL! First accept/enforce the live-ball penalty, then step off the 15-yard dead-ball unsportsmanlike or late-hit foul.',
  },
  {
    title: '4. Dead-Ball UNS Fouls by Both Teams After Whistle',
    ruling: 'YARDAGE CANCELS — BOTH COUNT TOWARD 2-UNS EJECTION!',
    detail:
      'Equal 15-yard dead-ball fouls by opponents cancel on yardage, leaving the down & chains unchanged — HOWEVER, both players/coaches MUST still be charged with an official UNS toward mandatory 2-UNS disqualification.',
  },
];

export function openDualFoulOffsettingResolverModal(game, openModal) {
  let active = 0;

  const render = () => {
    const cur = DUAL_FOUL_CASES[active];
    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:flex;flex-direction:column;gap:7px;">
          ${DUAL_FOUL_CASES.map(
            (c, i) => `
            <button type="button" class="btn-dual-case" data-idx="${i}" style="text-align:left;padding:10px 12px;border-radius:11px;cursor:pointer;font-weight:800;border:1px solid ${i === active ? '#fcc934' : 'rgba(255,255,255,0.12)'};background:${i === active ? 'rgba(252,201,52,0.16)' : '#0f1824'};color:${i === active ? '#fcc934' : '#e2e8f0'};">
              ${esc(c.title)}
            </button>`
          ).join('')}
        </div>

        <div style="padding:14px;border-radius:14px;background:linear-gradient(135deg,rgba(18,45,33,0.92),rgba(10,16,25,0.96));border:1px solid rgba(80,227,154,0.45);">
          <div style="font-size:0.73rem;font-weight:900;color:#fcc934;text-transform:uppercase;letter-spacing:0.08em;">Official White-Hat Mechanics Ruling</div>
          <div style="font-size:1.06rem;font-weight:900;color:#50e39a;margin-top:4px;">${esc(cur.ruling)}</div>
          <div style="font-size:0.84rem;color:#e2e8f0;margin-top:6px;line-height:1.45;">${esc(cur.detail)}</div>
        </div>
      </div>
    `;

    openModal('Dual-Foul & Offsetting Penalty Resolver', html);

    document.querySelectorAll('.btn-dual-case').forEach((b) => {
      b.addEventListener('click', () => {
        active = Number(b.getAttribute('data-idx'));
        render();
      });
    });
  };

  render();
}

// ============================================================================
// 4. SIDELINE WARNING & 2-UNS DISQUALIFICATION LOG (Starts cleanly at 0)
// ============================================================================
export function openSidelineWarningAndUnsLogModal(game, openModal, opts = {}) {
  const st = loadJson(UNS_LOG_KEY, {
    awaySidelineWarns: 0,
    homeSidelineWarns: 0,
    unsEntries: [], // { side, role, ident, count }
  });

  const sidelinePenaltyText = (warns) => {
    if (warns === 0) return '0 Warnings (Clean Sideline)';
    if (warns === 1) return '1st Sideline Warning Issued (No Yardage)';
    if (warns === 2) return '2nd Sideline Infraction = 5-Yd Foul';
    return `${warns}th Sideline Infraction = 15-Yd UNS Foul`;
  };

  const render = () => {
    const isBayfl = String(game?.levelId || '').startsWith('bayfl_');

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(210px,1fr));gap:10px;">
          <div style="padding:12px;border-radius:12px;background:#0f1824;border:1px solid rgba(255,255,255,0.12);">
            <div style="font-size:0.78rem;font-weight:900;color:#38bdf8;">${esc(game?.awayName || 'AWAY')} SIDELINE BOX</div>
            <div style="font-size:0.86rem;font-weight:800;color:#fff;margin:5px 0;">${esc(sidelinePenaltyText(st.awaySidelineWarns))}</div>
            <button id="btn-warn-away" type="button" style="padding:7px 12px;border-radius:999px;border:none;background:#fcc934;color:#10161e;font-weight:900;cursor:pointer;">+ Log Away Sideline Warn</button>
          </div>
          <div style="padding:12px;border-radius:12px;background:#0f1824;border:1px solid rgba(255,255,255,0.12);">
            <div style="font-size:0.78rem;font-weight:900;color:#50e39a;">${esc(game?.homeName || 'HOME')} SIDELINE BOX</div>
            <div style="font-size:0.86rem;font-weight:800;color:#fff;margin:5px 0;">${esc(sidelinePenaltyText(st.homeSidelineWarns))}</div>
            <button id="btn-warn-home" type="button" style="padding:7px 12px;border-radius:999px;border:none;background:#fcc934;color:#10161e;font-weight:900;cursor:pointer;">+ Log Home Sideline Warn</button>
          </div>
        </div>

        <div style="padding:12px;border-radius:12px;background:rgba(255,255,255,0.03);border:1px solid rgba(255,255,255,0.1);display:flex;flex-direction:column;gap:8px;">
          <div style="font-size:0.78rem;font-weight:900;color:#fcc934;">LOG UNSPORTSMANLIKE CONDUCT (2nd UNS = MANDATORY DISQUALIFICATION)</div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            <select id="uns-team" style="padding:9px 10px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);font-weight:800;">
              <option value="${esc(game?.awayName || 'Away')}">${esc(game?.awayName || 'Away')}</option>
              <option value="${esc(game?.homeName || 'Home')}">${esc(game?.homeName || 'Home')}</option>
            </select>
            <input id="uns-ident" type="text" placeholder="Jersey # or Coach Name (e.g. #55 or HC Smith)" style="flex:1;min-width:180px;padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
            <button id="btn-uns-add" type="button" style="padding:9px 14px;border-radius:999px;border:none;background:#ff5c6c;color:#fff;font-weight:900;cursor:pointer;">+ Charge UNS</button>
          </div>
        </div>

        <div style="display:flex;flex-direction:column;gap:6px;">
          ${
            st.unsEntries.length === 0
              ? `<div style="font-size:0.8rem;color:#64748b;">0 unsportsmanlike fouls recorded in this matchup.</div>`
              : st.unsEntries
                  .map(
                    (u) => `
                  <div style="padding:10px 12px;border-radius:11px;background:${u.count >= 2 ? 'rgba(65,16,25,0.92)' : 'rgba(42,33,14,0.88)'};border:1px solid ${u.count >= 2 ? '#ff5c6c' : '#fcc934'};">
                    <div style="font-size:0.88rem;font-weight:900;color:${u.count >= 2 ? '#ff5c6c' : '#fcc934'};">
                      ${esc(u.team)} • ${esc(u.ident)} — ${u.count >= 2 ? '🚨 2ND UNS: MANDATORY EJECTION / DISQUALIFIED' : '⚠ 1ST UNS (1 Away From Ejection)'}
                    </div>
                    ${
                      u.count >= 2 && isBayfl
                        ? `<div style="font-size:0.76rem;color:#fff;margin-top:3px;">BAYFL Bylaws Art. XV Alert: Ejected player/coach carries mandatory minimum next-week game suspension & written board report.</div>`
                        : ''
                    }
                  </div>`
                  )
                  .join('')
          }
        </div>

        <button id="btn-uns-reset" type="button" style="align-self:flex-end;padding:7px 13px;border-radius:999px;border:1px solid rgba(255,255,255,0.2);background:transparent;color:#94a3b8;font-size:0.76rem;font-weight:800;cursor:pointer;">Reset Matchup Warnings (0)</button>
      </div>
    `;

    openModal('Sideline Warning & 2-UNS Disqualification Log', html);

    document.getElementById('btn-warn-away')?.addEventListener('click', () => {
      st.awaySidelineWarns++;
      saveJson(UNS_LOG_KEY, st);
      render();
    });

    document.getElementById('btn-warn-home')?.addEventListener('click', () => {
      st.homeSidelineWarns++;
      saveJson(UNS_LOG_KEY, st);
      render();
    });

    document.getElementById('btn-uns-add')?.addEventListener('click', () => {
      const team = document.getElementById('uns-team')?.value || 'Team';
      const ident = document.getElementById('uns-ident')?.value?.trim() || '';
      if (!ident) {
        opts.onNotify?.('Enter player #jersey or coach name');
        return;
      }
      const existing = st.unsEntries.find(
        (x) => x.team === team && x.ident.toLowerCase() === ident.toLowerCase()
      );
      if (existing) {
        existing.count++;
      } else {
        st.unsEntries.unshift({ team, ident, count: 1 });
      }
      saveJson(UNS_LOG_KEY, st);
      render();
    });

    document.getElementById('btn-uns-reset')?.addEventListener('click', () => {
      st.awaySidelineWarns = 0;
      st.homeSidelineWarns = 0;
      st.unsEntries = [];
      saveJson(UNS_LOG_KEY, st);
      render();
    });
  };

  render();
}

// ============================================================================
// 5. STEP-BY-STEP OVERTIME SHOOTOUT / KANSAS-PLAN WIZARD
// ============================================================================
export function openOvertimeShootoutWizardModal(game, openModal, opts = {}) {
  const detectDefaultRule = () => {
    const lid = String(game?.levelId || '');
    if (lid.includes('nfl')) return 'nfl';
    if (lid.includes('college') || lid.includes('ncaa')) return 'ncaa';
    if (lid.includes('flag')) return 'flag';
    return 'nfhs_kansas';
  };

  const st = loadJson(OT_WIZARD_KEY, {
    format: detectDefaultRule(),
    otPeriod: 1,
    awayOtPts: 0,
    homeOtPts: 0,
  });

  const FORMAT_INFO = {
    nfhs_kansas: {
      name: 'NFHS / PIAA / BAYFL Playoff 10-Yard Kansas Plan',
      spot: 10,
      summary: 'Coin-toss winner chooses Offense/Defense or End of Field. Each team gets 4 downs from the 10-yd line (1st & Goal). 1 timeout per OT period.',
    },
    ncaa: {
      name: 'NCAA College Overtime (25-Yd 1OT/2OT → Alternating 2-Pt 3OT+)',
      spot: st.otPeriod >= 3 ? 3 : 25,
      summary: '1OT & 2OT start at 25-yd line (must go for 2-pt try starting in 2OT). Starting in 3OT, teams run alternating single 2-point plays from the 3-yd line!',
    },
    flag: {
      name: 'Youth Flag Conversion Shootout (5-Yd / 10-Yd)',
      spot: 5,
      summary: 'Alternating conversion attempts: 1-pt from 5-yd line or 2-pt from 10-yd line until tie is broken.',
    },
    nfl: {
      name: 'NFL Modified Both-Possess Overtime',
      spot: 35,
      summary: 'Timed OT period: both teams are guaranteed an opportunity to possess unless initial kickoff results in a defensive safety.',
    },
  };

  const render = () => {
    const info = FORMAT_INFO[st.format] || FORMAT_INFO.nfhs_kansas;

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <select id="ot-format-sel" style="padding:10px 12px;border-radius:11px;background:#0f1824;color:#fcc934;border:1px solid rgba(252,201,52,0.4);font-weight:900;">
          ${Object.entries(FORMAT_INFO)
            .map(([k, v]) => `<option value="${k}" ${st.format === k ? 'selected' : ''}>${esc(v.name)}</option>`)
            .join('')}
        </select>

        <div style="padding:12px 14px;border-radius:13px;background:rgba(16,28,42,0.92);border:1px solid rgba(56,189,248,0.38);">
          <div style="font-size:0.74rem;font-weight:900;color:#38bdf8;">OVERTIME PERIOD #${st.otPeriod} • STARTING BALL SPOT: ${info.spot}-YD LINE</div>
          <div style="font-size:0.8rem;color:#e2e8f0;margin-top:4px;">${esc(info.summary)}</div>
        </div>

        <div style="display:flex;gap:8px;align-items:center;justify-content:space-between;">
          <button id="btn-ot-prev-p" type="button" style="padding:8px 12px;border-radius:999px;border:1px solid rgba(255,255,255,0.2);background:#0f1824;color:#fff;font-weight:800;cursor:pointer;">‹ Prev OT</button>
          <span style="font-weight:900;color:#fcc934;">OT PERIOD ${st.otPeriod}</span>
          <button id="btn-ot-next-p" type="button" style="padding:8px 12px;border-radius:999px;border:1px solid rgba(255,255,255,0.2);background:#0f1824;color:#fff;font-weight:800;cursor:pointer;">Next OT ›</button>
        </div>

        <button id="btn-ot-spot-board" type="button" style="padding:12px 16px;border-radius:999px;border:none;background:#50e39a;color:#09141c;font-weight:900;cursor:pointer;">
          ✓ Spot Scoreboard for OT #${st.otPeriod} (1st Down @ ${info.spot}-Yd Line)
        </button>
      </div>
    `;

    openModal('Overtime Shootout & Kansas-Plan Wizard', html);

    document.getElementById('ot-format-sel')?.addEventListener('change', (e) => {
      st.format = e.target.value;
      saveJson(OT_WIZARD_KEY, st);
      render();
    });

    document.getElementById('btn-ot-prev-p')?.addEventListener('click', () => {
      st.otPeriod = Math.max(1, st.otPeriod - 1);
      saveJson(OT_WIZARD_KEY, st);
      render();
    });

    document.getElementById('btn-ot-next-p')?.addEventListener('click', () => {
      st.otPeriod++;
      saveJson(OT_WIZARD_KEY, st);
      render();
    });

    document.getElementById('btn-ot-spot-board')?.addEventListener('click', () => {
      const fLen = Number(game?.fieldLength || 100);
      const spot = game?.possession === 'home' ? info.spot : Math.max(1, fLen - info.spot);
      opts.onSpotOvertime?.(spot, st.otPeriod, Math.min(10, info.spot));
      opts.onNotify?.(`Spotted OT #${st.otPeriod} at ${info.spot}-yd line!`);
    });
  };

  render();
}

// ============================================================================
// 6. POSTGAME WHITE-HAT OFFICIAL'S GAME-REPORT EXPORTER
// ============================================================================
export function openPostgameOfficialReportModal(game, openModal, opts = {}) {
  const unsState = loadJson(UNS_LOG_KEY, { awaySidelineWarns: 0, homeSidelineWarns: 0, unsEntries: [] });
  const st = loadJson(REF_REPORT_KEY, {
    referee: '',
    umpire: '',
    wings: '',
    weatherNotes: 'Clear / No delays',
    incidentNotes: 'No ejections or protests filed.',
  });

  const buildPlainReport = () => {
    const lvl = getLevelById(game?.levelId || 'hs_varsity');
    const unsSummary =
      unsState.unsEntries.length === 0
        ? '0 Unsportsmanlike / 0 Ejections'
        : unsState.unsEntries.map((u) => `${u.team} ${u.ident} (${u.count} UNS${u.count >= 2 ? ' - EJECTED' : ''})`).join('; ');

    return [
      `OFFICIAL WHITE-HAT POSTGAME OFFICIATING REPORT`,
      `Date: ${new Date().toISOString().slice(0, 10)}`,
      `Division / Rulebook: ${lvl?.name || game?.levelId || 'Football'}`,
      `Final Score: ${game?.awayName || 'Away'} ${game?.awayScore ?? 0} — ${game?.homeScore ?? 0} ${game?.homeName || 'Home'}`,
      `Referee (White Hat): ${st.referee || 'N/A'} | Umpire: ${st.umpire || 'N/A'} | Wings/Deep: ${st.wings || 'N/A'}`,
      `Sideline Warnings: ${game?.awayName || 'Away'}=${unsState.awaySidelineWarns}, ${game?.homeName || 'Home'}=${unsState.homeSidelineWarns}`,
      `UNS & Disqualifications: ${unsSummary}`,
      `Weather / Lightning Delays: ${st.weatherNotes}`,
      `Official Incident / Rule Notes: ${st.incidentNotes}`,
    ].join('\n');
  };

  const render = () => {
    const html = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:12px 14px;border-radius:13px;background:rgba(16,25,38,0.94);border:1px solid rgba(252,201,52,0.38);">
          <div style="font-size:0.72rem;font-weight:900;color:#fcc934;text-transform:uppercase;letter-spacing:0.08em;">League Assignor & Chapter Submission</div>
          <div style="font-size:1rem;font-weight:900;color:#fff;margin-top:2px;">${esc(game?.awayName || 'Away')} ${game?.awayScore ?? 0} – ${game?.homeScore ?? 0} ${esc(game?.homeName || 'Home')}</div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:8px;">
          <input id="rep-ref" type="text" value="${esc(st.referee)}" placeholder="Referee (White Hat)" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
          <input id="rep-ump" type="text" value="${esc(st.umpire)}" placeholder="Umpire (U)" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
          <input id="rep-wings" type="text" value="${esc(st.wings)}" placeholder="HL / LJ / BJ Crew" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
        </div>

        <input id="rep-wx" type="text" value="${esc(st.weatherNotes)}" placeholder="Weather / Lightning Delay Notes" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
        <textarea id="rep-inc" rows="3" placeholder="Unusual Rulings, Injuries, or Disqualification Details" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);">${esc(st.incidentNotes)}</textarea>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button id="btn-rep-copy" type="button" style="flex:1;padding:11px 14px;border-radius:999px;border:none;background:#fcc934;color:#10161e;font-weight:900;cursor:pointer;">Copy Official Game Report</button>
          <button id="btn-rep-csv" type="button" style="flex:1;padding:11px 14px;border-radius:999px;border:1px solid rgba(56,189,248,0.45);background:rgba(56,189,248,0.14);color:#38bdf8;font-weight:900;cursor:pointer;">Download Report (.CSV)</button>
        </div>
      </div>
    `;

    openModal("Postgame White-Hat Official's Report", html);

    const syncInputs = () => {
      st.referee = document.getElementById('rep-ref')?.value?.trim() || '';
      st.umpire = document.getElementById('rep-ump')?.value?.trim() || '';
      st.wings = document.getElementById('rep-wings')?.value?.trim() || '';
      st.weatherNotes = document.getElementById('rep-wx')?.value?.trim() || '';
      st.incidentNotes = document.getElementById('rep-inc')?.value?.trim() || '';
      saveJson(REF_REPORT_KEY, st);
    };

    document.getElementById('btn-rep-copy')?.addEventListener('click', async () => {
      syncInputs();
      const txt = buildPlainReport();
      try {
        await navigator.clipboard.writeText(txt);
      } catch {
        // fallback ignored
      }
      opts.onNotify?.('Copied Official White-Hat Game Report to clipboard!');
    });

    document.getElementById('btn-rep-csv')?.addEventListener('click', () => {
      syncInputs();
      const csv =
        'Date,Away,Away_Score,Home,Home_Score,White_Hat,Umpire,Crew,Away_Warns,Home_Warns,UNS_Count,Weather_Notes,Incident_Notes\n' +
        `${new Date().toISOString().slice(0, 10)},"${(game?.awayName || 'Away').replace(/"/g, "'")}",${game?.awayScore ?? 0},"${(game?.homeName || 'Home').replace(/"/g, "'")}",${game?.homeScore ?? 0},"${st.referee.replace(/"/g, "'")}","${st.umpire.replace(/"/g, "'")}","${st.wings.replace(/"/g, "'")}",${unsState.awaySidelineWarns},${unsState.homeSidelineWarns},${unsState.unsEntries.length},"${st.weatherNotes.replace(/"/g, "'")}","${st.incidentNotes.replace(/"/g, "'")}"\n`;
      downloadTextFile(csv, `Sideline_Official_Game_Report_${new Date().toISOString().slice(0, 10)}.csv`);
    });
  };

  render();
}
