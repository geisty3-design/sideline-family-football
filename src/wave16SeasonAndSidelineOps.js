// Sideline Family V7.2 (Wave 16 — Season Dashboard, Referee Signals, Ironman Matrix & Sideline Ops):
// 1. On-Device Team Season Dashboard & Record Book (Grouped into separate sections by Organization)
// 2. Visual Referee Hand-Signal Decoder (10 Geometric Referee Signal Diagrams + Active Rulebook Enforcement)
// 3. Two-Way "Ironman" Load & 3-Platoon Matrix (Offense • Defense • Special Teams Fatigue Tracker + PNG)
// 4. Chain-Gang Clip & Line-to-Gain Helper (50/80/100-Yd Clip Lock, Instant Short/1st-Down Math & Scoreboard Sync)
// 5. "Hidden Yardage" & Turnover Margin Scout Card (Avg Start Field Position, Net Punt Swing & TO Margin)
// 6. Home-Game Concession, Gate, Announcer & Field-Crew Shift Board (Group-Chat Text + 1080x1350 PNG, 0 Calendar Spam)
// 7. 3rd-Down Stadium Bell & Bluetooth PA Soundboard Deck (Zero-Asset Web Audio Stingers + Player Walk-Up PA Intro)
// Strictly zero artificial/pre-populated numbers or automatic Google Calendar writes.

import { getFootballOrganizationGroups, getLevelById } from './presets.js';

const V72_IRONMAN_KEY = 'sideline_v72_ironman_platoons_v1';
const V72_CHAIN_CLIP_KEY = 'sideline_v72_chaingang_clip_v1';
const V72_HIDDEN_YDS_KEY = 'sideline_v72_hidden_yardage_v1';
const V72_SHIFTS_KEY = 'sideline_v72_volunteer_shifts_v1';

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
// 1. ON-DEVICE TEAM SEASON DASHBOARD & RECORD BOOK (SEPARATED BY ORGANIZATION)
// ============================================================================

export function openOrgSeasonDashboardModal(game, savedGames, openModal, opts = {}) {
  const list = Array.isArray(savedGames) ? savedGames : [];
  const orgGroups = getFootballOrganizationGroups();
  let activeOrgFilter = 'all';

  const computeTeamRecords = (gamesSubset) => {
    const map = new Map();
    const ensure = (name) => {
      const k = String(name || 'Team').trim();
      if (!map.has(k)) {
        map.set(k, { team: k, w: 0, l: 0, t: 0, pf: 0, pa: 0, homeW: 0, homeL: 0, awayW: 0, awayL: 0, diffs: [] });
      }
      return map.get(k);
    };
    for (const g of gamesSubset) {
      if (!g || !g.awayName || !g.homeName) continue;
      const as = Number(g.awayScore || 0);
      const hs = Number(g.homeScore || 0);
      const aRec = ensure(g.awayName);
      const hRec = ensure(g.homeName);
      aRec.pf += as;
      aRec.pa += hs;
      aRec.diffs.push(as - hs);
      hRec.pf += hs;
      hRec.pa += as;
      hRec.diffs.push(hs - as);
      if (as > hs) {
        aRec.w += 1;
        aRec.awayW += 1;
        hRec.l += 1;
        hRec.homeL += 1;
      } else if (hs > as) {
        hRec.w += 1;
        hRec.homeW += 1;
        aRec.l += 1;
        aRec.awayL += 1;
      } else {
        aRec.t += 1;
        hRec.t += 1;
      }
    }
    return [...map.values()].sort((a, b) => b.w - a.w || b.pf - b.pa - (a.pf - a.pa));
  };

  const render = () => {
    const populatedGroups = orgGroups
      .map((grp) => {
        const idSet = new Set(grp.levels.map((l) => l.id));
        const gList = list.filter((sg) => idSet.has(sg.levelId));
        return { ...grp, games: gList, records: computeTeamRecords(gList) };
      })
      .filter((grp) => grp.games.length > 0);

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div class="org-filter-strip">
          <button type="button" data-v72-org="all" class="org-filter-chip ${
            activeOrgFilter === 'all' ? 'active' : ''
          }">All Organizations (${list.length} Saved)</button>
          ${populatedGroups
            .map(
              (grp) => `
              <button type="button" data-v72-org="${esc(grp.id)}" class="org-filter-chip ${
                activeOrgFilter === grp.id ? 'active' : ''
              }">${esc(grp.shortLabel)} (${grp.games.length})</button>`
            )
            .join('')}
        </div>

        ${
          list.length === 0
            ? `<div class="org-section-card" style="--org-accent:#fcc934;">
                <div style="font-weight:800;color:#fcc934;">0 SAVED GAMES YET — CLEAN 0-0-0 RECORD BOOK</div>
                <div style="font-size:0.84rem;color:#cbd5e1;">Save any matchup on the Scoreboard tab and this Season Dashboard will automatically group your W-L-T records, PPG averages, Home/Away splits, and margin trends into separate sections by Organization.</div>
              </div>`
            : populatedGroups
                .filter((grp) => activeOrgFilter === 'all' || activeOrgFilter === grp.id)
                .map(
                  (grp) => `
                  <section class="org-section-card" style="--org-accent:${esc(grp.accent)};">
                    <div class="org-section-head">
                      <div>
                        <h3 class="org-section-title">${esc(grp.title)}</h3>
                        <p class="org-section-sub">${grp.games.length} Verified Saved ${
                          grp.games.length === 1 ? 'Game' : 'Games'
                        } &bull; Real W-L-T, PPG &amp; Home/Away Split</p>
                      </div>
                      <span class="org-section-badge">${grp.records.length} Teams</span>
                    </div>
                    <div style="display:flex;flex-direction:column;gap:7px;">
                      ${grp.records
                        .map((r, idx) => {
                          const gp = Math.max(1, r.w + r.l + r.t);
                          const ppg = (r.pf / gp).toFixed(1);
                          const papg = (r.pa / gp).toFixed(1);
                          const diff = r.pf - r.pa;
                          const trend = r.diffs
                            .slice(-5)
                            .map((d) => (d > 0 ? `+${d}` : String(d)))
                            .join(', ');
                          return `
                            <div style="padding:9px 12px;border-radius:11px;background:rgba(255,255,255,0.04);display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
                              <div>
                                <div style="font-weight:800;color:#fff;">${idx + 1}. ${esc(r.team)} <span style="color:#50e39a;margin-left:6px;">${r.w}-${r.l}${
                                  r.t > 0 ? `-${r.t}` : ''
                                }</span></div>
                                <div style="font-size:0.75rem;color:#94a3b8;">PPG ${ppg} / Allowed ${papg} &bull; Home ${r.homeW}-${r.homeL} &bull; Away ${r.awayW}-${r.awayL} &bull; Last: [${esc(
                                  trend
                                )}]</div>
                              </div>
                              <div style="font-weight:900;color:${diff >= 0 ? '#fcc934' : '#ff5c6c'};">
                                ${diff >= 0 ? `+${diff}` : diff} DIFF
                              </div>
                            </div>`;
                        })
                        .join('')}
                    </div>
                  </section>`
                )
                .join('')
        }
      </div>
    `;

    openModal('Team Season Dashboard & Record Book', 'Separated by Organization • 100% Real Saved-Game Records', html);

    document.querySelectorAll('[data-v72-org]').forEach((btn) => {
      btn.addEventListener('click', () => {
        activeOrgFilter = btn.getAttribute('data-v72-org') || 'all';
        render();
      });
    });
  };

  render();
}

// ============================================================================
// 2. VISUAL REFEREE HAND-SIGNAL DECODER (ACTIVE ORGANIZATION ENFORCEMENT)
// ============================================================================

const REFEREE_SIGNALS = [
  {
    id: 'touchdown',
    title: 'Touchdown / Field Goal Good',
    mechanic: 'Both arms extended straight vertically above the head, palms facing inward.',
    armsSvg: `<circle cx="40" cy="22" r="7" stroke="#fcc934" stroke-width="2.5" fill="none"/><path d="M40 29v24M28 53l12-16 12 16M31 34L26 9M49 34L54 9" stroke="#50e39a" stroke-width="3" stroke-linecap="round"/>`,
    ruleLookup: (lvl) => `Awards +6 Touchdown (or +3 Field Goal) under ${lvl.shortName}.`,
  },
  {
    id: 'holding',
    title: 'Offensive / Defensive Holding',
    mechanic: 'Grasping one wrist with the opposite hand in front of the chest.',
    armsSvg: `<circle cx="40" cy="20" r="7" stroke="#fcc934" stroke-width="2.5" fill="none"/><path d="M40 27v25M30 35l10 7 12-5M42 42v-8" stroke="#38bdf8" stroke-width="3" stroke-linecap="round"/>`,
    ruleLookup: (lvl) =>
      lvl.id.includes('flag')
        ? `${lvl.shortName}: Defensive holding/tackling is +10 yds & Automatic 1st Down.`
        : `${lvl.shortName}: Offense Holding = -10 yds (replay down); Defense Holding = +5/+10 yds & Auto 1st.`,
  },
  {
    id: 'false_start',
    title: 'False Start / Encroachment',
    mechanic: 'Two fists rotating around each other horizontally in front of chest after dead-ball whistle.',
    armsSvg: `<circle cx="40" cy="20" r="7" stroke="#fcc934" stroke-width="2.5" fill="none"/><path d="M40 27v25" stroke="#fff" stroke-width="2.5"/><circle cx="40" cy="39" r="9" stroke="#fcc934" stroke-width="2.5" stroke-dasharray="4 3" fill="none"/>`,
    ruleLookup: (lvl) => `${lvl.shortName}: Dead-ball foul, 5 yards from succeeding spot, replay current down.`,
  },
  {
    id: 'dpi',
    title: 'Pass Interference (OPI / DPI)',
    mechanic: 'Both hands pushed forward from shoulders with palms vertical (pushing motion).',
    armsSvg: `<circle cx="40" cy="20" r="7" stroke="#fcc934" stroke-width="2.5" fill="none"/><path d="M40 27v25M40 34l19-2M40 39l19 1M61 28v16" stroke="#ff5c6c" stroke-width="2.8" stroke-linecap="round"/>`,
    ruleLookup: (lvl) =>
      lvl.id === 'pro_nfl'
        ? 'NFL Rulebook: DPI is a Spot Foul + Automatic 1st Down (ball placed at 1-yd line if in endzone).'
        : `${lvl.shortName}: 15-yard penalty (10 yds in Youth Flag) + Automatic 1st Down on DPI.`,
  },
  {
    id: 'flag_guard',
    title: 'Flag Guarding / Diving (Flag)',
    mechanic: 'One arm held across waist while opposite hand chops downward past hip flag.',
    armsSvg: `<circle cx="40" cy="20" r="7" stroke="#fcc934" stroke-width="2.5" fill="none"/><path d="M40 27v25M40 34l-14 14M40 34l12 18" stroke="#fcc934" stroke-width="3" stroke-linecap="round"/>`,
    ruleLookup: (lvl) =>
      lvl.id === 'bayfl_flag'
        ? 'BAYFL 8v8 Flag: Spot foul (-5 yds) + Loss of Down when shielding flags from defender.'
        : 'Youth / Adult Flag: -5 yards from spot of foul + Loss of Down.',
  },
  {
    id: 'illegal_blitz',
    title: 'Illegal Blitz / Rush Violation (BAYFL & Flag)',
    mechanic: 'Hand tapping top of head followed by pointing toward defensive backfield.',
    armsSvg: `<circle cx="40" cy="22" r="7" stroke="#fcc934" stroke-width="2.5" fill="none"/><path d="M40 29v24M40 35l-12-16 10-5M40 36l18 0" stroke="#ff5c6c" stroke-width="2.8" stroke-linecap="round"/>`,
    ruleLookup: (lvl) =>
      lvl.id.startsWith('bayfl_mighty')
        ? 'BAYFL Mighty Mites Bylaw: NO BLITZING ALLOWED — 15-yard penalty + Mandatory Head Coach Warning!'
        : lvl.id.includes('flag')
          ? 'Flag Rulebook: Rusher must start 7+ yards behind LOS (+5 yds & Auto 1st Down).'
          : `${lvl.shortName}: Standard blitzing permitted unless restricted by local youth age rule.`,
  },
  {
    id: 'safety',
    title: 'Safety (+2 Defense)',
    mechanic: 'Palms pressed together overhead forming a triangle peak above the referee’s head.',
    armsSvg: `<circle cx="40" cy="24" r="7" stroke="#fcc934" stroke-width="2.5" fill="none"/><path d="M40 31v23M30 35L40 8L50 35" stroke="#fcc934" stroke-width="3" stroke-linecap="round" fill="none"/>`,
    ruleLookup: (lvl) => `${lvl.shortName}: +2 points to Defense + offense free-kicks (or turnover of possession in Flag).`,
  },
  {
    id: 'unsportsmanlike',
    title: 'Unsportsmanlike Conduct / Personal Foul',
    mechanic: 'Arms extended horizontally out to both sides (Unsportsmanlike) or wrist chop overhead (Personal Foul).',
    armsSvg: `<circle cx="40" cy="20" r="7" stroke="#fcc934" stroke-width="2.5" fill="none"/><path d="M40 27v26M16 34h48" stroke="#ff5c6c" stroke-width="3" stroke-linecap="round"/>`,
    ruleLookup: (lvl) => `${lvl.shortName}: 15-yard penalty (Auto 1st if on defense); 2 unsportsmanlike fouls = automatic disqualification.`,
  },
];

export function openRefereeHandSignalDecoderModal(game, openModal) {
  const lvl = getLevelById(game?.levelId || 'youth_flag');
  const html = `
    <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:10px;">
      <div style="padding:10px 12px;border-radius:11px;background:rgba(252,201,52,0.12);border:1px solid rgba(252,201,52,0.35);font-size:0.82rem;color:#f8fafc;">
        Showing official referee mechanics &amp; exact yardage enforcement for active rulebook: <strong style="color:#fcc934;">${esc(
          lvl.fullName
        )}</strong>
      </div>
      <div style="display:grid;grid-template-columns:repeat(auto-fill,minmax(255px,1fr));gap:10px;">
        ${REFEREE_SIGNALS.map(
          (sig) => `
          <div style="padding:11px;border-radius:14px;background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);display:flex;gap:11px;align-items:flex-start;">
            <svg viewBox="0 0 80 62" width="58" height="50" style="flex-shrink:0;background:#081019;border-radius:10px;border:1px solid rgba(255,255,255,0.12);">
              ${sig.armsSvg}
            </svg>
            <div style="display:flex;flex-direction:column;gap:3px;">
              <div style="font-weight:900;font-size:0.88rem;color:#fff;">${esc(sig.title)}</div>
              <div style="font-size:0.74rem;color:#94a3b8;">${esc(sig.mechanic)}</div>
              <div style="font-size:0.75rem;color:#50e39a;font-weight:700;margin-top:2px;">${esc(sig.ruleLookup(lvl))}</div>
            </div>
          </div>`
        ).join('')}
      </div>
    </div>
  `;
  openModal('Visual Referee Hand-Signal Decoder', `Official Mechanics & ${lvl.shortName} Enforcement`, html);
}

// ============================================================================
// 3. TWO-WAY "IRONMAN" LOAD & 3-PLATOON MATRIX (OFFENSE • DEFENSE • SPECIAL TEAMS)
// ============================================================================

export function openTwoWayIronmanMatrixModal(game, familyRoster, openModal, opts = {}) {
  const roster = Array.isArray(familyRoster) ? familyRoster : [];
  let map;
  try {
    map = JSON.parse(localStorage.getItem(V72_IRONMAN_KEY) || '{}') || {};
  } catch {
    map = {};
  }

  const save = () => {
    try {
      localStorage.setItem(V72_IRONMAN_KEY, JSON.stringify(map));
    } catch {
      // ignore
    }
  };

  const render = () => {
    let ironmanCount = 0;
    roster.forEach((p, idx) => {
      const k = `${p.name}_${p.jersey || idx}`;
      const r = map[k] || {};
      const ways = (r.off ? 1 : 0) + (r.def ? 1 : 0) + (r.st ? 1 : 0);
      if (ways >= 2) ironmanCount += 1;
    });

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;padding:10px 12px;border-radius:12px;background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);">
          <div>
            <div style="font-size:0.74rem;font-weight:800;color:#fcc934;">3-PLATOON TWO-WAY FATIGUE MONITOR</div>
            <div style="font-size:0.84rem;color:#fff;"><strong>${ironmanCount}</strong> Two-Way / Ironman athlete(s) playing multiple units</div>
          </div>
          <button id="btn-v72-iron-png" type="button" class="primary-btn">Export Platoon PNG</button>
        </div>

        ${
          roster.length === 0
            ? `<div style="padding:14px;color:var(--text-muted);font-size:0.84rem;">Add athletes on the Players tab to assign Offense / Defense / Special Teams platoons.</div>`
            : `<div style="display:flex;flex-direction:column;gap:6px;">
                ${roster
                  .map((p, idx) => {
                    const k = `${p.name}_${p.jersey || idx}`;
                    const r = map[k] || { off: p.unit === 'Offense', def: p.unit === 'Defense', st: p.unit === 'Special' };
                    const ways = (r.off ? 1 : 0) + (r.def ? 1 : 0) + (r.st ? 1 : 0);
                    const snaps = Number(game?.playerSnaps?.[`${p.name} #${p.jersey}`] || game?.playerSnaps?.[p.name] || 0);
                    const badge =
                      ways === 3
                        ? ['3-WAY IRONMAN • ROTATE BREATHER', '#ff5c6c']
                        : ways === 2
                          ? ['2-WAY STARTER', '#fcc934']
                          : ways === 1
                            ? ['1-PLATOON FRESH', '#50e39a']
                            : ['BENCH / READY SUB', '#38bdf8'];
                    return `
                      <div style="padding:9px 12px;border-radius:11px;background:rgba(15,23,34,0.88);border:1px solid ${badge[1]};display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
                        <div>
                          <strong style="color:#fff;">#${esc(p.jersey || '—')} ${esc(p.name)}</strong>
                          <span style="font-size:0.75rem;color:#94a3b8;margin-left:6px;">${esc(p.position || 'ATH')} &bull; ${snaps} snaps</span>
                          <span style="margin-left:8px;font-size:0.7rem;font-weight:900;color:${badge[1]};">${badge[0]}</span>
                        </div>
                        <div style="display:flex;gap:6px;">
                          ${[
                            ['off', 'OFFENSE'],
                            ['def', 'DEFENSE'],
                            ['st', 'SPEC TEAMS'],
                          ]
                            .map(
                              ([uKey, uLbl]) => `
                              <button type="button" data-iron-k="${esc(k)}" data-iron-u="${uKey}" style="padding:5px 10px;border-radius:999px;font-size:0.72rem;font-weight:800;border:1px solid ${
                                r[uKey] ? '#fcc934' : 'rgba(255,255,255,0.16)'
                              };background:${r[uKey] ? '#fcc934' : 'rgba(255,255,255,0.05)'};color:${
                                r[uKey] ? '#0b111a' : '#dce6f2'
                              };">${uLbl}</button>`
                            )
                            .join('')}
                        </div>
                      </div>`;
                  })
                  .join('')}
              </div>`
        }
      </div>
    `;

    openModal('Two-Way "Ironman" & 3-Platoon Matrix', 'Offense • Defense • Special Teams Load & Sub Rotation', html);

    document.querySelectorAll('[data-iron-k]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const k = btn.getAttribute('data-iron-k');
        const u = btn.getAttribute('data-iron-u');
        if (!map[k]) map[k] = { off: false, def: false, st: false };
        map[k][u] = !map[k][u];
        save();
        render();
      });
    });

    document.getElementById('btn-v72-iron-png')?.addEventListener('click', () => {
      const c = document.createElement('canvas');
      c.width = 1080;
      c.height = 1350;
      const ctx = c.getContext('2d');
      ctx.fillStyle = '#070B10';
      ctx.fillRect(0, 0, 1080, 1350);
      ctx.fillStyle = '#FCC934';
      ctx.font = 'bold 36px sans-serif';
      ctx.fillText('3-PLATOON LINEUP & TWO-WAY IRONMAN MATRIX', 56, 84);
      roster.slice(0, 18).forEach((p, idx) => {
        const k = `${p.name}_${p.jersey || idx}`;
        const r = map[k] || {};
        const ways = (r.off ? 1 : 0) + (r.def ? 1 : 0) + (r.st ? 1 : 0);
        const y = 156 + idx * 60;
        ctx.fillStyle = '#111B28';
        ctx.fillRect(56, y - 36, 968, 48);
        ctx.fillStyle = '#FFFFFF';
        ctx.font = 'bold 23px sans-serif';
        ctx.fillText(`#${p.jersey || '—'} ${p.name} (${p.position || 'ATH'})`, 74, y - 4);
        ctx.fillStyle = ways === 3 ? '#FF5C6C' : ways === 2 ? '#FCC934' : '#50E39A';
        ctx.fillText(
          `${r.off ? '[OFF] ' : ''}${r.def ? '[DEF] ' : ''}${r.st ? '[ST] ' : ''}${ways >= 2 ? '• IRONMAN' : ''}`,
          560,
          y - 4
        );
      });
      downloadCanvasPng(c, 'Sideline_3Platoon_Ironman.png', () =>
        opts.onNotify?.('Exported 3-Platoon Ironman Matrix .PNG!')
      );
    });
  };

  render();
}

// ============================================================================
// 4. CHAIN-GANG CLIP & LINE-TO-GAIN HELPER (50 / 80 / 100-YD TURF)
// ============================================================================

export function openChainGangClipHelperModal(game, openModal, callbacks = {}) {
  const fieldLen = Number(game?.fieldLength || 100);
  const dir = game?.possession === 'home' ? -1 : 1;
  let st;
  try {
    st = JSON.parse(localStorage.getItem(V72_CHAIN_CLIP_KEY) || 'null');
  } catch {
    st = null;
  }
  if (!st) {
    const startClip = Number(game?.ballOn || 25);
    const ltg = Math.max(0, Math.min(fieldLen, startClip + dir * Number(game?.yardsToGo || 10)));
    st = { clipYard: startClip, lineToGain: ltg, ballSpot: startClip, down: Number(game?.down || 1) };
  }

  const save = () => {
    try {
      localStorage.setItem(V72_CHAIN_CLIP_KEY, JSON.stringify(st));
    } catch {
      // ignore
    }
  };

  const render = () => {
    const curDir = game?.possession === 'home' ? -1 : 1;
    const distRemaining = curDir === 1 ? st.lineToGain - st.ballSpot : st.ballSpot - st.lineToGain;
    const isFirstDown = distRemaining <= 0;
    const isGoal = st.lineToGain <= 0 || st.lineToGain >= fieldLen;

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:14px;border-radius:14px;background:${
          isFirstDown ? 'rgba(80,227,154,0.16)' : 'rgba(15,23,34,0.95)'
        };border:2px solid ${isFirstDown ? '#50e39a' : '#fcc934'};text-align:center;">
          <div style="font-size:0.75rem;font-weight:900;color:#94a3b8;">
            ${esc(game?.possession === 'home' ? game?.homeName : game?.awayName)} BALL &bull; ${fieldLen}-YD FIELD &bull; BACK CLIP AT ${
              st.clipYard
            } &rarr; LINE-TO-GAIN ${st.lineToGain}
          </div>
          <div style="font-size:1.65rem;font-weight:900;color:${isFirstDown ? '#50e39a' : '#fcc934'};margin-top:4px;">
            ${
              isFirstDown
                ? `FIRST DOWN! (+${Math.abs(distRemaining)} YD PAST STAKES)`
                : `SHORT BY ${distRemaining} YD${distRemaining === 1 ? '' : 'S'} (${isGoal ? 'GOAL' : `NEED ${st.lineToGain}-YD LINE`})`
            }
          </div>
        </div>

        <div style="padding:12px;border-radius:12px;background:rgba(255,255,255,0.04);display:flex;flex-direction:column;gap:8px;">
          <label style="font-size:0.8rem;font-weight:800;color:#fff;">
            LIVE BALL SPOT: <strong style="color:#38bdf8;font-size:1.1rem;">${st.ballSpot}-Yard Line</strong>
          </label>
          <input id="v72-cg-slider" type="range" min="1" max="${fieldLen - 1}" value="${st.ballSpot}" style="width:100%;" />
          <div style="display:flex;gap:6px;flex-wrap:wrap;justify-content:center;">
            ${[-5, -1, 1, 5]
              .map(
                (d) =>
                  `<button type="button" data-cg-step="${d}" class="photo-glass-btn" style="padding:7px 14px;font-weight:900;">${
                    d > 0 ? `+${d} Yd` : `${d} Yd`
                  }</button>`
              )
              .join('')}
          </div>
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button id="btn-v72-cg-newclip" type="button" class="primary-btn" style="flex:1;">Reset 1st-Down Clip Here (${
            st.ballSpot
          })</button>
          <button id="btn-v72-cg-sync" type="button" class="secondary-btn" style="flex:1;border-color:#50e39a;color:#50e39a;">Apply Spot to Scoreboard</button>
        </div>
      </div>
    `;

    openModal('Chain-Gang Clip & Line-to-Gain Helper', 'Zero-Math Sideline Stake & Measurement Assistant', html);

    document.getElementById('v72-cg-slider')?.addEventListener('input', (e) => {
      st.ballSpot = Number(e.target.value);
      save();
      render();
    });

    document.querySelectorAll('[data-cg-step]').forEach((b) => {
      b.addEventListener('click', () => {
        const step = Number(b.getAttribute('data-cg-step') || 0);
        st.ballSpot = Math.max(1, Math.min(fieldLen - 1, st.ballSpot + step));
        save();
        render();
      });
    });

    document.getElementById('btn-v72-cg-newclip')?.addEventListener('click', () => {
      const stepYds = game?.levelId?.includes('flag') ? 20 : 10;
      st.clipYard = st.ballSpot;
      st.lineToGain = Math.max(0, Math.min(fieldLen, st.ballSpot + curDir * stepYds));
      st.down = 1;
      save();
      render();
    });

    document.getElementById('btn-v72-cg-sync')?.addEventListener('click', () => {
      const nextDown = isFirstDown ? 1 : Math.min(4, (Number(game?.down || 1) % 4) + 1);
      const nextYtg = isFirstDown ? 10 : Math.max(1, distRemaining);
      if (isFirstDown) {
        st.clipYard = st.ballSpot;
        st.lineToGain = Math.max(0, Math.min(fieldLen, st.ballSpot + curDir * 10));
        save();
      }
      callbacks.onApplyChainSpot?.(nextDown, nextYtg, st.ballSpot);
      render();
    });
  };

  render();
}

// ============================================================================
// 5. "HIDDEN YARDAGE" & TURNOVER MARGIN SCOUT CARD
// ============================================================================

export function openHiddenYardageAndTurnoverModal(game, openModal) {
  let st;
  try {
    st = JSON.parse(localStorage.getItem(V72_HIDDEN_YDS_KEY) || 'null');
  } catch {
    st = null;
  }
  if (!st) {
    st = {
      awayStarts: [],
      homeStarts: [],
      awayNetPuntYds: 0,
      homeNetPuntYds: 0,
      awayTakeaways: 0,
      homeTakeaways: 0,
      awayPtsOffTo: 0,
      homePtsOffTo: 0,
    };
  }

  const save = () => localStorage.setItem(V72_HIDDEN_YDS_KEY, JSON.stringify(st));
  const avg = (arr) => (arr.length === 0 ? null : Math.round(arr.reduce((a, b) => a + b, 0) / arr.length));

  const render = () => {
    const aAvg = avg(st.awayStarts);
    const hAvg = avg(st.homeStarts);
    const awayMargin = st.awayTakeaways - st.homeTakeaways;
    const homeMargin = -awayMargin;

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;">
          <div style="padding:11px;border-radius:12px;background:rgba(15,23,34,0.92);border:1px solid rgba(252,201,52,0.3);">
            <div style="font-size:0.72rem;font-weight:800;color:#fcc934;">${esc(game?.awayName || 'AWAY')} FIELD POS &amp; TO</div>
            <div style="font-size:1.25rem;font-weight:900;color:#fff;margin-top:2px;">Avg Start: ${
              aAvg !== null ? `Own ${aAvg}` : '—'
            }</div>
            <div style="font-size:0.78rem;color:#50e39a;">TO Margin: ${awayMargin > 0 ? `+${awayMargin}` : awayMargin} &bull; Pts Off TO: ${
              st.awayPtsOffTo
            }</div>
            <div style="font-size:0.75rem;color:#94a3b8;">Net Punt / Walk-Off Yds: ${st.awayNetPuntYds}</div>
          </div>
          <div style="padding:11px;border-radius:12px;background:rgba(15,23,34,0.92);border:1px solid rgba(56,189,248,0.3);">
            <div style="font-size:0.72rem;font-weight:800;color:#38bdf8;">${esc(game?.homeName || 'HOME')} FIELD POS &amp; TO</div>
            <div style="font-size:1.25rem;font-weight:900;color:#fff;margin-top:2px;">Avg Start: ${
              hAvg !== null ? `Own ${hAvg}` : '—'
            }</div>
            <div style="font-size:0.78rem;color:#50e39a;">TO Margin: ${homeMargin > 0 ? `+${homeMargin}` : homeMargin} &bull; Pts Off TO: ${
              st.homePtsOffTo
            }</div>
            <div style="font-size:0.75rem;color:#94a3b8;">Net Punt / Walk-Off Yds: ${st.homeNetPuntYds}</div>
          </div>
        </div>

        <div style="padding:11px;border-radius:12px;background:rgba(255,255,255,0.04);display:flex;flex-direction:column;gap:8px;">
          <div style="font-size:0.74rem;font-weight:800;color:#fcc934;">LOG DRIVE START (YARDS FROM OWN GOAL 1–99) &amp; HIDDEN YARDS</div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;align-items:center;">
            <input id="v72-hy-yard" type="number" min="1" max="99" placeholder="Own Yd (e.g. 32)" class="text-input" style="width:140px;" />
            <button id="btn-v72-hy-away-st" type="button" class="secondary-btn">+ ${esc(game?.awayName || 'Away')} Drive Start</button>
            <button id="btn-v72-hy-home-st" type="button" class="secondary-btn">+ ${esc(game?.homeName || 'Home')} Drive Start</button>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <button id="btn-v72-hy-ato" type="button" class="photo-glass-btn">${esc(game?.awayName || 'Away')} Takeaway (+1)</button>
            <button id="btn-v72-hy-hto" type="button" class="photo-glass-btn">${esc(game?.homeName || 'Home')} Takeaway (+1)</button>
            <button id="btn-v72-hy-apunt" type="button" class="photo-glass-btn">${esc(game?.awayName || 'Away')} +20 Walk-Off Punt</button>
            <button id="btn-v72-hy-hpunt" type="button" class="photo-glass-btn">${esc(game?.homeName || 'Home')} +20 Walk-Off Punt</button>
            <button id="btn-v72-hy-reset" type="button" class="photo-glass-btn" style="color:#ff5c6c;">Reset</button>
          </div>
        </div>
      </div>
    `;

    openModal('"Hidden Yardage" & Turnover Margin', 'Real Field-Position Edge, Walk-Off Punts & Takeaway Differential', html);

    const getYd = () => Math.max(1, Math.min(99, Number(document.getElementById('v72-hy-yard')?.value || 0)));
    document.getElementById('btn-v72-hy-away-st')?.addEventListener('click', () => {
      const y = Number(document.getElementById('v72-hy-yard')?.value || 0);
      if (y > 0) {
        st.awayStarts.push(getYd());
        save();
        render();
      }
    });
    document.getElementById('btn-v72-hy-home-st')?.addEventListener('click', () => {
      const y = Number(document.getElementById('v72-hy-yard')?.value || 0);
      if (y > 0) {
        st.homeStarts.push(getYd());
        save();
        render();
      }
    });
    document.getElementById('btn-v72-hy-ato')?.addEventListener('click', () => {
      st.awayTakeaways += 1;
      save();
      render();
    });
    document.getElementById('btn-v72-hy-hto')?.addEventListener('click', () => {
      st.homeTakeaways += 1;
      save();
      render();
    });
    document.getElementById('btn-v72-hy-apunt')?.addEventListener('click', () => {
      st.awayNetPuntYds += 20;
      save();
      render();
    });
    document.getElementById('btn-v72-hy-hpunt')?.addEventListener('click', () => {
      st.homeNetPuntYds += 20;
      save();
      render();
    });
    document.getElementById('btn-v72-hy-reset')?.addEventListener('click', () => {
      localStorage.removeItem(V72_HIDDEN_YDS_KEY);
      openHiddenYardageAndTurnoverModal(game, openModal);
    });
  };

  render();
}

// ============================================================================
// 6. HOME-GAME CONCESSION, ANNOUNCER & FIELD-CREW SHIFT BOARD (0 CALENDAR SPAM)
// ============================================================================

const VOLUNTEER_STATIONS = [
  { id: 'concessions', label: 'Concession Stand & Grill', accent: '#FCC934' },
  { id: 'gate_5050', label: '50/50 Raffle & Gate Table', accent: '#50E39A' },
  { id: 'chains_spotter', label: 'Chain-Gang & Down Box', accent: '#38BDF8' },
  { id: 'pa_pressbox', label: 'PA Announcer & Clock Booth', accent: '#C084FC' },
  { id: 'cleanup', label: 'Postgame Bleacher & Turf Sweep', accent: '#FB923C' },
];

export function openVolunteerConcessionShiftModal(game, openModal, opts = {}) {
  let shifts;
  try {
    shifts = JSON.parse(localStorage.getItem(V72_SHIFTS_KEY) || '{}') || {};
  } catch {
    shifts = {};
  }

  const save = () => localStorage.setItem(V72_SHIFTS_KEY, JSON.stringify(shifts));

  const render = () => {
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <span style="font-size:0.8rem;color:#cbd5e1;">Separated by Gameday Station &bull; Zero automatic Google Calendar writes</span>
          <div style="display:flex;gap:8px;">
            <button id="btn-v72-sh-copy" type="button" class="secondary-btn">Copy Group-Chat Text</button>
            <button id="btn-v72-sh-png" type="button" class="primary-btn">Export Shift Poster PNG</button>
          </div>
        </div>

        ${VOLUNTEER_STATIONS.map((st) => {
          const rec = shifts[st.id] || { h1: '', h2: '' };
          return `
            <section class="org-section-card" style="--org-accent:${st.accent};padding:0.85rem 1rem;">
              <div style="font-weight:900;font-size:0.9rem;color:#fff;">${esc(st.label)}</div>
              <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
                <input type="text" data-v72-st="${st.id}" data-v72-half="h1" value="${esc(
                  rec.h1 || ''
                )}" placeholder="Pre-Game / 1st Half Family" class="text-input" />
                <input type="text" data-v72-st="${st.id}" data-v72-half="h2" value="${esc(
                  rec.h2 || ''
                )}" placeholder="2nd Half / Postgame Family" class="text-input" />
              </div>
            </section>`;
        }).join('')}
      </div>
    `;

    openModal('Concession, Gate & Field-Crew Shift Board', 'Booster & Parent Gameday Duty Sign-Up Sheet', html);

    document.querySelectorAll('[data-v72-st]').forEach((inp) => {
      inp.addEventListener('change', () => {
        const stId = inp.getAttribute('data-v72-st');
        const half = inp.getAttribute('data-v72-half');
        if (!shifts[stId]) shifts[stId] = { h1: '', h2: '' };
        shifts[stId][half] = inp.value.trim();
        save();
      });
    });

    document.getElementById('btn-v72-sh-copy')?.addEventListener('click', async () => {
      const lines = [`GAMEDAY VOLUNTEER SHIFTS — ${game?.awayName || 'Away'} @ ${game?.homeName || 'Home'}`];
      for (const st of VOLUNTEER_STATIONS) {
        const r = shifts[st.id] || {};
        lines.push(`• ${st.label}: 1H [${r.h1 || 'Open'}] | 2H [${r.h2 || 'Open'}]`);
      }
      try {
        await navigator.clipboard.writeText(lines.join('\n'));
        opts.onNotify?.('Copied Volunteer Shift Board to clipboard!');
      } catch {
        opts.onNotify?.(lines.join('  '));
      }
    });

    document.getElementById('btn-v72-sh-png')?.addEventListener('click', () => {
      const c = document.createElement('canvas');
      c.width = 1080;
      c.height = 1350;
      const ctx = c.getContext('2d');
      ctx.fillStyle = '#070B10';
      ctx.fillRect(0, 0, 1080, 1350);
      ctx.fillStyle = '#FCC934';
      ctx.font = 'bold 38px sans-serif';
      ctx.fillText(`GAMEDAY VOLUNTEER & CONCESSION SHIFTS`, 56, 88);
      ctx.fillStyle = '#38BDF8';
      ctx.font = 'bold 26px sans-serif';
      ctx.fillText(`${game?.awayName || 'Away'} @ ${game?.homeName || 'Home'}`, 56, 132);

      VOLUNTEER_STATIONS.forEach((st, idx) => {
        const r = shifts[st.id] || {};
        const top = 190 + idx * 205;
        ctx.fillStyle = '#111C2B';
        ctx.fillRect(56, top, 968, 175);
        ctx.fillStyle = st.accent;
        ctx.fillRect(56, top, 10, 175);
        ctx.font = 'bold 28px sans-serif';
        ctx.fillText(st.label.toUpperCase(), 88, top + 46);
        ctx.fillStyle = '#FFFFFF';
        ctx.font = 'bold 24px sans-serif';
        ctx.fillText(`1st Half / Pre-Game:  ${r.h1 || 'OPEN SLOT'}`, 88, top + 98);
        ctx.fillText(`2nd Half / Closeout:  ${r.h2 || 'OPEN SLOT'}`, 88, top + 142);
      });
      downloadCanvasPng(c, 'Sideline_Volunteer_Shifts.png', () =>
        opts.onNotify?.('Exported Volunteer Shift Poster .PNG!')
      );
    });
  };

  render();
}

// ============================================================================
// 7. 3RD-DOWN STADIUM BELL & BLUETOOTH PA SOUNDBOARD DECK
// ============================================================================

let deckAudioCtx = null;

function playSynthesizedStadiumStinger(kind) {
  if (typeof window === 'undefined') return;
  const Ctx = window.AudioContext || window.webkitAudioContext;
  if (!Ctx) return;
  if (!deckAudioCtx) deckAudioCtx = new Ctx();
  if (deckAudioCtx.state === 'suspended') deckAudioCtx.resume();
  const now = deckAudioCtx.currentTime;

  if (kind === 'third_down_bell') {
    // Deep metallic stadium church/hells bell clang + overtones
    [220, 440, 659.25, 912].forEach((freq, idx) => {
      const osc = deckAudioCtx.createOscillator();
      const gain = deckAudioCtx.createGain();
      osc.type = idx % 2 === 0 ? 'triangle' : 'sine';
      osc.frequency.setValueAtTime(freq, now);
      gain.gain.setValueAtTime(0.32 / (idx + 1), now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 1.85);
      osc.connect(gain).connect(deckAudioCtx.destination);
      osc.start(now);
      osc.stop(now + 1.9);
    });
    return;
  }

  const notes =
    kind === 'chains_first_down'
      ? [
          [523.25, 0, 0.14],
          [659.25, 0.15, 0.14],
          [783.99, 0.3, 0.34],
        ]
      : kind === 'redzone_siren'
        ? [
            [580, 0, 0.22],
            [860, 0.22, 0.25],
            [580, 0.47, 0.22],
            [860, 0.69, 0.3],
          ]
        : [
            [392.0, 0, 0.15],
            [523.25, 0.16, 0.15],
            [659.25, 0.32, 0.15],
            [783.99, 0.48, 0.48],
          ];

  for (const [freq, offset, dur] of notes) {
    const osc = deckAudioCtx.createOscillator();
    const gain = deckAudioCtx.createGain();
    osc.type = 'sawtooth';
    osc.frequency.setValueAtTime(freq, now + offset);
    gain.gain.setValueAtTime(0.18, now + offset);
    gain.gain.exponentialRampToValueAtTime(0.001, now + offset + dur);
    osc.connect(gain).connect(deckAudioCtx.destination);
    osc.start(now + offset);
    osc.stop(now + offset + dur + 0.02);
  }
}

export function openStadiumBellAndPaSoundboardModal(game, familyRoster, openModal, opts = {}) {
  const roster = Array.isArray(familyRoster) ? familyRoster : [];
  const html = `
    <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
      <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(195px,1fr));gap:10px;">
        <button type="button" data-v72-sfx="third_down_bell" class="primary-btn" style="padding:16px;font-weight:900;background:#fcc934;color:#0b111a;">3RD-DOWN STADIUM BELL</button>
        <button type="button" data-v72-sfx="chains_first_down" class="secondary-btn" style="padding:16px;font-weight:900;border-color:#50e39a;color:#50e39a;">1ST-DOWN CHAINS CHIME</button>
        <button type="button" data-v72-sfx="redzone_siren" class="secondary-btn" style="padding:16px;font-weight:900;border-color:#ff5c6c;color:#ff5c6c;">RED-ZONE ALERT PULSE</button>
        <button type="button" data-v72-sfx="td_brass" class="secondary-btn" style="padding:16px;font-weight:900;border-color:#38bdf8;color:#38bdf8;">TOUCHDOWN BRASS FANFARE</button>
      </div>

      <div style="padding:12px;border-radius:12px;background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);display:flex;flex-direction:column;gap:8px;">
        <div style="font-size:0.74rem;font-weight:800;color:#fcc934;">BLUETOOTH SPEAKER PLAYER WALK-UP PA INTRO</div>
        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <input id="v72-pa-intro" list="v72-pa-roster" type="text" placeholder="Athlete Name &amp; # (e.g. Leo #12, Quarterback)" class="text-input" style="flex:1;" />
          <datalist id="v72-pa-roster">
            ${roster.map((p) => `<option value="Number ${esc(p.jersey || '')}, ${esc(p.name)}, ${esc(p.position || '')}"></option>`).join('')}
          </datalist>
          <button id="btn-v72-pa-speak" type="button" class="primary-btn">Announce Over PA</button>
        </div>
      </div>
    </div>
  `;

  openModal('3rd-Down Stadium Bell & PA Soundboard', 'Zero-File Bluetooth Sideline Speaker Stingers & Player Intros', html);

  document.querySelectorAll('[data-v72-sfx]').forEach((btn) => {
    btn.addEventListener('click', () => {
      playSynthesizedStadiumStinger(btn.getAttribute('data-v72-sfx') || 'third_down_bell');
    });
  });

  document.getElementById('btn-v72-pa-speak')?.addEventListener('click', () => {
    const who = document.getElementById('v72-pa-intro')?.value?.trim() || 'your starting lineup';
    const team = game?.possession === 'home' ? game?.homeName : game?.awayName;
    playSynthesizedStadiumStinger('chains_first_down');
    if (typeof window !== 'undefined' && 'speechSynthesis' in window) {
      setTimeout(() => {
        const u = new SpeechSynthesisUtterance(`Now on the field for ${team || 'your team'} — ${who}!`);
        u.rate = 0.96;
        u.pitch = 0.92;
        window.speechSynthesis.cancel();
        window.speechSynthesis.speak(u);
      }, 450);
    } else {
      opts.onNotify?.('Speech synthesis not supported in this browser.');
    }
  });
}
