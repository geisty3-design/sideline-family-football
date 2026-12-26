// Sideline Family V8.0 Major Release (Wave 18 — Priority #1: Live Gameday Rule Automation & Emergency Readiness):
// 1. Automatic Mercy-Rule & Running-Clock Engine (Separated by Organization + Running-Clock Autopilot Toggle)
// 2. One-Tap Stadium AED, Ambulance Gate & Field-Access Emergency Card (911 Dispatcher Readout + PNG)
// 3. End-of-Half / 4th-Quarter 10-Second Clock Runoff & Untimed-Down Referee Advisor (+1-Tap -10s Runoff)
// 4. Away-Game Road-Trip & Cleat/Jersey Logistics Card (Group-Chat SMS + 1080x1350 PNG, 0 Calendar Spam)
// 5. Multi-Kid "My Athletes" Family Quick-Switcher (1-Tap Switch Division Rulebook, Team Name & Highlight Color)
// 6. Pre-Game Warmup Choreography & Kickoff Countdown (5-Block Turf Sequence + Live Countdown)
// 7. Referee & Head-Coach Pre-Game Certification Checklist (Equipment, Stripers, MPR, AED & Captains Log)
// Strictly zero artificial/pre-populated numbers or automatic Google Calendar writes.

import { FOOTBALL_LEVELS, getFootballOrganizationGroups, getLevelById } from './presets.js';

const V80_MERCY_LOCK_KEY = 'sideline_v80_running_clock_lock_v1';
const V80_AED_CARD_KEY = 'sideline_v80_aed_emergency_v1';
const V80_ROAD_TRIP_KEY = 'sideline_v80_road_trip_logistics_v1';
const V80_MULTI_KID_KEY = 'sideline_v80_multikid_profiles_v1';
const V80_WARMUP_KEY = 'sideline_v80_pregame_warmup_v1';
const V80_CERT_KEY = 'sideline_v80_pregame_cert_v1';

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
// 1. AUTOMATIC MERCY-RULE & RUNNING-CLOCK ENGINE (SEPARATED BY ORGANIZATION)
// ============================================================================

export function evaluateMercyAndRunningClock(game) {
  const lid = String(game?.levelId || 'youth_flag');
  const lvl = getLevelById(lid);
  const diff = Math.abs(Number(game?.awayScore || 0) - Number(game?.homeScore || 0));
  const period = Number(game?.period || 1);
  const totalPeriods = Number(game?.totalPeriods || 4);
  const inSecondHalf = totalPeriods === 2 ? period >= 2 : period >= 3;

  let threshold = 0;
  let orgTitle = 'National Rulebook';
  let ruleText = '';

  if (lid === 'bayfl_flag') {
    orgTitle = 'BAYFL Youth (8v8 Flag)';
    threshold = 28;
    ruleText = 'BAYFL Flag Sportsmanship / Running-Clock Advisory at 28+ pt 2nd-half differential (continuous clock except timeouts/injuries).';
  } else if (lid.startsWith('bayfl_')) {
    orgTitle = 'BAYFL Youth Tackle';
    threshold = 24;
    ruleText =
      'BAYFL Lopsided-Score & Sportsmanship Rule: At 24+ pt differential in 2nd Half, running clock & mandatory backfield/starter sportsmanship management apply.';
  } else if (lid.includes('flag') || lid === 'passing_7v7' || lid === 'backyard') {
    orgTitle = 'Flag & 7v7 Organizations';
    threshold = 28;
    ruleText = 'NFL FLAG / Youth Flag Mercy Rule: 28+ pt lead in 2nd Half triggers running clock (or final inside last 2:00 per tournament format).';
  } else if (lid === 'youth_tackle' || lid === 'middle_school') {
    orgTitle = 'Youth & MS Tackle (Pop Warner / AYF)';
    threshold = 28;
    ruleText = 'Youth / MS Tackle 28+ pt 2nd-Half Running Clock: Clock runs continuously except charged timeouts, injuries, scores, and quarter breaks.';
  } else if (lid === 'high_school' || lid === 'eight_man' || lid === 'six_man') {
    orgTitle = 'High School (NFHS)';
    threshold = lid === 'six_man' ? 45 : 35;
    ruleText =
      lid === 'six_man'
        ? '6-Man High School 45-Point Mercy Rule at halftime or any point in 2nd Half.'
        : 'NFHS State Association 35-Point Running-Clock Rule in 2nd Half (stops only on scores, charged timeouts, injuries, or penalty administration).';
  } else if (lid === 'college') {
    orgTitle = 'College (NCAA)';
    threshold = 0;
    ruleText = 'NCAA Rule 3-2-2: No automatic point-spread running clock; quarters may be shortened in Q3/Q4 only by mutual head-coach & referee agreement.';
  } else {
    orgTitle = 'Pro (NFL & Arena)';
    threshold = 0;
    ruleText = 'Professional Rulebook: No point-differential mercy or running clock at any margin.';
  }

  const triggered = threshold > 0 && inSecondHalf && diff >= threshold;
  let manualLock = false;
  try {
    manualLock = localStorage.getItem(V80_MERCY_LOCK_KEY) === '1';
  } catch {
    manualLock = false;
  }

  return {
    levelName: lvl.fullName,
    orgTitle,
    diff,
    threshold,
    inSecondHalf,
    triggered,
    manualLock,
    effectiveRunningClock: triggered || manualLock,
    ruleText,
  };
}

export function openMercyAndRunningClockModal(game, openModal, opts = {}) {
  const render = () => {
    const status = evaluateMercyAndRunningClock(game);
    const leader =
      Number(game?.awayScore || 0) === Number(game?.homeScore || 0)
        ? 'Tied Game'
        : Number(game?.awayScore || 0) > Number(game?.homeScore || 0)
          ? `${game?.awayName} +${status.diff}`
          : `${game?.homeName} +${status.diff}`;

    const orgCards = [
      ['BAYFL Youth (7 Divisions)', '#FCC934', '24+ pts (Tackle) / 28+ pts (Flag) in 2nd Half → Running clock & lopsided-score sportsmanship management.'],
      ['Flag & 7v7 Organizations', '#38BDF8', '28+ pts in 2nd Half → Continuous running clock (or mercy final at 2:00 warning in NFL FLAG).'],
      ['Youth & Middle School Tackle', '#50E39A', '28+ pts in 2nd Half → Continuous running clock + mandatory non-starter rotation.'],
      ['High School (NFHS / 8-Man / 6-Man)', '#FB923C', '35+ pts in 2nd Half (11v11/8-Man) or 45+ pts (6-Man) → Official state running clock.'],
      ['College (NCAA D1–D3)', '#60A5FA', 'No automatic point cap; mutual coach/referee period shortening permitted under NCAA Rule 3-2-2.'],
      ['Pro (NFL & Arena)', '#C084FC', 'No mercy or running clock at any score margin.'],
    ];

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:15px;border-radius:16px;text-align:center;background:${
          status.effectiveRunningClock ? 'rgba(252,201,52,0.16)' : 'rgba(15,23,34,0.95)'
        };border:2px solid ${status.effectiveRunningClock ? '#fcc934' : '#50e39a'};">
          <div style="font-size:0.74rem;font-weight:900;color:#94a3b8;">
            ACTIVE RULEBOOK: <strong style="color:#fff;">${esc(status.levelName)}</strong> &bull; SPREAD: <strong style="color:#fcc934;">${esc(leader)}</strong>
          </div>
          <div style="font-size:1.55rem;font-weight:900;color:${
            status.effectiveRunningClock ? '#fcc934' : '#50e39a'
          };margin:6px 0;">
            ${
              status.triggered
                ? `RUNNING CLOCK ACTIVE (${status.diff} >= ${status.threshold} PT THRESHOLD)`
                : status.manualLock
                  ? 'MANUAL RUNNING-CLOCK OVERRIDE ACTIVE'
                  : status.threshold > 0
                    ? `STANDARD CLOCK (${Math.max(0, status.threshold - status.diff)} PTS BELOW 2H MERCY CAP)`
                    : 'STANDARD STOP-CLOCK RULEBOOK'
            }
          </div>
          <div style="font-size:0.8rem;color:#cbd5e1;">${esc(status.ruleText)}</div>
        </div>

        <button id="btn-v80-mercy-toggle" type="button" class="${
          status.manualLock ? 'primary-btn' : 'secondary-btn'
        }" style="font-weight:900;">
          ${
            status.manualLock
              ? 'Running-Clock Override: ON (Tap to Return to Standard Clock)'
              : 'Enable Manual Running-Clock Mode (Coaches Agreement)'
          }
        </button>

        <div style="font-size:0.75rem;font-weight:900;color:#fcc934;letter-spacing:0.08em;margin-top:4px;">
          MERCY &amp; RUNNING-CLOCK RULES SEPARATED BY GOVERNING ORGANIZATION
        </div>
        <div style="display:flex;flex-direction:column;gap:8px;">
          ${orgCards
            .map(
              ([title, accent, desc]) => `
              <section class="org-section-card" style="--org-accent:${accent};padding:0.75rem 0.95rem;">
                <div style="font-weight:900;font-size:0.86rem;color:${accent};">${esc(title)}</div>
                <div style="font-size:0.79rem;color:#cbd5e1;margin-top:2px;">${esc(desc)}</div>
              </section>`
            )
            .join('')}
        </div>
      </div>
    `;

    openModal('Mercy-Rule & Running-Clock Engine', 'Live Differential Trigger & Organization Rule Reference', html);

    document.getElementById('btn-v80-mercy-toggle')?.addEventListener('click', () => {
      const next = !status.manualLock;
      localStorage.setItem(V80_MERCY_LOCK_KEY, next ? '1' : '0');
      opts.onNotify?.(
        next ? 'Running-Clock Mode enabled for this matchup.' : 'Returned to standard stop-clock rules.'
      );
      render();
    });
  };

  render();
}

// ============================================================================
// 2. ONE-TAP STADIUM AED, AMBULANCE GATE & FIELD-ACCESS EMERGENCY CARD
// ============================================================================

export function openStadiumAedEmergencyCardModal(game, openModal, opts = {}) {
  let st;
  try {
    st = JSON.parse(localStorage.getItem(V80_AED_CARD_KEY) || 'null');
  } catch {
    st = null;
  }
  if (!st) {
    st = {
      venueName: '',
      streetAddress: '',
      emsGateAccess: '',
      aedLocation: '',
      trainerContact: '',
    };
  }

  const save = () => localStorage.setItem(V80_AED_CARD_KEY, JSON.stringify(st));

  const render = () => {
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:14px;border-radius:16px;background:rgba(255,92,108,0.14);border:2px solid #ff5c6c;">
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
            <div>
              <div style="font-size:0.74rem;font-weight:900;color:#fcc934;">READ DIRECTLY TO 911 DISPATCHER</div>
              <div style="font-size:1.15rem;font-weight:900;color:#fff;margin-top:2px;">
                ${esc(st.venueName || 'Set Stadium / Turf Venue Below')}
              </div>
            </div>
            <a href="tel:911" class="primary-btn" style="background:#ff5c6c;color:#fff;text-decoration:none;font-weight:900;padding:10px 16px;">
              📞 DIAL 911
            </a>
          </div>
          <div style="margin-top:8px;font-size:0.83rem;color:#f8fafc;display:flex;flex-direction:column;gap:3px;">
            <div><strong>Address:</strong> ${esc(st.streetAddress || '—')}</div>
            <div><strong>EMS Ambulance Gate:</strong> ${esc(st.emsGateAccess || '—')}</div>
            <div><strong style="color:#50e39a;">Nearest AED Defibrillator:</strong> ${esc(st.aedLocation || '—')}</div>
            <div><strong>Trainer / Medical Lead:</strong> ${esc(st.trainerContact || '—')}</div>
          </div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(220px,1fr));gap:8px;">
          <input id="v80-aed-venue" type="text" value="${esc(st.venueName)}" placeholder="Stadium / Complex &amp; Field #" class="text-input" />
          <input id="v80-aed-addr" type="text" value="${esc(st.streetAddress)}" placeholder="Exact Street Address / Cross-Street" class="text-input" />
          <input id="v80-aed-gate" type="text" value="${esc(st.emsGateAccess)}" placeholder="EMS Ambulance Gate / Padlock Note" class="text-input" />
          <input id="v80-aed-loc" type="text" value="${esc(st.aedLocation)}" placeholder="Nearest AED Location (e.g. Concession Wall)" class="text-input" />
          <input id="v80-aed-trn" type="text" value="${esc(st.trainerContact)}" placeholder="Athletic Trainer / Medical Contact" class="text-input" />
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button id="btn-v80-aed-save" type="button" class="primary-btn" style="flex:1;">Save Venue Emergency Card</button>
          <button id="btn-v80-aed-copy" type="button" class="secondary-btn" style="flex:1;">Copy for Coaching Staff</button>
          <button id="btn-v80-aed-png" type="button" class="secondary-btn" style="flex:1;border-color:#ff5c6c;color:#ff5c6c;">Export Laminated AED PNG</button>
        </div>
      </div>
    `;

    openModal('Stadium AED, Ambulance Gate & 911 Card', '2-Second Sideline Emergency Readout & Venue Medical Plan', html);

    const readInputs = () => {
      st.venueName = document.getElementById('v80-aed-venue')?.value?.trim() || '';
      st.streetAddress = document.getElementById('v80-aed-addr')?.value?.trim() || '';
      st.emsGateAccess = document.getElementById('v80-aed-gate')?.value?.trim() || '';
      st.aedLocation = document.getElementById('v80-aed-loc')?.value?.trim() || '';
      st.trainerContact = document.getElementById('v80-aed-trn')?.value?.trim() || '';
      save();
    };

    document.getElementById('btn-v80-aed-save')?.addEventListener('click', () => {
      readInputs();
      opts.onNotify?.('Saved Stadium AED & Ambulance Gate Card!');
      render();
    });

    document.getElementById('btn-v80-aed-copy')?.addEventListener('click', async () => {
      readInputs();
      const txt =
        `🚨 SIDELINE EAP / AED CARD — ${st.venueName || (game?.homeName || 'Home Field')}\n` +
        `• Address: ${st.streetAddress || '—'}\n` +
        `• EMS Gate Access: ${st.emsGateAccess || '—'}\n` +
        `• Nearest AED: ${st.aedLocation || '—'}\n` +
        `• Medical Lead: ${st.trainerContact || '—'}`;
      try {
        await navigator.clipboard.writeText(txt);
        opts.onNotify?.('Copied Emergency Action Plan to clipboard!');
      } catch {
        opts.onNotify?.(txt);
      }
      render();
    });

    document.getElementById('btn-v80-aed-png')?.addEventListener('click', () => {
      readInputs();
      const c = document.createElement('canvas');
      c.width = 1080;
      c.height = 1350;
      const ctx = c.getContext('2d');
      ctx.fillStyle = '#070B10';
      ctx.fillRect(0, 0, 1080, 1350);
      ctx.fillStyle = '#FF5C6C';
      ctx.fillRect(0, 0, 1080, 150);
      ctx.fillStyle = '#FFFFFF';
      ctx.font = 'bold 44px sans-serif';
      ctx.fillText('SIDELINE EMERGENCY & AED ACTION CARD', 56, 94);

      const rows = [
        ['VENUE / FIELD', st.venueName || '—', '#FCC934'],
        ['911 STREET ADDRESS', st.streetAddress || '—', '#FFFFFF'],
        ['EMS AMBULANCE GATE', st.emsGateAccess || '—', '#38BDF8'],
        ['NEAREST AED DEFIBRILLATOR', st.aedLocation || '—', '#50E39A'],
        ['ATHLETIC TRAINER / MEDICAL', st.trainerContact || '—', '#FCC934'],
      ];
      rows.forEach(([lbl, val, col], idx) => {
        const top = 210 + idx * 205;
        ctx.fillStyle = '#111C2B';
        ctx.fillRect(56, top, 968, 172);
        ctx.fillStyle = col;
        ctx.fillRect(56, top, 12, 172);
        ctx.font = 'bold 24px sans-serif';
        ctx.fillText(lbl, 92, top + 52);
        ctx.fillStyle = '#FFFFFF';
        ctx.font = 'bold 30px sans-serif';
        ctx.fillText(String(val).slice(0, 48), 92, top + 116);
      });
      downloadCanvasPng(c, 'Sideline_AED_Emergency_Card.png', () =>
        opts.onNotify?.('Exported Laminated Stadium AED & 911 Card .PNG!')
      );
    });
  };

  render();
}

// ============================================================================
// 3. END-OF-HALF / 4Q 10-SECOND CLOCK RUNOFF & UNTIMED-DOWN REFEREE ADVISOR
// ============================================================================

export function openEndOfHalfRunoffAdvisorModal(game, openModal, callbacks = {}) {
  const lid = String(game?.levelId || 'youth_flag');
  const lvl = getLevelById(lid);
  let foulTeam = 'offense';
  let clockWasRunning = true;
  let foulCategory = 'false_start_illegal_form';

  const evaluate = () => {
    const secLeft = Number(game?.clockSeconds || 0);
    const isNfl = lid === 'pro_nfl' || lid === 'arena_indoor';
    const isNcaa = lid === 'college';
    const isFlag = lid.includes('flag');
    const isHsOrYouth = !isNfl && !isNcaa && !isFlag;

    let has10sRule = false;
    let windowLabel = '';
    if (isNfl) {
      has10sRule = secLeft <= 120 && (game?.period === 2 || game?.period >= 4);
      windowLabel = 'NFL Inside 2:00 of 2nd or 4th Quarter';
    } else if (isNcaa) {
      has10sRule = secLeft < 60 && (game?.period === 2 || game?.period >= 4);
      windowLabel = 'NCAA Under 1:00 of 2nd or 4th Quarter';
    } else if (isFlag) {
      has10sRule = secLeft < 60;
      windowLabel = 'Flag Under 1:00 End-of-Half Clock Rule';
    } else {
      has10sRule = false;
      windowLabel = 'NFHS / BAYFL Youth (No 10-Second Runoff Rule)';
    }

    const triggersRunoff =
      has10sRule &&
      clockWasRunning &&
      (foulTeam === 'offense' || (isNcaa && foulCategory === 'helmet_injury_stop'));

    let untimedVerdict = '';
    if (secLeft === 0) {
      untimedVerdict =
        foulTeam === 'defense'
          ? 'ACCEPTED DEFENSIVE LIVE-BALL FOUL AT 0:00 → MANDATORY 1 UNTIMED DOWN! Half cannot end on an accepted defensive foul.'
          : 'OFFENSIVE FOUL AT 0:00 → Penalty accepted (or loss of down) ENDS THE HALF / GAME (no untimed down for offense).';
    } else {
      untimedVerdict =
        foulTeam === 'defense'
          ? 'If time expires during the play on a defensive live-ball foul, offense is awarded 1 Untimed Down.'
          : 'If time expires during the play on an accepted offensive live-ball foul, the period ends with no untimed down.';
    }

    let runoffVerdict = '';
    if (isHsOrYouth) {
      runoffVerdict = `${lvl.shortName} follows NFHS / Youth timing: NO 10-second runoff exists.Referee starts clock on the ready-for-play or snap per foul status.`;
    } else if (!has10sRule) {
      runoffVerdict = `Outside the ${windowLabel} window (${secLeft}s remaining) — no 10-second runoff applies.`;
    } else if (!clockWasRunning) {
      runoffVerdict = 'Game clock was ALREADY STOPPED prior to the foul/stoppage — NO 10-second runoff applies.';
    } else if (triggersRunoff) {
      runoffVerdict =
        secLeft <= 10
          ? `10-SECOND RUNOFF TRIGGERED (${secLeft}s left <= 10s) → Half/Game ENDS unless fouled team uses a charged Timeout to avoid the runoff!`
          : `10-SECOND RUNOFF TRIGGERED → Subtract 10s (new clock: ${secLeft - 10}s) & start on referee whistle, OR spend 1 Timeout to avoid runoff.`;
    } else {
      runoffVerdict = 'Defensive foul does not trigger a 10-second runoff against the offense (offense may decline runoff if applicable).';
    }

    return { windowLabel, triggersRunoff, runoffVerdict, untimedVerdict };
  };

  const render = () => {
    const res = evaluate();
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:13px;border-radius:14px;background:rgba(15,23,34,0.95);border:2px solid ${
          res.triggersRunoff ? '#ff5c6c' : '#fcc934'
        };">
          <div style="font-size:0.74rem;font-weight:900;color:#fcc934;">${esc(lvl.fullName)} &bull; ${esc(res.windowLabel)}</div>
          <div style="font-size:0.95rem;font-weight:800;color:#fff;margin-top:6px;">${esc(res.runoffVerdict)}</div>
          <div style="font-size:0.82rem;color:#50e39a;font-weight:700;margin-top:6px;">0:00 Rule: ${esc(res.untimedVerdict)}</div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(180px,1fr));gap:8px;">
          <button type="button" id="btn-v80-ro-side" class="secondary-btn">
            Foul Team: <strong>${foulTeam === 'offense' ? 'OFFENSE' : 'DEFENSE'}</strong>
          </button>
          <button type="button" id="btn-v80-ro-clk" class="secondary-btn">
            Prior Clock: <strong>${clockWasRunning ? 'RUNNING' : 'STOPPED'}</strong>
          </button>
          <button type="button" id="btn-v80-ro-apply" class="primary-btn" style="background:#ff5c6c;color:#fff;font-weight:900;">
            Apply -10s Clock Runoff Now
          </button>
        </div>
      </div>
    `;

    openModal('10-Second Runoff & Untimed-Down Advisor', 'End-of-Half Clock Administration by Active Rulebook', html);

    document.getElementById('btn-v80-ro-side')?.addEventListener('click', () => {
      foulTeam = foulTeam === 'offense' ? 'defense' : 'offense';
      render();
    });
    document.getElementById('btn-v80-ro-clk')?.addEventListener('click', () => {
      clockWasRunning = !clockWasRunning;
      render();
    });
    document.getElementById('btn-v80-ro-apply')?.addEventListener('click', () => {
      callbacks.onApplyTenSecRunoff?.();
      render();
    });
  };

  render();
}

// ============================================================================
// 4. AWAY-GAME ROAD-TRIP & CLEAT/JERSEY LOGISTICS CARD (ZERO CALENDAR SPAM)
// ============================================================================

export function openRoadTripLogisticsModal(game, openModal, opts = {}) {
  let st;
  try {
    st = JSON.parse(localStorage.getItem(V80_ROAD_TRIP_KEY) || 'null');
  } catch {
    st = null;
  }
  if (!st) {
    st = {
      surfaceCleats: 'Artificial Turf — Molded Rubber Cleats Only (No Metal)',
      jerseyColor: 'White Away Jerseys & Game Pants',
      arrivalTime: '',
      kickoffTime: '',
      fieldAddress: '',
      parkingAndBleachers: '',
    };
  }
  const save = () => localStorage.setItem(V80_ROAD_TRIP_KEY, JSON.stringify(st));

  const render = () => {
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="font-size:0.79rem;color:#cbd5e1;">
          Everything parents ask on Saturday morning in one card &bull; <strong>Zero automatic Google Calendar writes</strong>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(220px,1fr));gap:8px;">
          <select id="v80-rt-cleats" class="select-input">
            ${[
              'Artificial Turf — Molded Rubber Cleats Only (No Metal)',
              'Natural Grass — Molded / All-Purpose Cleats',
              'Wet Grass / Mud — Long Molded Studs + Extra Socks',
              'Indoor Fieldhouse — Turf Flats / Court Shoes',
            ]
              .map((c) => `<option value="${esc(c)}" ${st.surfaceCleats === c ? 'selected' : ''}>${esc(c)}</option>`)
              .join('')}
          </select>

          <select id="v80-rt-jersey" class="select-input">
            ${[
              'White Away Jerseys & Game Pants',
              'Dark Home Jerseys & Game Pants',
              'Alternate / Pink-Out / Military Appreciation Jerseys',
              'Reversible Flag Jersey — Light Side Out',
              'Reversible Flag Jersey — Dark Side Out',
            ]
              .map((j) => `<option value="${esc(j)}" ${st.jerseyColor === j ? 'selected' : ''}>${esc(j)}</option>`)
              .join('')}
          </select>

          <input id="v80-rt-arr" type="text" value="${esc(st.arrivalTime)}" placeholder="Warmup Arrival Time (e.g. 9:15 AM at Gate B)" class="text-input" />
          <input id="v80-rt-ko" type="text" value="${esc(st.kickoffTime)}" placeholder="Scheduled Kickoff Time (e.g. 10:00 AM)" class="text-input" />
          <input id="v80-rt-addr" type="text" value="${esc(st.fieldAddress)}" placeholder="Stadium / Complex Street Address" class="text-input" />
          <input id="v80-rt-park" type="text" value="${esc(st.parkingAndBleachers)}" placeholder="Parking Lot, Gate Fee &amp; Visitor Bleacher Side" class="text-input" />
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button id="btn-v80-rt-copy" type="button" class="secondary-btn" style="flex:1;">Copy Parent Group-Chat SMS</button>
          <button id="btn-v80-rt-png" type="button" class="primary-btn" style="flex:1;">Export Road-Trip Card PNG</button>
        </div>
      </div>
    `;

    openModal('Away-Game Road-Trip & Cleat/Jersey Card', 'Turf/Cleat Check, Uniform Color, Arrival Time & Parking Poster', html);

    const syncInputs = () => {
      st.surfaceCleats = document.getElementById('v80-rt-cleats')?.value || st.surfaceCleats;
      st.jerseyColor = document.getElementById('v80-rt-jersey')?.value || st.jerseyColor;
      st.arrivalTime = document.getElementById('v80-rt-arr')?.value?.trim() || '';
      st.kickoffTime = document.getElementById('v80-rt-ko')?.value?.trim() || '';
      st.fieldAddress = document.getElementById('v80-rt-addr')?.value?.trim() || '';
      st.parkingAndBleachers = document.getElementById('v80-rt-park')?.value?.trim() || '';
      save();
    };

    document.getElementById('btn-v80-rt-copy')?.addEventListener('click', async () => {
      syncInputs();
      const txt =
        `🏈 GAMEDAY LOGISTICS — ${game?.awayName || 'Away'} @ ${game?.homeName || 'Home'}\n` +
        `• Uniform: ${st.jerseyColor}\n` +
        `• Surface & Cleats: ${st.surfaceCleats}\n` +
        `• Warmup Arrival: ${st.arrivalTime || 'TBD'} (Kickoff: ${st.kickoffTime || 'TBD'})\n` +
        `• Field Address: ${st.fieldAddress || 'TBD'}\n` +
        `• Parking & Bleachers: ${st.parkingAndBleachers || 'TBD'}`;
      try {
        await navigator.clipboard.writeText(txt);
        opts.onNotify?.('Copied Road-Trip Logistics SMS to clipboard!');
      } catch {
        opts.onNotify?.(txt);
      }
    });

    document.getElementById('btn-v80-rt-png')?.addEventListener('click', () => {
      syncInputs();
      const c = document.createElement('canvas');
      c.width = 1080;
      c.height = 1350;
      const ctx = c.getContext('2d');
      ctx.fillStyle = '#070B10';
      ctx.fillRect(0, 0, 1080, 1350);
      ctx.fillStyle = '#FCC934';
      ctx.font = 'bold 40px sans-serif';
      ctx.fillText('GAMEDAY ROAD-TRIP & UNIFORM LOGISTICS', 56, 88);
      ctx.fillStyle = '#38BDF8';
      ctx.font = 'bold 28px sans-serif';
      ctx.fillText(`${game?.awayName || 'Away'} @ ${game?.homeName || 'Home'}`, 56, 136);

      const items = [
        ['JERSEY & UNIFORM', st.jerseyColor, '#FCC934'],
        ['TURF & CLEAT REQUIREMENT', st.surfaceCleats, '#50E39A'],
        ['WARMUP ARRIVAL & KICKOFF', `Arrive: ${st.arrivalTime || 'TBD'}  |  Kickoff: ${st.kickoffTime || 'TBD'}`, '#38BDF8'],
        ['FIELD STREET ADDRESS', st.fieldAddress || '—', '#C084FC'],
        ['PARKING & VISITOR BLEACHERS', st.parkingAndBleachers || '—', '#FB923C'],
      ];
      items.forEach(([lbl, val, col], idx) => {
        const top = 195 + idx * 208;
        ctx.fillStyle = '#111C2B';
        ctx.fillRect(56, top, 968, 178);
        ctx.fillStyle = col;
        ctx.fillRect(56, top, 12, 178);
        ctx.font = 'bold 24px sans-serif';
        ctx.fillText(lbl, 90, top + 52);
        ctx.fillStyle = '#FFFFFF';
        ctx.font = 'bold 26px sans-serif';
        ctx.fillText(String(val).slice(0, 56), 90, top + 118);
      });
      downloadCanvasPng(c, 'Sideline_RoadTrip_Logistics.png', () =>
        opts.onNotify?.('Exported Road-Trip & Cleat Check Poster .PNG!')
      );
    });
  };

  render();
}

// ============================================================================
// 5. MULTI-KID "MY ATHLETES" FAMILY QUICK-SWITCHER (SEPARATED BY ORGANIZATION)
// ============================================================================

export function openMultiKidFamilySwitcherModal(game, openModal, callbacks = {}) {
  let kids;
  try {
    kids = JSON.parse(localStorage.getItem(V80_MULTI_KID_KEY) || '[]');
    if (!Array.isArray(kids)) kids = [];
  } catch {
    kids = [];
  }
  const save = () => localStorage.setItem(V80_MULTI_KID_KEY, JSON.stringify(kids));
  const orgGroups = getFootballOrganizationGroups();

  const render = () => {
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="font-size:0.81rem;color:#cbd5e1;">
          Have multiple kids across different leagues (e.g. BAYFL Flag, BAYFL Midgets, High School JV)? Save each athlete’s preset below to switch rulebooks, team names, and highlight colors in 1 tap.
        </div>

        ${
          kids.length === 0
            ? `<div class="org-section-card" style="--org-accent:#fcc934;">
                <div style="font-weight:800;color:#fcc934;">0 ATHLETE PRESETS SAVED YET</div>
                <div style="font-size:0.82rem;color:#cbd5e1;">Add your kids’ teams below for 1-tap Saturday switching across divisions.</div>
              </div>`
            : `<div style="display:flex;flex-direction:column;gap:8px;">
                ${kids
                  .map((k, idx) => {
                    const lvl = getLevelById(k.levelId);
                    return `
                      <div style="padding:11px 12px;border-radius:14px;background:rgba(15,23,34,0.94);border:2px solid ${esc(
                        k.teamColor || '#fcc934'
                      )};display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
                        <div>
                          <div style="font-weight:900;font-size:0.95rem;color:#fff;">
                            ${esc(k.athleteName)} ${k.jersey ? `#${esc(k.jersey)}` : ''} &bull; <span style="color:${esc(
                              k.teamColor || '#fcc934'
                            )};">${esc(k.teamName)}</span>
                          </div>
                          <div style="font-size:0.76rem;color:#94a3b8;">${esc(lvl.fullName)}</div>
                        </div>
                        <div style="display:flex;gap:6px;">
                          <button type="button" data-mk-switch="${idx}" class="primary-btn" style="padding:7px 12px;">Switch Active Game</button>
                          <button type="button" data-mk-del="${idx}" class="photo-glass-btn" style="color:#ff5c6c;">✕</button>
                        </div>
                      </div>`;
                  })
                  .join('')}
              </div>`
        }

        <div style="padding:12px;border-radius:13px;background:rgba(255,255,255,0.04);display:flex;flex-direction:column;gap:8px;">
          <div style="font-size:0.74rem;font-weight:900;color:#fcc934;">ADD FAMILY ATHLETE TEAM PRESET</div>
          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(160px,1fr));gap:8px;">
            <input id="v80-mk-athlete" type="text" placeholder="Athlete Name (e.g. Leo)" class="text-input" />
            <input id="v80-mk-jersey" type="text" placeholder="Jersey #" class="text-input" />
            <input id="v80-mk-team" type="text" value="${esc(game?.homeName || '')}" placeholder="Team Name (e.g. Eagles)" class="text-input" />
            <select id="v80-mk-level" class="select-input">
              ${orgGroups
                .map(
                  (grp) =>
                    `<optgroup label="${esc(grp.title)}">${grp.levels
                      .map(
                        (l) =>
                          `<option value="${esc(l.id)}" ${game?.levelId === l.id ? 'selected' : ''}>${esc(l.fullName)}</option>`
                      )
                      .join('')}</optgroup>`
                )
                .join('')}
            </select>
            <input id="v80-mk-color" type="color" value="${esc(game?.homeColor || '#1b5e3a')}" style="height:40px;width:100%;border-radius:8px;border:none;" />
          </div>
          <button id="btn-v80-mk-add" type="button" class="secondary-btn" style="border-color:#50e39a;color:#50e39a;font-weight:800;">
            + Save Athlete Quick-Switch Profile
          </button>
        </div>
      </div>
    `;

    openModal('Multi-Kid "My Athletes" Family Quick-Switcher', '1-Tap Switch Between Kids Across BAYFL, Flag, Youth & High School', html);

    document.getElementById('btn-v80-mk-add')?.addEventListener('click', () => {
      const athleteName = document.getElementById('v80-mk-athlete')?.value?.trim() || '';
      const teamName = document.getElementById('v80-mk-team')?.value?.trim() || '';
      if (!athleteName || !teamName) return;
      kids.push({
        athleteName,
        jersey: document.getElementById('v80-mk-jersey')?.value?.trim() || '',
        teamName,
        levelId: document.getElementById('v80-mk-level')?.value || 'youth_flag',
        teamColor: document.getElementById('v80-mk-color')?.value || '#1b5e3a',
      });
      save();
      render();
    });

    document.querySelectorAll('[data-mk-switch]').forEach((b) => {
      b.addEventListener('click', () => {
        const k = kids[Number(b.getAttribute('data-mk-switch'))];
        if (k) callbacks.onSwitchToAthletePreset?.(k);
      });
    });

    document.querySelectorAll('[data-mk-del]').forEach((b) => {
      b.addEventListener('click', () => {
        kids.splice(Number(b.getAttribute('data-mk-del')), 1);
        save();
        render();
      });
    });
  };

  render();
}

// ============================================================================
// 6. PRE-GAME WARMUP CHOREOGRAPHY & KICKOFF COUNTDOWN
// ============================================================================

const DEFAULT_WARMUP_BLOCKS = [
  { id: 'stretch', label: '1. Dynamic Turf Stretch & Agilities', mins: 8, done: false },
  { id: 'indy', label: '2. Individual Position Footwork & Tackling/Flag', mins: 10, done: false },
  { id: 'group', label: '3. Inside Run / 7-on-7 Skelly Timing', mins: 10, done: false },
  { id: 'special', label: '4. Special Teams (PAT / Punt / Kickoff Lanes)', mins: 7, done: false },
  { id: 'captains', label: '5. Sideline Huddle & Captains to Midfield', mins: 5, done: false },
];

let warmupTimerId = null;

export function openPreGameWarmupCountdownModal(openModal, opts = {}) {
  if (warmupTimerId) {
    clearInterval(warmupTimerId);
    warmupTimerId = null;
  }

  let st;
  try {
    st = JSON.parse(localStorage.getItem(V80_WARMUP_KEY) || 'null');
  } catch {
    st = null;
  }
  if (!st || !Array.isArray(st.blocks)) {
    st = { blocks: JSON.parse(JSON.stringify(DEFAULT_WARMUP_BLOCKS)), kickoffEndMs: 0 };
  }
  const save = () => localStorage.setItem(V80_WARMUP_KEY, JSON.stringify(st));

  const fmt = (ms) => {
    const s = Math.max(0, Math.ceil(ms / 1000));
    return `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`;
  };

  const render = () => {
    const totalMins = st.blocks.reduce((acc, b) => acc + Number(b.mins || 0), 0);
    const remMs = st.kickoffEndMs > Date.now() ? st.kickoffEndMs - Date.now() : 0;

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:14px;border-radius:15px;background:rgba(15,23,34,0.95);border:2px solid #50e39a;text-align:center;">
          <div style="font-size:0.74rem;font-weight:900;color:#fcc934;">COUNTDOWN TO OPENING KICKOFF (${totalMins}-MIN SCRIPT)</div>
          <div id="v80-wu-clock" style="font-family:var(--font-display);font-size:2.8rem;font-weight:900;color:#50e39a;margin:4px 0;">
            ${remMs > 0 ? fmt(remMs) : `${totalMins}:00 READY`}
          </div>
          <div style="display:flex;gap:8px;justify-content:center;margin-top:6px;">
            <button id="btn-v80-wu-start" type="button" class="primary-btn">Start ${totalMins}-Min Warmup Clock</button>
            <button id="btn-v80-wu-reset" type="button" class="secondary-btn">Reset Checklist</button>
          </div>
        </div>

        <div style="display:flex;flex-direction:column;gap:7px;">
          ${st.blocks
            .map(
              (b, idx) => `
              <div style="padding:10px 12px;border-radius:12px;background:rgba(15,23,34,0.9);border:1px solid ${
                b.done ? '#50e39a' : 'rgba(255,255,255,0.12)'
              };display:flex;justify-content:space-between;align-items:center;gap:8px;">
                <label style="display:flex;align-items:center;gap:8px;font-weight:800;color:${b.done ? '#50e39a' : '#fff'};cursor:pointer;">
                  <input type="checkbox" data-wu-chk="${idx}" ${b.done ? 'checked' : ''} />
                  ${esc(b.label)}
                </label>
                <span style="font-size:0.78rem;font-weight:900;color:#fcc934;">${Number(b.mins)} min</span>
              </div>`
            )
            .join('')}
        </div>
      </div>
    `;

    openModal('Pre-Game Warmup Choreography & Countdown', 'Hit Opening Kickoff Right on the Minute', html);

    document.getElementById('btn-v80-wu-start')?.addEventListener('click', () => {
      st.kickoffEndMs = Date.now() + totalMins * 60 * 1000;
      save();
      opts.onPlayHorn?.();
      render();
    });

    document.getElementById('btn-v80-wu-reset')?.addEventListener('click', () => {
      st = { blocks: JSON.parse(JSON.stringify(DEFAULT_WARMUP_BLOCKS)), kickoffEndMs: 0 };
      save();
      render();
    });

    document.querySelectorAll('[data-wu-chk]').forEach((chk) => {
      chk.addEventListener('change', () => {
        const idx = Number(chk.getAttribute('data-wu-chk'));
        if (st.blocks[idx]) st.blocks[idx].done = chk.checked;
        save();
        render();
      });
    });

    if (warmupTimerId) clearInterval(warmupTimerId);
    if (st.kickoffEndMs > Date.now()) {
      warmupTimerId = setInterval(() => {
        const el = document.getElementById('v80-wu-clock');
        if (!el) {
          clearInterval(warmupTimerId);
          warmupTimerId = null;
          return;
        }
        const left = st.kickoffEndMs - Date.now();
        if (left <= 0) {
          clearInterval(warmupTimerId);
          warmupTimerId = null;
          opts.onPlayHorn?.();
          render();
        } else {
          el.textContent = fmt(left);
        }
      }, 1000);
    }
  };

  render();
}

// ============================================================================
// 7. REFEREE & HEAD-COACH PRE-GAME CERTIFICATION CHECKLIST
// ============================================================================

const CERT_ITEMS = [
  { id: 'equip_nocsae', label: 'All Athletes Legally Equipped (NOCSAE Helmets, Mouthguards, Hip/Knee Pads or Flag Belts)' },
  { id: 'weigh_striper', label: 'Ball-Carrier Weights, Stripers & Jersey Numbers Verified (Youth / BAYFL)' },
  { id: 'mpr_rules', label: 'Minimum Play Rule (MPR), Blitz Restrictions & Mercy Clock Reviewed' },
  { id: 'aed_medical', label: 'Stadium AED Defibrillator, EMS Gate & Medical Trainer Confirmed' },
  { id: 'sportsmanship', label: 'Coaches Box, Sideline Restraining Line & Sportsmanship Code Affirmed' },
];

export function openPreGameCertificationModal(game, openModal, opts = {}) {
  let st;
  try {
    st = JSON.parse(localStorage.getItem(V80_CERT_KEY) || 'null');
  } catch {
    st = null;
  }
  if (!st) {
    st = { checks: {}, awayCaptains: '', homeCaptains: '', refName: '', certifiedAt: '' };
  }
  const save = () => localStorage.setItem(V80_CERT_KEY, JSON.stringify(st));

  const render = () => {
    const doneCount = CERT_ITEMS.filter((it) => st.checks?.[it.id]).length;
    const allCertified = doneCount === CERT_ITEMS.length;

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:12px;border-radius:14px;background:${
          allCertified ? 'rgba(80,227,154,0.16)' : 'rgba(15,23,34,0.94)'
        };border:2px solid ${allCertified ? '#50e39a' : '#fcc934'};display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div>
            <div style="font-size:0.74rem;font-weight:900;color:#fcc934;">PRE-GAME HEAD COACH &amp; REFEREE CONFERENCE</div>
            <div style="font-size:1.05rem;font-weight:900;color:#fff;">
              ${doneCount} / ${CERT_ITEMS.length} Safety &amp; Eligibility Checks Verified
              ${st.certifiedAt ? ` &bull; Signed ${esc(st.certifiedAt)}` : ''}
            </div>
          </div>
          <button id="btn-v80-cert-all" type="button" class="primary-btn" style="background:#50e39a;color:#08131c;font-weight:900;">
            Certify Pre-Game Now
          </button>
        </div>

        <div style="display:flex;flex-direction:column;gap:7px;">
          ${CERT_ITEMS.map(
            (it) => `
            <label style="padding:10px 12px;border-radius:11px;background:rgba(15,23,34,0.88);border:1px solid rgba(255,255,255,0.1);display:flex;align-items:center;gap:9px;cursor:pointer;color:#fff;font-size:0.83rem;font-weight:700;">
              <input type="checkbox" data-cert-id="${it.id}" ${st.checks?.[it.id] ? 'checked' : ''} />
              ${esc(it.label)}
            </label>`
          ).join('')}
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(180px,1fr));gap:8px;">
          <input id="v80-cert-ac" type="text" value="${esc(st.awayCaptains)}" placeholder="${esc(game?.awayName || 'Away')} Captain #s" class="text-input" />
          <input id="v80-cert-hc" type="text" value="${esc(st.homeCaptains)}" placeholder="${esc(game?.homeName || 'Home')} Captain #s" class="text-input" />
          <input id="v80-cert-ref" type="text" value="${esc(st.refName)}" placeholder="White-Hat Referee / Crew Lead" class="text-input" />
        </div>

        <button id="btn-v80-cert-copy" type="button" class="secondary-btn">Copy Certified Pre-Game Log</button>
      </div>
    `;

    openModal('Pre-Game Coach & Referee Certification', '30-Second Equipment, Striper, MPR, AED & Captains Sign-Off', html);

    const syncMeta = () => {
      st.awayCaptains = document.getElementById('v80-cert-ac')?.value?.trim() || '';
      st.homeCaptains = document.getElementById('v80-cert-hc')?.value?.trim() || '';
      st.refName = document.getElementById('v80-cert-ref')?.value?.trim() || '';
      save();
    };

    document.querySelectorAll('[data-cert-id]').forEach((chk) => {
      chk.addEventListener('change', () => {
        syncMeta();
        const id = chk.getAttribute('data-cert-id');
        if (!st.checks) st.checks = {};
        st.checks[id] = chk.checked;
        if (CERT_ITEMS.every((it) => st.checks[it.id])) {
          st.certifiedAt = new Date().toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
        }
        save();
        render();
      });
    });

    document.getElementById('btn-v80-cert-all')?.addEventListener('click', () => {
      syncMeta();
      st.checks = {};
      CERT_ITEMS.forEach((it) => {
        st.checks[it.id] = true;
      });
      st.certifiedAt = new Date().toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
      save();
      opts.onNotify?.('Pre-Game Safety & Rulebook Certification complete!');
      render();
    });

    document.getElementById('btn-v80-cert-copy')?.addEventListener('click', async () => {
      syncMeta();
      const lvl = getLevelById(game?.levelId || 'youth_flag');
      const txt =
        `✓ PRE-GAME CERTIFICATION (${lvl.shortName}): ${game?.awayName || 'Away'} @ ${game?.homeName || 'Home'}\n` +
        `• Verified: ${doneCount}/${CERT_ITEMS.length} checks (${st.certifiedAt || 'In Progress'})\n` +
        `• Captains: ${game?.awayName || 'Away'} [${st.awayCaptains || '—'}] | ${game?.homeName || 'Home'} [${st.homeCaptains || '—'}]\n` +
        `• Referee: ${st.refName || '—'}`;
      try {
        await navigator.clipboard.writeText(txt);
        opts.onNotify?.('Copied Pre-Game Certification Log!');
      } catch {
        opts.onNotify?.(txt);
      }
    });
  };

  render();
}
