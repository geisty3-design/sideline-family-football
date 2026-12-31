// Sideline Family — Wave 10 of 10 Finale (v9.0.0):
// Spring 7v7, Flag Tournament & Offseason Training Ecosystem + Top-8 Favorites Pinning
// Slotted cleanly across the 7 Sideline Studio Departments:
// 1. 7v7 Passing-Tournament Defensive-Stop Scoring Engine & 4.0s Sack Buzzer (Hub 1: Game & Referee)
// 2. Flag-Belt Pull & 7-Yard Rusher Cone 7.0s Stopwatch + No-Run-Zone Guard (Hub 1: Game & Referee)
// 3. NFHS / Youth Days 1–5 Heat-Acclimatization Compliance Tracker (Hub 2: Safety & Medical)
// 4. 28-Drill Position-Specific Coaching Drill Library (Hub 3: Coach & Playbook)
// 5. Offseason Weight-Room & Speed PR Tracker (Hub 4: Positions & Film — starts at 0 PRs)
// 6. Spring Tryout & Camp Evaluation Scorecard .CSV (Hub 5: Team & Parents — starts at 0 evaluations)
// 7. Sideline Studio Top-8 Favorites Pinning Bar (Command Center Header across all 7 Hubs)

const PR_TRACKER_KEY = 'sideline_v90_offseason_prs_v1';
const TRYOUT_EVAL_KEY = 'sideline_v90_tryout_evals_v1';
const HEAT_ACCLIM_KEY = 'sideline_v90_heat_acclim_v1';
const FLAG_PULL_KEY = 'sideline_v90_flag_pull_log_v1';
const TOP8_PINS_KEY = 'sideline_v90_top8_pinned_tools_v1';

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
// 1. 7v7 PASSING-TOURNAMENT DEFENSIVE-STOP SCORING ENGINE & 4.0s SACK BUZZER
// ============================================================================
let sackTimerId = null;

export function open7v7TournamentEngineModal(game, openModal, opts = {}) {
  let limitTenths = 40; // 4.0s standard (or 35 = 3.5s elite)
  let remTenths = 40;
  let running = false;
  let targetSide = 'home';

  if (sackTimerId) {
    clearInterval(sackTimerId);
    sackTimerId = null;
  }

  const stopTimer = () => {
    running = false;
    if (sackTimerId) {
      clearInterval(sackTimerId);
      sackTimerId = null;
    }
  };

  const render = () => {
    const secStr = (remTenths / 10).toFixed(1);
    const expired = remTenths <= 0;

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:14px;border-radius:14px;background:linear-gradient(135deg,${expired ? 'rgba(85,18,28,0.95)' : 'rgba(20,42,33,0.92)'},rgba(10,16,26,0.96));border:2px solid ${expired ? '#ff5c6c' : '#fcc934'};text-align:center;">
          <div style="font-size:0.72rem;font-weight:900;color:#fcc934;text-transform:uppercase;letter-spacing:0.08em;">7v7 QB Throw & Coverage-Sack Clock</div>
          <div id="v90-7v7-clock" style="font-size:2.6rem;font-weight:900;color:${expired ? '#ff5c6c' : '#ffffff'};font-variant-numeric:tabular-nums;margin:4px 0;">${expired ? '0.0s — SACK!' : `${secStr}s`}</div>
          <div style="display:flex;justify-content:center;gap:8px;flex-wrap:wrap;margin-top:6px;">
            <button id="btn-7v7-start" type="button" style="padding:9px 16px;border-radius:999px;border:none;background:${running ? '#ff5c6c' : '#50e39a'};color:#09131c;font-weight:900;cursor:pointer;">
              ${running ? '■ Stop Ball Out' : '▶ Snap 4.0s Clock'}
            </button>
            <button id="btn-7v7-reset-40" type="button" style="padding:9px 13px;border-radius:999px;border:1px solid rgba(252,201,52,0.45);background:rgba(252,201,52,0.14);color:#fcc934;font-weight:800;cursor:pointer;">4.0s Std</button>
            <button id="btn-7v7-reset-35" type="button" style="padding:9px 13px;border-radius:999px;border:1px solid rgba(56,189,248,0.45);background:rgba(56,189,248,0.14);color:#38bdf8;font-weight:800;cursor:pointer;">3.5s Elite</button>
          </div>
        </div>

        <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
          <button type="button" class="btn-7v7-side" data-side="away" style="padding:10px;border-radius:10px;font-weight:900;cursor:pointer;border:1px solid ${targetSide === 'away' ? '#38bdf8' : 'rgba(255,255,255,0.14)'};background:${targetSide === 'away' ? 'rgba(56,189,248,0.18)' : '#0f1824'};color:#fff;">
            Award to ${esc(game?.awayName || 'Away')} (${game?.awayScore ?? 0})
          </button>
          <button type="button" class="btn-7v7-side" data-side="home" style="padding:10px;border-radius:10px;font-weight:900;cursor:pointer;border:1px solid ${targetSide === 'home' ? '#50e39a' : 'rgba(255,255,255,0.14)'};background:${targetSide === 'home' ? 'rgba(80,227,154,0.18)' : '#0f1824'};color:#fff;">
            Award to ${esc(game?.homeName || 'Home')} (${game?.homeScore ?? 0})
          </button>
        </div>

        <div style="padding:11px 12px;border-radius:12px;background:#0f1824;border:1px solid rgba(255,255,255,0.1);">
          <div style="font-size:0.76rem;font-weight:900;color:#fcc934;margin-bottom:8px;">1-TAP 7v7 DEFENSIVE & OFFENSIVE TOURNAMENT SCORING</div>
          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(145px,1fr));gap:8px;">
            <button type="button" class="btn-7v7-award" data-pts="2" data-label="7v7 Defensive Stop (+2)" style="padding:10px;border-radius:11px;border:1px solid rgba(80,227,154,0.45);background:rgba(80,227,154,0.14);color:#50e39a;font-weight:900;cursor:pointer;">+2 Defensive Stop</button>
            <button type="button" class="btn-7v7-award" data-pts="3" data-label="7v7 Interception (+3)" style="padding:10px;border-radius:11px;border:1px solid rgba(56,189,248,0.45);background:rgba(56,189,248,0.14);color:#38bdf8;font-weight:900;cursor:pointer;">+3 Interception</button>
            <button type="button" class="btn-7v7-award" data-pts="2" data-label="7v7 4.0s Coverage Sack (+2)" style="padding:10px;border-radius:11px;border:1px solid rgba(252,201,52,0.45);background:rgba(252,201,52,0.14);color:#fcc934;font-weight:900;cursor:pointer;">+2 4.0s Sack</button>
            <button type="button" class="btn-7v7-award" data-pts="6" data-label="7v7 Passing TD (+6)" style="padding:10px;border-radius:11px;border:none;background:#fcc934;color:#10161e;font-weight:900;cursor:pointer;">+6 Passing TD</button>
            <button type="button" class="btn-7v7-award" data-pts="1" data-label="7v7 5-Yd Try (+1)" style="padding:10px;border-radius:11px;border:1px solid rgba(255,255,255,0.2);background:rgba(255,255,255,0.06);color:#fff;font-weight:800;cursor:pointer;">+1 (5-Yd Try)</button>
            <button type="button" class="btn-7v7-award" data-pts="2" data-label="7v7 10-Yd Try (+2)" style="padding:10px;border-radius:11px;border:1px solid rgba(255,255,255,0.2);background:rgba(255,255,255,0.06);color:#fff;font-weight:800;cursor:pointer;">+2 (10-Yd Try)</button>
          </div>
        </div>
      </div>
    `;

    openModal('7v7 Tournament Scoring & 4.0s Sack Buzzer', html);

    document.getElementById('btn-7v7-start')?.addEventListener('click', () => {
      if (running) {
        stopTimer();
        render();
        return;
      }
      if (remTenths <= 0) remTenths = limitTenths;
      running = true;
      render();
      sackTimerId = setInterval(() => {
        const el = document.getElementById('v90-7v7-clock');
        if (!el) {
          stopTimer();
          return;
        }
        remTenths = Math.max(0, remTenths - 1);
        if (remTenths <= 0) {
          stopTimer();
          opts.onPlayHorn?.();
          render();
        } else {
          el.textContent = `${(remTenths / 10).toFixed(1)}s`;
        }
      }, 100);
    });

    document.getElementById('btn-7v7-reset-40')?.addEventListener('click', () => {
      stopTimer();
      limitTenths = 40;
      remTenths = 40;
      render();
    });

    document.getElementById('btn-7v7-reset-35')?.addEventListener('click', () => {
      stopTimer();
      limitTenths = 35;
      remTenths = 35;
      render();
    });

    document.querySelectorAll('.btn-7v7-side').forEach((b) => {
      b.addEventListener('click', () => {
        targetSide = b.getAttribute('data-side');
        render();
      });
    });

    document.querySelectorAll('.btn-7v7-award').forEach((b) => {
      b.addEventListener('click', () => {
        const pts = Number(b.getAttribute('data-pts') || 0);
        const label = b.getAttribute('data-label') || '7v7 Score';
        opts.onAwardPoints?.(targetSide, pts, label);
        render();
      });
    });
  };

  render();
}

// ============================================================================
// 2. FLAG-BELT PULL & 7-YD RUSHER CONE STOPWATCH + NO-RUN-ZONE GUARD
// ============================================================================
let flagClockId = null;

export function openFlagBeltAndRusherClockModal(game, openModal, opts = {}) {
  const st = loadJson(FLAG_PULL_KEY, { awayPulls: 0, homePulls: 0, rushViolations: 0 });
  let remTenths = 70; // 7.0s youth flag pass clock
  let running = false;

  if (flagClockId) {
    clearInterval(flagClockId);
    flagClockId = null;
  }

  const stopFlagTimer = () => {
    running = false;
    if (flagClockId) {
      clearInterval(flagClockId);
      flagClockId = null;
    }
  };

  const render = () => {
    const fLen = Number(game?.fieldLength || 50);
    const ballOn = Number(game?.ballOn ?? 25);
    const distToGoal = game?.possession === 'home' ? ballOn : Math.max(1, fLen - ballOn);
    const distToMid = Math.abs(Math.floor(fLen / 2) - ballOn);
    const inNoRunZone = distToGoal <= 5 || distToMid <= 5;
    const rusherConeSpot =
      game?.possession === 'home'
        ? Math.max(1, ballOn - 7)
        : Math.min(fLen - 1, ballOn + 7);

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:13px;border-radius:14px;background:${inNoRunZone ? 'rgba(65,18,26,0.92)' : 'rgba(16,32,46,0.92)'};border:1px solid ${inNoRunZone ? '#ff5c6c' : '#38bdf8'};">
          <div style="font-size:0.73rem;font-weight:900;color:${inNoRunZone ? '#ff5c6c' : '#38bdf8'};text-transform:uppercase;">
            ${inNoRunZone ? '🚨 NO-RUN ZONE ACTIVE (WITHIN 5 YDS OF MIDFIELD / GOAL)' : '✓ RUN & PASS ELIGIBLE FIELD ZONE'}
          </div>
          <div style="font-size:0.96rem;font-weight:900;color:#fff;margin-top:3px;">
            Ball @ ${ballOn}-Yd • Set 7-Yd Blitz Rusher Cone @ ${rusherConeSpot}-Yd Line
          </div>
          <div style="font-size:0.75rem;color:#cbd5e1;margin-top:2px;">
            NFL FLAG / USA Football: Any defender rushing QB must align ≥7 yds off LOS at the snap.
          </div>
        </div>

        <div style="padding:13px;border-radius:14px;background:#0f1824;border:1px solid rgba(252,201,52,0.4);text-align:center;">
          <div style="font-size:0.72rem;font-weight:900;color:#fcc934;">YOUTH FLAG 7.0-SECOND PASS CLOCK</div>
          <div id="v90-flag-clock" style="font-size:2.3rem;font-weight:900;color:${remTenths <= 0 ? '#ff5c6c' : '#fff'};font-variant-numeric:tabular-nums;margin:4px 0;">${remTenths <= 0 ? '0.0s — DEAD BALL!' : `${(remTenths / 10).toFixed(1)}s`}</div>
          <div style="display:flex;justify-content:center;gap:8px;">
            <button id="btn-flag-start" type="button" style="padding:9px 16px;border-radius:999px;border:none;background:${running ? '#ff5c6c' : '#50e39a'};color:#09131c;font-weight:900;cursor:pointer;">${running ? '■ Whistle Pull' : '▶ Snap 7.0s Clock'}</button>
            <button id="btn-flag-reset" type="button" style="padding:9px 14px;border-radius:999px;border:1px solid rgba(255,255,255,0.2);background:transparent;color:#fff;font-weight:800;cursor:pointer;">Reset 7.0s</button>
          </div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:8px;">
          <button id="btn-flag-away-pull" type="button" style="padding:10px;border-radius:11px;border:1px solid rgba(56,189,248,0.4);background:rgba(56,189,248,0.12);color:#38bdf8;font-weight:900;cursor:pointer;">
            ${esc(game?.awayName || 'Away')} Flag Pulls: ${st.awayPulls} (+1)
          </button>
          <button id="btn-flag-home-pull" type="button" style="padding:10px;border-radius:11px;border:1px solid rgba(80,227,154,0.4);background:rgba(80,227,154,0.12);color:#50e39a;font-weight:900;cursor:pointer;">
            ${esc(game?.homeName || 'Home')} Flag Pulls: ${st.homePulls} (+1)
          </button>
          <button id="btn-flag-illegal-rush" type="button" style="padding:10px;border-radius:11px;border:1px solid rgba(255,92,108,0.4);background:rgba(255,92,108,0.12);color:#ff5c6c;font-weight:900;cursor:pointer;">
            Illegal <7-Yd Rush: ${st.rushViolations} (+1)
          </button>
        </div>

        <button id="btn-flag-clear-counts" type="button" style="align-self:flex-end;padding:6px 12px;border-radius:999px;border:1px solid rgba(255,255,255,0.18);background:transparent;color:#94a3b8;font-size:0.75rem;font-weight:800;cursor:pointer;">Reset Matchup Counts (0)</button>
      </div>
    `;

    openModal('Flag-Belt Pull & 7-Yd Rusher Cone Stopwatch', html);

    document.getElementById('btn-flag-start')?.addEventListener('click', () => {
      if (running) {
        stopFlagTimer();
        render();
        return;
      }
      if (remTenths <= 0) remTenths = 70;
      running = true;
      render();
      flagClockId = setInterval(() => {
        const el = document.getElementById('v90-flag-clock');
        if (!el) {
          stopFlagTimer();
          return;
        }
        remTenths = Math.max(0, remTenths - 1);
        if (remTenths <= 0) {
          stopFlagTimer();
          opts.onPlayHorn?.();
          render();
        } else {
          el.textContent = `${(remTenths / 10).toFixed(1)}s`;
        }
      }, 100);
    });

    document.getElementById('btn-flag-reset')?.addEventListener('click', () => {
      stopFlagTimer();
      remTenths = 70;
      render();
    });

    document.getElementById('btn-flag-away-pull')?.addEventListener('click', () => {
      st.awayPulls++;
      saveJson(FLAG_PULL_KEY, st);
      render();
    });
    document.getElementById('btn-flag-home-pull')?.addEventListener('click', () => {
      st.homePulls++;
      saveJson(FLAG_PULL_KEY, st);
      render();
    });
    document.getElementById('btn-flag-illegal-rush')?.addEventListener('click', () => {
      st.rushViolations++;
      saveJson(FLAG_PULL_KEY, st);
      render();
    });
    document.getElementById('btn-flag-clear-counts')?.addEventListener('click', () => {
      st.awayPulls = 0;
      st.homePulls = 0;
      st.rushViolations = 0;
      saveJson(FLAG_PULL_KEY, st);
      render();
    });
  };

  render();
}

// ============================================================================
// 3. NFHS / YOUTH DAYS 1–5 HEAT-ACCLIMATIZATION COMPLIANCE TRACKER
// ============================================================================
const ACCLIM_STAGES = [
  'Day 0 — Not Started (No Pads)',
  'Day 1 — Helmets Only (Max 3h • 1 Practice)',
  'Day 2 — Helmets Only (Max 3h • 1 Practice)',
  'Day 3 — Shells: Helmets + Shoulder Pads',
  'Day 4 — Shells: Helmets + Shoulder Pads',
  'Day 5 — Full Pads Practice Unlocked',
  'Day 6+ — ✓ Full Contact & Scrimmage Cleared',
];

export function openHeatAcclimatizationTrackerModal(familyRoster = [], openModal) {
  const st = loadJson(HEAT_ACCLIM_KEY, { daysByAthlete: {}, customAthletes: [] });

  const render = () => {
    const baseList = (Array.isArray(familyRoster) ? familyRoster : []).map(
      (p) => `${p.jersey ? `#${p.jersey} ` : ''}${p.name || 'Athlete'}`
    );
    const allAthletes = Array.from(new Set([...baseList, ...(st.customAthletes || [])]));
    const clearedCount = allAthletes.filter((a) => Number(st.daysByAthlete[a] || 0) >= 5).length;

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:12px 14px;border-radius:14px;background:linear-gradient(135deg,rgba(46,33,12,0.92),rgba(10,16,25,0.96));border:1px solid rgba(252,201,52,0.42);">
          <div style="font-size:0.72rem;font-weight:900;color:#fcc934;text-transform:uppercase;">NFHS / PIAA / USA Football Preseason Mandate</div>
          <div style="font-size:1.04rem;font-weight:900;color:#fff;margin-top:2px;">Days 1–5 Heat-Acclimatization Tracker (${clearedCount} / ${allAthletes.length} Full-Pads Cleared)</div>
          <div style="font-size:0.75rem;color:#cbd5e1;margin-top:2px;">Each athlete must complete individual Days 1–2 (Helmets) & Days 3–4 (Shells) even if joining camp late.</div>
        </div>

        <div style="display:flex;gap:8px;">
          <input id="acclim-add-name" type="text" placeholder="Add athlete name / #jersey (if not in roster)..." style="flex:1;padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
          <button id="btn-acclim-add" type="button" style="padding:9px 14px;border-radius:999px;border:none;background:#50e39a;color:#09131c;font-weight:900;cursor:pointer;">+ Add</button>
        </div>

        <div style="display:flex;flex-direction:column;gap:7px;max-height:260px;overflow-y:auto;">
          ${
            allAthletes.length === 0
              ? `<div style="font-size:0.8rem;color:#64748b;">0 athletes added yet — add players above or in your Roster tab (everyone starts cleanly at Day 0).</div>`
              : allAthletes
                  .map((name) => {
                    const day = Math.max(0, Math.min(6, Number(st.daysByAthlete[name] || 0)));
                    return `
                      <div style="padding:9px 11px;border-radius:11px;background:#0f1824;border:1px solid ${day >= 5 ? 'rgba(80,227,154,0.45)' : 'rgba(255,255,255,0.1)'};display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
                        <div>
                          <div style="font-size:0.86rem;font-weight:900;color:#fff;">${esc(name)}</div>
                          <div style="font-size:0.75rem;color:${day >= 5 ? '#50e39a' : '#fcc934'};font-weight:800;">${esc(ACCLIM_STAGES[day])}</div>
                        </div>
                        <button type="button" class="btn-acclim-step" data-name="${esc(name)}" style="padding:7px 12px;border-radius:999px;border:none;background:${day >= 6 ? '#1e293b' : '#fcc934'};color:${day >= 6 ? '#fff' : '#10161e'};font-weight:900;cursor:pointer;">
                          ${day >= 6 ? 'Reset Day 0' : `+ Complete Day ${day + 1}`}
                        </button>
                      </div>`;
                  })
                  .join('')
          }
        </div>

        <button id="btn-acclim-csv" type="button" style="padding:10px 14px;border-radius:999px;border:1px solid rgba(56,189,248,0.45);background:rgba(56,189,248,0.14);color:#38bdf8;font-weight:900;cursor:pointer;">Export Heat-Acclimatization Compliance (.CSV)</button>
      </div>
    `;

    openModal('Days 1–5 Heat-Acclimatization Tracker', html);

    document.getElementById('btn-acclim-add')?.addEventListener('click', () => {
      const nm = document.getElementById('acclim-add-name')?.value?.trim() || '';
      if (!nm) return;
      if (!st.customAthletes.includes(nm)) st.customAthletes.push(nm);
      saveJson(HEAT_ACCLIM_KEY, st);
      render();
    });

    document.querySelectorAll('.btn-acclim-step').forEach((b) => {
      b.addEventListener('click', () => {
        const nm = b.getAttribute('data-name');
        const cur = Number(st.daysByAthlete[nm] || 0);
        st.daysByAthlete[nm] = cur >= 6 ? 0 : cur + 1;
        saveJson(HEAT_ACCLIM_KEY, st);
        render();
      });
    });

    document.getElementById('btn-acclim-csv')?.addEventListener('click', () => {
      const hdr = 'Athlete,Completed_Day,Equipment_Clearance_Stage,Full_Pads_Cleared\n';
      const rows = allAthletes
        .map((nm) => {
          const d = Math.max(0, Math.min(6, Number(st.daysByAthlete[nm] || 0)));
          return `"${nm.replace(/"/g, "'")}",${d},"${ACCLIM_STAGES[d]}",${d >= 5 ? 'YES' : 'NO'}`;
        })
        .join('\n');
      downloadTextFile(hdr + rows, `Sideline_Heat_Acclimatization_${new Date().toISOString().slice(0, 10)}.csv`);
    });
  };

  render();
}

// ============================================================================
// 4. 28-DRILL POSITION-SPECIFIC COACHING DRILL LIBRARY (Hub 3: Coach & Playbook)
// ============================================================================
const POSITION_DRILLS = [
  { group: 'QB', title: 'Pocket Climb & Muddy-Read Reset', mins: '6 min', setup: '4 cones (5x5 pocket) + 2 broomstick rushers', cue: 'Two hands on ball climbing A-gap; eyes stay downfield, hitch once & rip.' },
  { group: 'QB', title: 'RPO Conflict-Key Mesh Rapid Fire', mins: '8 min', setup: 'RB mesh partner + 1 coach conflict defender at 6 yds', cue: 'Long ride in belly, eyes locked on apex defender hips — pull & throw in 1 step.' },
  { group: 'QB', title: '3-Step / 5-Step Rhythm Footwork Ladder', mins: '5 min', setup: 'Hash line + 3 target nets (Slant, Out, Corner)', cue: 'No heel clicks on plant foot; back cleat hits turf -> ball leaves hand.' },
  { group: 'QB', title: 'Sprint-Out Boundary Shoulder Square', mins: '6 min', setup: 'Edge contain cone at 7 yds + sideline pylon target', cue: 'Gain depth first, dip downhill at 45° so throwing shoulder aligns to target.' },
  { group: 'RB & WR', title: 'Gauntlet High-And-Tight Ball Security', mins: '6 min', setup: '4-cone chute (8 yds) + 4 defenders punching upward', cue: '5 points of pressure (eagle claw over tip), wrist above elbow through traffic.' },
  { group: 'RB & WR', title: 'Top-of-Route Sink & Friendly-Angle Comeback', mins: '7 min', setup: 'LOS cone + 12-yd stem cone + sideline gate', cue: 'Drop hips violently on step 5, work BACK at 45° toward QB away from undercut DB.' },
  { group: 'RB & WR', title: 'Diamond Press-Release & Hand-Swipe Wipe', mins: '7 min', setup: '3 cones in 3-yd diamond at LOS + jam partner', cue: 'Step outside DB frame, karate-chop DB wrist, restack vertical line immediately.' },
  { group: 'RB & WR', title: 'Jump-Cut Lateral Vision Box (Zone Read)', mins: '6 min', setup: '2 trash-can linemen + 1 coach holding gap shield', cue: 'Press playside hip first to pull LB, 1 lateral cut without losing downhill speed.' },
  { group: 'O-Line', title: '6-Inch Power Step & Inside-Hands Shoot', mins: '6 min', setup: 'Board or line strip + hand shield partner', cue: 'First step gains ground & width without false step; thumbs up under breastplate.' },
  { group: 'O-Line', title: 'Combo Double-Team Hip-to-Hip Climb', mins: '8 min', setup: 'Down DT shield + scraping MIKE LB at 4 yds', cue: 'Gallop hip-to-hip through DT hip while 4 eyes watch LB — peel off seamlessly.' },
  { group: 'O-Line', title: 'Kick-Slide Mirror Dodge (Pass Pro)', mins: '7 min', setup: '5-yd hash lane + rusher countering inside/out', cue: 'Post foot anchored inside rusher crotch, flat back, independent punch hands.' },
  { group: 'O-Line', title: 'Skip-Pull & Log/Kick Trap Decision', mins: '7 min', setup: 'Guard pull path + C-gap coach EMOL', cue: 'If DE widens upfield -> kick out his inside #; if DE squeezes flat -> log around.' },
  { group: 'D-Line', title: 'Get-Off & Strike Lockout Shed', mins: '6 min', setup: 'Ball on stick + OL blocker with pad', cue: 'Move on ball twitch, full elbow extension into V-of-neck, peek gap & rip throw.' },
  { group: 'D-Line', title: ' Hoop Figure-8 Speed Rush & Dip Rip', mins: '7 min', setup: '2 flat hoops or 5-yd circle cones + QB dummy', cue: 'Point inside toe at QB, dip inside shoulder below hip height, grab grass if tight.' },
  { group: 'D-Line', title: 'Trap / Down-Block Wrong-Arm Squeeze', mins: '6 min', setup: 'Down-blocking TE + pulling guard', cue: 'Feel down block -> squeeze flat down LOS, wrong-arm puller with outside shoulder to spill.' },
  { group: 'D-Line', title: 'Screen Retrace & Pass-Lane Bat', mins: '5 min', setup: 'OL releasing flat after 2-count', cue: 'Recognize light pressure -> yell SCREEN, retrace RB hip pocket.' },
  { group: 'Linebackers', title: ' Guard-Read Triangle Key Flow (Down / Pull / Pass)', mins: '8 min', setup: 'Center + 2 Guards + RB at 5 yds', cue: 'Step mirrors guard: cloudy window = downhill fill; clear window = fast scrape.' },
  { group: 'Linebackers', title: 'Hawk Leveraged Angle Tackle on Pad/Ring', mins: '7 min', setup: '10x10 alley grid + tackle ring or Pop-Up', cue: 'Track near hip, cheek-to-cheek eyes up through thigh board, wrap & roll.' },
  { group: 'Linebackers', title: 'Hook-to-Curl Wall-#2 Seam Carry', mins: '6 min', setup: 'Slot seam runner + QB passer', cue: 'Collision & wall #2 inside seam so he cannot cross your face cleanly.' },
  { group: 'Linebackers', title: 'A-Gap Blitz Timing & RB Scan Pick', mins: '6 min', setup: '2 guards + pass-pro RB', cue: 'Creep late on cadence indicator, dip skinny shoulder rather than square chest.' },
  { group: 'Defensive Backs', title: 'Pedal-Weave & 45° T-Step Plant Break', mins: '7 min', setup: '10-yd cushion lane + QB shoulder read', cue: 'Chin over toes in backpedal; zero wasted false steps when front shoulder lifts.' },
  { group: 'Defensive Backs', title: 'In-Phase Look-Back High-Point PBU', mins: '7 min', setup: 'Go-route sideline rail + deep ball', cue: 'Secure hip-to-hip first; only snap head back when WR eyes widen & hands rise.' },
  { group: 'Defensive Backs', title: ' Crack-Replace Outside Force Trigger', mins: '6 min', setup: 'Outside WR cracking LB + RB toss sweep', cue: 'Yell CRACK to alert LB, fly uphill immediately to set hard outside edge.' },
  { group: 'Defensive Backs', title: 'Zone-Turn Vision & Post/Wheel Switch', mins: '7 min', setup: '#1 & #2 receivers running Wheel/Post combo', cue: 'Feel #1 sit/under -> pass off & carry vertical wheel threat immediately.' },
  { group: 'Special Teams & Flag', title: 'Flag-Belt Near-Hip Mirror & Two-Hand Pull', mins: '7 min', setup: '5-yd wide chute (7 yds deep)', cue: 'Eyes locked on belly button (never head fakes); attack top socket of both flags.' },
  { group: 'Special Teams & Flag', title: 'Coffin-Corner Punt & Gunner Pin Downed Ball', mins: '6 min', setup: '10-yd line to goal line pylon box', cue: 'Gunners straddle goal line facing field — bat backward before boots touch white!' },
  { group: 'Special Teams & Flag', title: 'Kickoff Coverage Stay-In-Lane Avoid Wedge', mins: '6 min', setup: '5 numbered lane cones across width', cue: 'Maintain 5-yd spacing, butt-and-press return blocker to your leveraged side.' },
  { group: 'Special Teams & Flag', title: 'FG Snap-Hold-Kick 1.30-Second Operation', mins: '7 min', setup: 'LS at 7 yds, holder block & kicker', cue: 'Laces spun forward before ball touches spot; 1.30s snap-to-foot target.' },
];

export function openPositionDrillLibraryModal(openModal) {
  const groups = ['ALL (28)', 'QB', 'RB & WR', 'O-Line', 'D-Line', 'Linebackers', 'Defensive Backs', 'Special Teams & Flag'];
  let selectedGroup = 'ALL (28)';

  const render = () => {
    const visible =
      selectedGroup === 'ALL (28)'
        ? POSITION_DRILLS
        : POSITION_DRILLS.filter((d) => d.group === selectedGroup);

    const html = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:flex;gap:6px;flex-wrap:wrap;">
          ${groups
            .map(
              (g) => `
            <button type="button" class="btn-drill-grp" data-grp="${esc(g)}" style="padding:6px 11px;border-radius:999px;font-size:0.75rem;font-weight:900;cursor:pointer;border:1px solid ${selectedGroup === g ? '#fcc934' : 'rgba(255,255,255,0.14)'};background:${selectedGroup === g ? '#fcc934' : '#0f1824'};color:${selectedGroup === g ? '#10161e' : '#e2e8f0'};">
              ${esc(g)}
            </button>`
            )
            .join('')}
        </div>

        <div style="display:flex;flex-direction:column;gap:8px;max-height:360px;overflow-y:auto;">
          ${visible
            .map(
              (d) => `
            <div style="padding:11px 12px;border-radius:12px;background:#0f1824;border:1px solid rgba(255,255,255,0.09);">
              <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
                <span style="font-size:0.74rem;font-weight:900;color:#50e39a;text-transform:uppercase;">${esc(d.group)}</span>
                <span style="font-size:0.73rem;font-weight:800;color:#fcc934;">⏱ ${esc(d.mins)}</span>
              </div>
              <div style="font-size:0.93rem;font-weight:900;color:#fff;margin-top:2px;">${esc(d.title)}</div>
              <div style="font-size:0.76rem;color:#38bdf8;margin-top:3px;"><strong>Setup:</strong> ${esc(d.setup)}</div>
              <div style="font-size:0.79rem;color:#cbd5e1;margin-top:3px;"><strong>Coaching Cue:</strong> ${esc(d.cue)}</div>
            </div>`
            )
            .join('')}
        </div>
      </div>
    `;

    openModal('28-Drill Position Coaching Library', html);

    document.querySelectorAll('.btn-drill-grp').forEach((b) => {
      b.addEventListener('click', () => {
        selectedGroup = b.getAttribute('data-grp');
        render();
      });
    });
  };

  render();
}

// ============================================================================
// 5. OFFSEASON WEIGHT-ROOM & SPEED PR TRACKER (Starts cleanly at 0 PRs)
// ============================================================================
const PR_LIFTS = [
  'Bench Press (lbs)',
  'Back Squat (lbs)',
  'Power Clean (lbs)',
  'Trap-Bar Deadlift (lbs)',
  'Vertical Jump (in)',
  'Broad Jump (in)',
  '10-Yd Flying Split (sec)',
  '5-10-5 Pro Shuttle (sec)',
];

export function openWeightRoomAndSpeedPrModal(familyRoster = [], openModal, opts = {}) {
  const st = loadJson(PR_TRACKER_KEY, { entries: [] });

  const render = () => {
    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:12px 14px;border-radius:14px;background:linear-gradient(135deg,rgba(19,38,56,0.92),rgba(10,16,25,0.96));border:1px solid rgba(56,189,248,0.38);">
          <div style="font-size:0.72rem;font-weight:900;color:#38bdf8;text-transform:uppercase;">Offseason Strength & Speed Progression</div>
          <div style="font-size:1.02rem;font-weight:900;color:#fff;margin-top:2px;">Weight-Room & Speed PR Ledger (${st.entries.length} Verified Entries)</div>
          <div style="font-size:0.75rem;color:#94a3b8;">Zero pre-filled stats — log real maxes and laser/hand splits to track offseason gains.</div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(145px,1fr));gap:8px;">
          <input id="pr-athlete" type="text" placeholder="Athlete Name & #Jersey" list="pr-roster-datalist" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
          <datalist id="pr-roster-datalist">
            ${(Array.isArray(familyRoster) ? familyRoster : [])
              .map((p) => `<option value="${esc(`${p.jersey ? `#${p.jersey} ` : ''}${p.name || ''}`)}"></option>`)
              .join('')}
          </datalist>
          <select id="pr-metric" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fcc934;border:1px solid rgba(252,201,52,0.38);font-weight:800;">
            ${PR_LIFTS.map((m) => `<option value="${esc(m)}">${esc(m)}</option>`).join('')}
          </select>
          <input id="pr-value" type="number" step="0.01" placeholder="Value (e.g. 225 or 4.38)" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
        </div>

        <button id="btn-pr-save" type="button" style="padding:10px 14px;border-radius:999px;border:none;background:#50e39a;color:#09131c;font-weight:900;cursor:pointer;">+ Log Personal Record</button>

        <div style="display:flex;flex-direction:column;gap:6px;max-height:220px;overflow-y:auto;">
          ${
            st.entries.length === 0
              ? `<div style="font-size:0.8rem;color:#64748b;">0 PRs logged yet.</div>`
              : st.entries
                  .map(
                    (e, idx) => `
                  <div style="padding:8px 10px;border-radius:10px;background:rgba(255,255,255,0.04);display:flex;justify-content:space-between;align-items:center;gap:8px;">
                    <div>
                      <div style="font-size:0.84rem;font-weight:900;color:#fff;">${esc(e.athlete)} • <span style="color:#fcc934;">${esc(e.metric)}: ${esc(e.value)}</span></div>
                      <div style="font-size:0.72rem;color:#94a3b8;">Logged ${esc(e.date)}</div>
                    </div>
                    <button type="button" class="btn-pr-del" data-idx="${idx}" style="background:none;border:none;color:#ff5c6c;font-weight:900;cursor:pointer;">✕</button>
                  </div>`
                  )
                  .join('')
          }
        </div>

        <button id="btn-pr-csv" type="button" style="padding:10px 14px;border-radius:999px;border:1px solid rgba(56,189,248,0.45);background:rgba(56,189,248,0.14);color:#38bdf8;font-weight:900;cursor:pointer;">Export Weight-Room & Speed PRs (.CSV)</button>
      </div>
    `;

    openModal('Offseason Weight-Room & Speed PR Tracker', html);

    document.getElementById('btn-pr-save')?.addEventListener('click', () => {
      const athlete = document.getElementById('pr-athlete')?.value?.trim() || '';
      const metric = document.getElementById('pr-metric')?.value || PR_LIFTS[0];
      const value = document.getElementById('pr-value')?.value?.trim() || '';
      if (!athlete || !value) {
        opts.onNotify?.('Enter athlete name and numeric PR value');
        return;
      }
      st.entries.unshift({
        athlete,
        metric,
        value,
        date: new Date().toISOString().slice(0, 10),
      });
      saveJson(PR_TRACKER_KEY, st);
      render();
    });

    document.querySelectorAll('.btn-pr-del').forEach((b) => {
      b.addEventListener('click', () => {
        st.entries.splice(Number(b.getAttribute('data-idx')), 1);
        saveJson(PR_TRACKER_KEY, st);
        render();
      });
    });

    document.getElementById('btn-pr-csv')?.addEventListener('click', () => {
      const hdr = 'Date,Athlete,Metric,Value\n';
      const rows = st.entries
        .map((e) => `${e.date},"${e.athlete.replace(/"/g, "'")}","${e.metric}",${e.value}`)
        .join('\n');
      downloadTextFile(hdr + rows, `Sideline_Offseason_PRs_${new Date().toISOString().slice(0, 10)}.csv`);
    });
  };

  render();
}

// ============================================================================
// 6. SPRING TRYOUT & CAMP EVALUATION SCORECARD (.CSV) (Hub 5: Team & Parents)
// ============================================================================
export function openTryoutEvaluationScorecardModal(openModal, opts = {}) {
  const st = loadJson(TRYOUT_EVAL_KEY, { evals: [] });

  const render = () => {
    const sorted = st.evals.slice().sort((a, b) => Number(b.total || 0) - Number(a.total || 0));

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:12px 14px;border-radius:14px;background:rgba(16,26,39,0.94);border:1px solid rgba(80,227,154,0.38);">
          <div style="font-size:0.72rem;font-weight:900;color:#50e39a;text-transform:uppercase;">Objective 20-Point Tryout & Draft Board</div>
          <div style="font-size:1.02rem;font-weight:900;color:#fff;margin-top:2px;">Camp & Tryout Evaluation Scorecard (${sorted.length} Evaluated)</div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(135px,1fr));gap:8px;">
          <input id="ev-name" type="text" placeholder="Athlete Name / Bib #" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
          <input id="ev-pos" type="text" placeholder="Pos Group (QB/WR/OL)" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(125px,1fr));gap:8px;">
          ${[
            ['ev-speed', 'Speed / Burst (1–5)'],
            ['ev-hands', 'Hands / Ball (1–5)'],
            ['ev-feet', 'Footwork / Pad (1–5)'],
            ['ev-effort', 'Coachability (1–5)'],
          ]
            .map(
              ([id, lbl]) => `
            <div>
              <label style="font-size:0.72rem;color:#94a3b8;font-weight:800;">${esc(lbl)}</label>
              <select id="${id}" style="width:100%;margin-top:3px;padding:8px;border-radius:9px;background:#0f1824;color:#fcc934;border:1px solid rgba(252,201,52,0.35);font-weight:900;">
                ${[5, 4, 3, 2, 1].map((n) => `<option value="${n}" ${n === 3 ? 'selected' : ''}>${n} / 5</option>`).join('')}
              </select>
            </div>`
            )
            .join('')}
        </div>

        <button id="btn-ev-add" type="button" style="padding:10px 14px;border-radius:999px;border:none;background:#fcc934;color:#10161e;font-weight:900;cursor:pointer;">+ Grade Tryout Athlete</button>

        <div style="display:flex;flex-direction:column;gap:6px;max-height:210px;overflow-y:auto;">
          ${
            sorted.length === 0
              ? `<div style="font-size:0.8rem;color:#64748b;">0 tryout evaluations recorded yet.</div>`
              : sorted
                  .map(
                    (e, i) => `
                  <div style="padding:8px 10px;border-radius:10px;background:rgba(255,255,255,0.04);display:flex;justify-content:space-between;align-items:center;">
                    <div>
                      <span style="font-weight:900;color:#fcc934;">#${i + 1} ${esc(e.name)}</span> <span style="font-size:0.78rem;color:#94a3b8;">(${esc(e.pos)})</span>
                      <div style="font-size:0.74rem;color:#cbd5e1;">Spd ${e.speed} • Ball ${e.hands} • Feet ${e.feet} • Effort ${e.effort}</div>
                    </div>
                    <span style="font-size:0.95rem;font-weight:900;color:#50e39a;">${e.total} / 20</span>
                  </div>`
                  )
                  .join('')
          }
        </div>

        <div style="display:flex;gap:8px;">
          <button id="btn-ev-csv" type="button" style="flex:1;padding:10px 14px;border-radius:999px;border:1px solid rgba(56,189,248,0.45);background:rgba(56,189,248,0.14);color:#38bdf8;font-weight:900;cursor:pointer;">Export Ranked Draft Board (.CSV)</button>
          <button id="btn-ev-clear" type="button" style="padding:10px 14px;border-radius:999px;border:1px solid rgba(255,92,108,0.4);background:rgba(255,92,108,0.12);color:#ff5c6c;font-weight:800;cursor:pointer;">Clear</button>
        </div>
      </div>
    `;

    openModal('Tryout & Camp Evaluation Scorecard', html);

    document.getElementById('btn-ev-add')?.addEventListener('click', () => {
      const name = document.getElementById('ev-name')?.value?.trim() || '';
      const pos = document.getElementById('ev-pos')?.value?.trim() || 'ATH';
      if (!name) {
        opts.onNotify?.('Enter tryout athlete name or bib #');
        return;
      }
      const speed = Number(document.getElementById('ev-speed')?.value || 3);
      const hands = Number(document.getElementById('ev-hands')?.value || 3);
      const feet = Number(document.getElementById('ev-feet')?.value || 3);
      const effort = Number(document.getElementById('ev-effort')?.value || 3);
      st.evals.push({
        name,
        pos,
        speed,
        hands,
        feet,
        effort,
        total: speed + hands + feet + effort,
      });
      saveJson(TRYOUT_EVAL_KEY, st);
      render();
    });

    document.getElementById('btn-ev-clear')?.addEventListener('click', () => {
      st.evals = [];
      saveJson(TRYOUT_EVAL_KEY, st);
      render();
    });

    document.getElementById('btn-ev-csv')?.addEventListener('click', () => {
      const hdr = 'Rank,Athlete_Or_Bib,Position,Speed_5,Ball_Skills_5,Footwork_5,Coachability_5,Total_20\n';
      const rows = sorted
        .map(
          (e, i) =>
            `${i + 1},"${e.name.replace(/"/g, "'")}","${e.pos.replace(/"/g, "'")}",${e.speed},${e.hands},${e.feet},${e.effort},${e.total}`
        )
        .join('\n');
      downloadTextFile(hdr + rows, `Sideline_Tryout_Evaluations_${new Date().toISOString().slice(0, 10)}.csv`);
    });
  };

  render();
}

// ============================================================================
// 7. SIDELINE STUDIO TOP-8 FAVORITES PINNING BAR (Command Center Header)
// ============================================================================
const DEFAULT_TOP8_IDS = [
  'btn-toolbox-giant-downbox',
  'btn-toolbox-aed-card',
  'btn-toolbox-anim-playbook',
  'btn-toolbox-mpr-autosub',
  'btn-toolbox-gopro-bookmark',
  'btn-toolbox-rz-thriller',
];

function collectAllStudioCatalogTiles() {
  const out = [];
  document.querySelectorAll('.pro-command-section .pro-command-tile[id]').forEach((btn) => {
    const id = btn.id;
    const title = btn.querySelector('.pro-tile-title')?.textContent?.trim() || id;
    const meta = btn.querySelector('.pro-tile-meta')?.textContent?.trim() || '';
    const cat = btn.closest('.pro-command-section')?.getAttribute('data-hub-cat') || 'hub';
    out.push({ id, title, meta, cat });
  });
  return out;
}

export function renderTop8FavoritesBar(openModal, opts = {}) {
  const host = document.getElementById('top8-pinned-favorites-host');
  if (!host) return;
  const saved = loadJson(TOP8_PINS_KEY, DEFAULT_TOP8_IDS);
  const pinnedIds = Array.isArray(saved) ? saved.slice(0, 8) : DEFAULT_TOP8_IDS;
  const catalog = collectAllStudioCatalogTiles();
  const map = new Map(catalog.map((t) => [t.id, t]));

  const activeTiles = pinnedIds.map((id) => map.get(id)).filter(Boolean);

  host.innerHTML = `
    <div style="margin:10px 0 8px;padding:10px 12px;border-radius:14px;background:linear-gradient(135deg,rgba(42,33,12,0.78),rgba(12,19,29,0.92));border:1px solid rgba(252,201,52,0.38);">
      <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:8px;">
        <div style="font-size:0.75rem;font-weight:900;color:#fcc934;letter-spacing:0.06em;text-transform:uppercase;">★ My Top-8 Pinned Sideline Tools (${activeTiles.length}/8)</div>
        <button id="btn-customize-top8-pins" type="button" style="padding:4px 10px;border-radius:999px;border:1px solid rgba(252,201,52,0.45);background:rgba(252,201,52,0.16);color:#fcc934;font-size:0.72rem;font-weight:900;cursor:pointer;">★ Pin Top-8</button>
      </div>
      ${
        activeTiles.length === 0
          ? `<div style="font-size:0.76rem;color:#94a3b8;">No tools pinned — tap ★ Pin Top-8 to pin your go-to sideline tools here.</div>`
          : `<div style="display:flex;gap:7px;flex-wrap:wrap;">
              ${activeTiles
                .map(
                  (t) => `
                <button type="button" class="btn-launch-top8-pin" data-target-id="${esc(t.id)}" style="padding:7px 11px;border-radius:10px;border:1px solid rgba(255,255,255,0.15);background:#0f1824;color:#fff;font-size:0.78rem;font-weight:800;cursor:pointer;">
                  ★ ${esc(t.title)}
                </button>`
                )
                .join('')}
            </div>`
      }
    </div>
  `;

  host.querySelectorAll('.btn-launch-top8-pin').forEach((b) => {
    b.addEventListener('click', () => {
      const targetId = b.getAttribute('data-target-id');
      document.getElementById(targetId)?.click();
    });
  });

  document.getElementById('btn-customize-top8-pins')?.addEventListener('click', () => {
    openTop8FavoritesCustomizerModal(openModal, opts);
  });
}

export function openTop8FavoritesCustomizerModal(openModal, opts = {}) {
  const catalog = collectAllStudioCatalogTiles();
  let pinned = Array.isArray(loadJson(TOP8_PINS_KEY, DEFAULT_TOP8_IDS))
    ? loadJson(TOP8_PINS_KEY, DEFAULT_TOP8_IDS).slice(0, 8)
    : DEFAULT_TOP8_IDS.slice();
  let search = '';

  const render = () => {
    const q = search.trim().toLowerCase();
    const filtered = catalog.filter(
      (t) => !q || t.title.toLowerCase().includes(q) || t.meta.toLowerCase().includes(q)
    );

    const html = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div style="font-size:0.86rem;font-weight:900;color:#fcc934;">Pinned Tools: ${pinned.length} / 8</div>
          <button id="btn-top8-reset-def" type="button" style="padding:6px 12px;border-radius:999px;border:1px solid rgba(255,255,255,0.2);background:transparent;color:#cbd5e1;font-size:0.75rem;font-weight:800;cursor:pointer;">Restore Default 6</button>
        </div>
        <input id="top8-search-inp" type="search" value="${esc(search)}" placeholder="Search 130+ tools across all 7 hubs to pin..." style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(195px,1fr));gap:7px;max-height:320px;overflow-y:auto;">
          ${filtered
            .map((t) => {
              const isPin = pinned.includes(t.id);
              return `
                <button type="button" class="btn-toggle-top8-item" data-id="${esc(t.id)}" style="text-align:left;padding:9px 10px;border-radius:10px;cursor:pointer;border:1px solid ${isPin ? '#fcc934' : 'rgba(255,255,255,0.1)'};background:${isPin ? 'rgba(252,201,52,0.16)' : '#0f1824'};color:#fff;">
                  <div style="font-size:0.82rem;font-weight:900;color:${isPin ? '#fcc934' : '#fff'};">${isPin ? '★ ' : '☆ '}${esc(t.title)}</div>
                  <div style="font-size:0.71rem;color:#94a3b8;">${esc(t.meta)}</div>
                </button>`;
            })
            .join('')}
        </div>
      </div>
    `;

    openModal('Customize Top-8 Pinned Sideline Tools', html);

    document.getElementById('top8-search-inp')?.addEventListener('input', (e) => {
      search = e.target.value;
      render();
    });

    document.getElementById('btn-top8-reset-def')?.addEventListener('click', () => {
      pinned = DEFAULT_TOP8_IDS.slice();
      saveJson(TOP8_PINS_KEY, pinned);
      renderTop8FavoritesBar(openModal, opts);
      render();
    });

    document.querySelectorAll('.btn-toggle-top8-item').forEach((b) => {
      b.addEventListener('click', () => {
        const id = b.getAttribute('data-id');
        if (pinned.includes(id)) {
          pinned = pinned.filter((x) => x !== id);
        } else {
          if (pinned.length >= 8) {
            opts.onNotify?.('Maximum 8 favorites reached — unpin one tool first');
            return;
          }
          pinned.push(id);
        }
        saveJson(TOP8_PINS_KEY, pinned);
        renderTop8FavoritesBar(openModal, opts);
        render();
      });
    });
  };

  render();
}
