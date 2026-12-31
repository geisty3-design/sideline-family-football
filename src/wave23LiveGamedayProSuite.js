// Sideline Family — Wave 6 of 10 (Wave 23 / v8.5.0):
// Ultimate Live NFL & College Gameday Replacement for ESPN
// 1. Live Red-Zone & 4Q One-Score Thriller Alert Strip & Command Modal
// 2. Full Live Game Box-Score & Scoring-Summary Drawer (Real ESPN /api/football-hub/game telemetry)
// 3. Separated NCAA Conference Filter Tabs (Big Ten, SEC, ACC, Big 12, FCS, D2, D3)
// 4. NFL Playoff Clinching & Magic-Number Tracker (Live AFC & NFC Seeds 1–7 + Bubble Cutline)
// 5. Head-to-Head Matchup Preview Card (Records, Broadcast TV, Stadium/Dome, Leaders & Share)
// 6. Zero-Spoiler DVR Late-Watch Toggle (Global score mask •• - •• with per-game Reveal button)
// 7. 1-Tap Load Live Pro / College Matchup Into Scorekeeper (0-0 Kickoff Slate or Live Score Mirror)
// Strictly real live ESPN feeds — zero artificial/synthetic games or numbers.

const DVR_SPOILER_SHIELD_KEY = 'sideline_v85_dvr_spoiler_shield_v1';
const DVR_REVEALED_IDS_KEY = 'sideline_v85_dvr_revealed_events_v1';

export const NCAA_CONFERENCE_TABS = [
  { key: 'big10', label: 'Big Ten', groups: '5', sub: 'Big Ten Conference (FBS)' },
  { key: 'sec', label: 'SEC', groups: '8', sub: 'Southeastern Conference (FBS)' },
  { key: 'acc', label: 'ACC', groups: '1', sub: 'Atlantic Coast Conference (FBS)' },
  { key: 'big12', label: 'Big 12', groups: '4', sub: 'Big 12 Conference (FBS)' },
  { key: 'g5', label: 'AAC / MWC / G5', groups: '15', sub: 'American / Group of 5 (FBS)' },
  { key: 'fcs', label: 'NCAA FCS', groups: '81', sub: 'Division I FCS Championship Subdivision' },
  { key: 'd2', label: 'NCAA D2', groups: '35', sub: 'NCAA Division II Football' },
  { key: 'd3', label: 'NCAA D3', groups: '57', sub: 'NCAA Division III Football' },
];

function esc(val) {
  return String(val ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

export function isDvrSpoilerShieldEnabled() {
  try {
    return localStorage.getItem(DVR_SPOILER_SHIELD_KEY) === 'true';
  } catch {
    return false;
  }
}

export function setDvrSpoilerShieldEnabled(enabled) {
  try {
    localStorage.setItem(DVR_SPOILER_SHIELD_KEY, enabled ? 'true' : 'false');
    if (!enabled) {
      sessionStorage.removeItem(DVR_REVEALED_IDS_KEY);
    }
  } catch {
    // ignore storage errors
  }
  return Boolean(enabled);
}

export function toggleDvrSpoilerShield() {
  return setDvrSpoilerShieldEnabled(!isDvrSpoilerShieldEnabled());
}

export function isGameScoreRevealed(eventId) {
  if (!isDvrSpoilerShieldEnabled()) return true;
  if (!eventId) return false;
  try {
    const arr = JSON.parse(sessionStorage.getItem(DVR_REVEALED_IDS_KEY) || '[]');
    return Array.isArray(arr) && arr.includes(String(eventId));
  } catch {
    return false;
  }
}

export function toggleGameScoreRevealed(eventId) {
  if (!eventId) return;
  try {
    const id = String(eventId);
    const arr = JSON.parse(sessionStorage.getItem(DVR_REVEALED_IDS_KEY) || '[]');
    const list = Array.isArray(arr) ? arr : [];
    const idx = list.indexOf(id);
    if (idx >= 0) list.splice(idx, 1);
    else list.push(id);
    sessionStorage.setItem(DVR_REVEALED_IDS_KEY, JSON.stringify(list));
  } catch {
    // ignore
  }
}

export function isFourthQuarterOneScoreThriller(g) {
  if (!g || g.state !== 'in') return false;
  const period = Number(g.period || 1);
  const diff = Math.abs(Number(g.awayScore || 0) - Number(g.homeScore || 0));
  return period >= 4 && diff <= 8;
}

async function fetchLiveScoreboardFeed(params = '') {
  try {
    const r = await fetch(`/api/live-scoreboard${params ? `?${params}` : ''}`);
    if (r.ok) {
      const data = await r.json();
      if (Array.isArray(data.games)) return data.games;
    }
  } catch {
    // fallback empty
  }
  return [];
}

async function fetchGameSummaryJson(league, eventId) {
  try {
    const r = await fetch(
      `/api/football-hub/game?league=${encodeURIComponent(league || 'nfl')}&eventId=${encodeURIComponent(eventId)}`
    );
    if (r.ok) return await r.json();
  } catch {
    // fallback null
  }
  return null;
}

async function fetchStandingsJson() {
  try {
    const r = await fetch('/api/football-hub?section=all');
    if (r.ok) {
      const data = await r.json();
      if (Array.isArray(data?.nflStandings)) return data.nflStandings;
    }
  } catch {
    // fallback empty
  }
  return [];
}

// ============================================================================
// INLINE LIVE HUB STRIP: RED-ZONE & 4Q ONE-SCORE THRILLERS + DVR SHIELD BAR
// ============================================================================

export function renderInlineRedZoneAndThrillerBannerHtml(games = []) {
  const dvrOn = isDvrSpoilerShieldEnabled();
  const rzGames = (games || []).filter((g) => g && g.state === 'in' && g.isRedZone);
  const thrillers = (games || []).filter((g) => isFourthQuarterOneScoreThriller(g));
  const alertMap = new Map();
  [...rzGames, ...thrillers].forEach((g) => {
    alertMap.set(`${g.league}:${g.eventId}`, g);
  });
  const hotList = [...alertMap.values()];

  return `
    <div class="panel-card" style="padding:10px 12px;margin-bottom:10px;background:linear-gradient(135deg,rgba(38,14,22,0.88),rgba(12,19,30,0.95));border:1px solid ${
      hotList.length > 0 ? 'rgba(255,59,78,0.48)' : 'rgba(255,255,255,0.1)'
    };display:flex;flex-direction:column;gap:8px;">
      <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
        <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
          <span style="padding:3px 9px;border-radius:999px;background:${
            hotList.length > 0 ? '#ff3b4e' : 'rgba(252,201,52,0.16)'
          };color:${hotList.length > 0 ? '#fff' : '#fcc934'};font-size:0.71rem;font-weight:900;letter-spacing:0.06em;">
            ${
              hotList.length > 0
                ? `LIVE ALERT • ${rzGames.length} RED ZONE • ${thrillers.length} 4Q THRILLER`
                : 'RED-ZONE & 4Q THRILLER RADAR'
            }
          </span>
          <span style="font-size:0.78rem;color:#cbd5e1;">
            ${
              hotList.length > 0
                ? 'Tap any high-leverage game below for live Box Score or 1-tap Scorekeeper load'
                : 'Auto-highlights any NFL or NCAA game entering the Red Zone or a 1-score 4th Quarter'
            }
          </span>
        </div>
        <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;">
          <button type="button" id="btn-inline-ncaa-confs" class="live-filter-chip" style="border-color:rgba(96,165,250,0.45);color:#93c5fd;">
            NCAA Conferences
          </button>
          <button type="button" id="btn-inline-nfl-clinch" class="live-filter-chip" style="border-color:rgba(252,201,52,0.45);color:#fcc934;">
            NFL Clinch &amp; Seeds
          </button>
          <button type="button" id="btn-inline-dvr-shield" class="live-filter-chip ${dvrOn ? 'active' : ''}" style="${
            dvrOn ? 'background:#fcc934;color:#10161e;font-weight:900;' : ''
          }">
            ${dvrOn ? 'DVR Spoiler Shield: ON' : 'DVR Spoiler Shield: OFF'}
          </button>
        </div>
      </div>
      ${
        hotList.length > 0
          ? `<div style="display:flex;gap:7px;overflow-x:auto;padding-bottom:2px;">
              ${hotList
                .map((g) => {
                  const revealed = isGameScoreRevealed(g.eventId);
                  const scoreTxt = revealed ? `${g.awayScore}-${g.homeScore}` : '•• - ••';
                  const tag = g.isRedZone && isFourthQuarterOneScoreThriller(g)
                    ? 'RZ + 4Q'
                    : g.isRedZone
                    ? 'RED ZONE'
                    : '4Q 1-SCORE';
                  return `<button type="button" data-hot-box-ev="${esc(g.eventId)}" data-hot-box-lg="${esc(
                    g.league
                  )}" style="padding:6px 11px;border-radius:999px;background:rgba(255,59,78,0.18);border:1px solid rgba(255,92,108,0.55);color:#fff;font-size:0.78rem;font-weight:800;white-space:nowrap;cursor:pointer;">
                    <span style="color:#fcc934;margin-right:4px;">[${tag}]</span> ${esc(g.awayAbbrev)} ${esc(
                    scoreTxt
                  )} ${esc(g.homeAbbrev)} <span style="color:#94a3b8;margin-left:4px;">${esc(
                    g.statusDetail || ''
                  )}</span>
                  </button>`;
                })
                .join('')}
            </div>`
          : ''
      }
    </div>
  `;
}

// ============================================================================
// 1. LIVE RED-ZONE & 4Q ONE-SCORE THRILLER ALERT MODAL
// ============================================================================

export async function openRedZoneAndThrillerCenterModal(openModal, opts = {}) {
  openModal(
    'Live Red-Zone & 4Q One-Score Alert Radar',
    `<div style="padding:14px;color:#94a3b8;font-size:0.86rem;">Scanning live NFL &amp; NCAA games for Red-Zone drives and 4th-Quarter one-score thrillers...</div>`
  );
  const games = await fetchLiveScoreboardFeed('');

  const render = () => {
    const liveIn = games.filter((g) => g.state === 'in');
    const hot = liveIn.filter((g) => g.isRedZone || isFourthQuarterOneScoreThriller(g));
    const dvrOn = isDvrSpoilerShieldEnabled();

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:12px 14px;border-radius:14px;background:linear-gradient(135deg,rgba(56,16,24,0.92),rgba(12,18,28,0.96));border:1px solid rgba(255,92,108,0.45);display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
          <div>
            <div style="font-size:0.72rem;font-weight:900;letter-spacing:0.08em;color:#ff5c6c;text-transform:uppercase;">Ad-Free Live High-Leverage Scanner</div>
            <div style="font-size:1.02rem;font-weight:900;color:#fff;margin-top:2px;">${hot.length} High-Alert Games • ${liveIn.length} Live On Turf</div>
          </div>
          <button id="v85-rz-dvr-btn" type="button" class="secondary-btn" style="padding:6px 12px;font-size:0.76rem;">
            ${dvrOn ? 'DVR Shield: ON (Scores Hidden)' : 'DVR Shield: OFF'}
          </button>
        </div>

        ${
          hot.length === 0
            ? `<div style="padding:14px;border-radius:12px;background:rgba(15,23,34,0.8);border:1px dashed rgba(255,255,255,0.15);color:#cbd5e1;font-size:0.83rem;">
                No games are currently inside the 20-yard Red Zone or in a 4th-quarter one-score window right this second (${games.length} games on current slate).
              </div>`
            : `<div style="display:flex;flex-direction:column;gap:8px;max-height:360px;overflow-y:auto;">
                ${hot
                  .map((g) => {
                    const rev = isGameScoreRevealed(g.eventId);
                    const scoreStr = rev ? `${g.awayScore} - ${g.homeScore}` : '•• - ••';
                    const badge = g.isRedZone ? 'RED ZONE' : '4Q ONE-SCORE';
                    return `
                      <div style="padding:11px 13px;border-radius:12px;background:rgba(14,21,32,0.94);border:1px solid rgba(255,92,108,0.5);display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;">
                        <div>
                          <div style="font-size:0.72rem;font-weight:900;color:#ff5c6c;">${badge} • ${esc(
                      g.league.toUpperCase()
                    )} • ${esc(g.statusDetail || '')}</div>
                          <div style="font-size:0.95rem;font-weight:900;color:#fff;margin-top:2px;">
                            ${esc(g.awayName)} <span style="color:#fcc934;">${esc(scoreStr)}</span> ${esc(g.homeName)}
                          </div>
                          ${
                            rev && g.possessionText
                              ? `<div style="font-size:0.76rem;color:#94a3b8;margin-top:2px;">Down ${g.down} &amp; ${
                                  g.yardsToGo
                                } @ ${esc(g.possessionText)}</div>`
                              : ''
                          }
                        </div>
                        <div style="display:flex;gap:6px;flex-wrap:wrap;">
                          ${
                            dvrOn
                              ? `<button type="button" data-v85-rev="${esc(
                                  g.eventId
                                )}" class="secondary-btn" style="padding:6px 10px;font-size:0.75rem;">${
                                  rev ? 'Hide' : 'Reveal'
                                }</button>`
                              : ''
                          }
                          <button type="button" data-v85-open-box="${esc(g.eventId)}" data-v85-lg="${esc(
                      g.league
                    )}" class="secondary-btn" style="padding:6px 10px;font-size:0.75rem;">Box Score</button>
                          <button type="button" data-v85-load-sk="${esc(g.eventId)}" data-v85-lg="${esc(
                      g.league
                    )}" class="primary-btn" style="padding:6px 10px;font-size:0.75rem;">Load to Scorekeeper</button>
                        </div>
                      </div>`;
                  })
                  .join('')}
              </div>`
        }
      </div>
    `;

    openModal('Live Red-Zone & 4Q One-Score Alert Radar', html);

    document.getElementById('v85-rz-dvr-btn')?.addEventListener('click', () => {
      toggleDvrSpoilerShield();
      if (typeof opts.onDvrChanged === 'function') opts.onDvrChanged();
      render();
    });
    document.querySelectorAll('[data-v85-rev]').forEach((b) => {
      b.addEventListener('click', () => {
        toggleGameScoreRevealed(b.getAttribute('data-v85-rev'));
        if (typeof opts.onDvrChanged === 'function') opts.onDvrChanged();
        render();
      });
    });
    document.querySelectorAll('[data-v85-open-box]').forEach((b) => {
      b.addEventListener('click', () => {
        const match = games.find(
          (x) => x.eventId === b.getAttribute('data-v85-open-box') && x.league === b.getAttribute('data-v85-lg')
        );
        if (match) openLiveBoxScoreDrawerModal(match, games, openModal, opts);
      });
    });
    document.querySelectorAll('[data-v85-load-sk]').forEach((b) => {
      b.addEventListener('click', () => {
        const match = games.find(
          (x) => x.eventId === b.getAttribute('data-v85-load-sk') && x.league === b.getAttribute('data-v85-lg')
        );
        if (match && typeof opts.onLoadMatchup === 'function') {
          opts.onLoadMatchup(match, true);
        }
      });
    });
  };

  render();
}

// ============================================================================
// 2. FULL LIVE GAME BOX-SCORE & SCORING-SUMMARY DRAWER
// ============================================================================

export async function openLiveBoxScoreDrawerModal(initialGame, slateGames, openModal, opts = {}) {
  let list = Array.isArray(slateGames) && slateGames.length > 0 ? slateGames : await fetchLiveScoreboardFeed('');
  let selected = initialGame || list[0] || null;

  const loadAndRender = async (g) => {
    selected = g;
    if (!selected) {
      openModal(
        'Live Game Box-Score & Scoring Drawer',
        `<div style="padding:14px;color:#94a3b8;">No active games found on the current slate.</div>`
      );
      return;
    }

    openModal(
      `Box Score • ${selected.awayAbbrev} @ ${selected.homeAbbrev}`,
      `<div style="padding:14px;color:#94a3b8;">Loading live ESPN box score &amp; scoring summary for ${esc(
        selected.awayName
      )} vs ${esc(selected.homeName)}...</div>`
    );

    const summary = await fetchGameSummaryJson(selected.league, selected.eventId);
    const revealed = isGameScoreRevealed(selected.eventId);
    const awayLines = selected.awayLinescores || [];
    const homeLines = selected.homeLinescores || [];
    const maxQ = Math.max(4, awayLines.length, homeLines.length);
    const teamStats = Array.isArray(summary?.teamStats) ? summary.teamStats : [];
    const scoringPlays = Array.isArray(summary?.scoringPlays) ? summary.scoringPlays : [];
    const leaders = Array.isArray(summary?.leaders) ? summary.leaders : selected.leaders || [];

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
          <select id="v85-box-picker" style="flex:1;min-width:200px;padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);">
            ${list
              .slice(0, 60)
              .map(
                (item) =>
                  `<option value="${esc(item.league)}::${esc(item.eventId)}" ${
                    item.eventId === selected.eventId ? 'selected' : ''
                  }>[${esc(item.league.toUpperCase())}] ${esc(item.awayName)} @ ${esc(item.homeName)} (${esc(
                    item.statusDetail || item.state
                  )})</option>`
              )
              .join('')}
          </select>
          <button id="v85-box-load-sk" type="button" class="primary-btn" style="padding:8px 12px;font-size:0.78rem;">Load Into Scorekeeper</button>
        </div>

        ${
          !revealed
            ? `<div style="padding:18px;border-radius:14px;background:rgba(15,23,34,0.92);border:1px solid rgba(252,201,52,0.45);text-align:center;">
                <div style="font-size:0.95rem;font-weight:900;color:#fcc934;">DVR Spoiler Shield Active (•• - ••)</div>
                <p style="font-size:0.8rem;color:#cbd5e1;margin:6px 0 12px;">Scores, linescores, and scoring plays are masked for late watching.</p>
                <button id="v85-box-reveal" type="button" class="primary-btn" style="padding:8px 16px;">Reveal This Game's Box Score</button>
              </div>`
            : `
              <div style="padding:12px;border-radius:12px;background:rgba(12,18,28,0.94);border:1px solid rgba(255,255,255,0.12);overflow-x:auto;">
                <div style="font-size:0.73rem;font-weight:900;color:#fcc934;margin-bottom:6px;text-transform:uppercase;">
                  ${esc(selected.statusDetail || selected.state)} ${selected.venue ? `• ${esc(selected.venue)}` : ''} ${
                selected.broadcast ? `• TV: ${esc(selected.broadcast)}` : ''
              }
                </div>
                <table style="width:100%;border-collapse:collapse;font-size:0.82rem;font-variant-numeric:tabular-nums;">
                  <thead>
                    <tr style="border-bottom:1px solid rgba(255,255,255,0.14);color:#94a3b8;text-align:right;">
                      <th style="text-align:left;padding:5px;">TEAM</th>
                      ${Array.from({ length: maxQ }, (_, i) => `<th style="padding:5px;">${i < 4 ? `Q${i + 1}` : `OT${i - 3}`}</th>`).join('')}
                      <th style="padding:5px;color:#fcc934;">TOT</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr style="border-bottom:1px solid rgba(255,255,255,0.06);text-align:right;">
                      <td style="text-align:left;padding:6px 5px;font-weight:900;color:#fff;">${esc(selected.awayName)} ${
                selected.awayRecord ? `<span style="color:#94a3b8;font-weight:600;">(${esc(selected.awayRecord)})</span>` : ''
              }</td>
                      ${Array.from(
                        { length: maxQ },
                        (_, i) => `<td style="padding:6px 5px;color:#cbd5e1;">${awayLines[i] ?? '—'}</td>`
                      ).join('')}
                      <td style="padding:6px 5px;font-weight:900;color:#fcc934;font-size:0.95rem;">${
                        selected.state === 'pre' ? '—' : selected.awayScore
                      }</td>
                    </tr>
                    <tr style="text-align:right;">
                      <td style="text-align:left;padding:6px 5px;font-weight:900;color:#fff;">${esc(selected.homeName)} ${
                selected.homeRecord ? `<span style="color:#94a3b8;font-weight:600;">(${esc(selected.homeRecord)})</span>` : ''
              }</td>
                      ${Array.from(
                        { length: maxQ },
                        (_, i) => `<td style="padding:6px 5px;color:#cbd5e1;">${homeLines[i] ?? '—'}</td>`
                      ).join('')}
                      <td style="padding:6px 5px;font-weight:900;color:#fcc934;font-size:0.95rem;">${
                        selected.state === 'pre' ? '—' : selected.homeScore
                      }</td>
                    </tr>
                  </tbody>
                </table>
              </div>

              <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(240px,1fr));gap:10px;">
                <div style="padding:10px 12px;border-radius:12px;background:rgba(12,19,29,0.88);border:1px solid rgba(255,255,255,0.09);max-height:240px;overflow-y:auto;">
                  <div style="font-size:0.75rem;font-weight:900;color:#50e39a;text-transform:uppercase;margin-bottom:6px;">Scoring Summary (${
                    scoringPlays.length
                  })</div>
                  ${
                    scoringPlays.length === 0
                      ? `<div style="font-size:0.79rem;color:#94a3b8;">No scoring plays recorded yet.</div>`
                      : scoringPlays
                          .map(
                            (sp) => `
                          <div style="padding:6px 0;border-bottom:1px solid rgba(255,255,255,0.06);font-size:0.77rem;">
                            <div style="display:flex;justify-content:space-between;color:#fcc934;font-weight:800;">
                              <span>${esc(sp.teamAbbrev || '')} • Q${esc(sp.period || '')} ${esc(sp.clock || '')}</span>
                              <span>${esc(sp.awayScore ?? '')}-${esc(sp.homeScore ?? '')}</span>
                            </div>
                            <div style="color:#e2e8f0;margin-top:2px;">${esc(sp.text || '')}</div>
                          </div>`
                          )
                          .join('')
                  }
                </div>

                <div style="padding:10px 12px;border-radius:12px;background:rgba(12,19,29,0.88);border:1px solid rgba(255,255,255,0.09);max-height:240px;overflow-y:auto;">
                  <div style="font-size:0.75rem;font-weight:900;color:#38bdf8;text-transform:uppercase;margin-bottom:6px;">Team Box Stats</div>
                  ${
                    teamStats.length === 0
                      ? `<div style="font-size:0.79rem;color:#94a3b8;">Team box statistics appear once kickoff begins.</div>`
                      : teamStats
                          .map(
                            (st) => `
                          <div style="display:flex;justify-content:space-between;padding:5px 0;border-bottom:1px solid rgba(255,255,255,0.06);font-size:0.78rem;">
                            <strong style="color:#fff;">${esc(st.awayValue ?? '—')}</strong>
                            <span style="color:#94a3b8;">${esc(st.label || '')}</span>
                            <strong style="color:#fff;">${esc(st.homeValue ?? '—')}</strong>
                          </div>`
                          )
                          .join('')
                  }
                </div>
              </div>

              ${
                leaders.length > 0
                  ? `<div style="padding:10px 12px;border-radius:12px;background:rgba(12,19,29,0.88);border:1px solid rgba(255,255,255,0.09);">
                      <div style="font-size:0.75rem;font-weight:900;color:#fcc934;text-transform:uppercase;margin-bottom:6px;">Game Leaders</div>
                      <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(190px,1fr));gap:8px;">
                        ${leaders
                          .slice(0, 6)
                          .map(
                            (ld) => `
                            <div style="padding:7px 9px;border-radius:9px;background:#0a111a;font-size:0.77rem;">
                              <div style="color:#94a3b8;font-weight:800;">${esc(ld.category || ld.teamAbbrev || 'Leader')}</div>
                              <div style="color:#fff;font-weight:900;">${esc(ld.name || '')}</div>
                              <div style="color:#50e39a;">${esc(ld.displayValue || '')}</div>
                            </div>`
                          )
                          .join('')}
                      </div>
                    </div>`
                  : ''
              }
            `
        }
      </div>
    `;

    openModal(`Box Score • ${selected.awayAbbrev} @ ${selected.homeAbbrev}`, html);

    document.getElementById('v85-box-picker')?.addEventListener('change', (e) => {
      const [lg, evId] = String(e.target.value || '').split('::');
      const next = list.find((x) => x.league === lg && x.eventId === evId);
      if (next) loadAndRender(next);
    });
    document.getElementById('v85-box-reveal')?.addEventListener('click', () => {
      toggleGameScoreRevealed(selected.eventId);
      if (typeof opts.onDvrChanged === 'function') opts.onDvrChanged();
      loadAndRender(selected);
    });
    document.getElementById('v85-box-load-sk')?.addEventListener('click', () => {
      if (typeof opts.onLoadMatchup === 'function') {
        opts.onLoadMatchup(selected, true);
      }
    });
  };

  await loadAndRender(selected);
}

// ============================================================================
// 3. SEPARATED NCAA CONFERENCE FILTER TABS (Big Ten, SEC, ACC, Big 12, FCS, D2/D3)
// ============================================================================

export async function openNcaaConferenceScoreboardModal(openModal, opts = {}) {
  let activeConf = NCAA_CONFERENCE_TABS[0];
  let games = [];
  let loading = true;

  const fetchConf = async (conf) => {
    activeConf = conf;
    loading = true;
    render();
    games = await fetchLiveScoreboardFeed(`league=college-football&groups=${encodeURIComponent(conf.groups)}`);
    loading = false;
    render();
  };

  const render = () => {
    const dvrOn = isDvrSpoilerShieldEnabled();
    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:flex;gap:6px;flex-wrap:wrap;">
          ${NCAA_CONFERENCE_TABS.map(
            (c) => `<button type="button" data-v85-conf="${esc(c.key)}" style="padding:6px 12px;border-radius:999px;font-size:0.77rem;font-weight:800;cursor:pointer;background:${
              activeConf.key === c.key ? '#fcc934' : '#111a27'
            };color:${activeConf.key === c.key ? '#10161e' : '#e2e8f0'};border:1px solid rgba(255,255,255,0.14);">${esc(
              c.label
            )}</button>`
          ).join('')}
        </div>

        <div style="padding:10px 12px;border-radius:12px;background:rgba(15,23,34,0.9);border:1px solid rgba(96,165,250,0.35);display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div>
            <div style="font-size:0.72rem;font-weight:900;color:#60a5fa;text-transform:uppercase;">Separated Collegiate Conference Slate</div>
            <div style="font-size:0.96rem;font-weight:900;color:#fff;">${esc(activeConf.sub)} (${
      loading ? '...' : games.length
    } Games)</div>
          </div>
          <span style="font-size:0.75rem;color:#94a3b8;">${dvrOn ? 'DVR Shield ON' : 'Live Scores'}</span>
        </div>

        <div style="display:flex;flex-direction:column;gap:7px;max-height:340px;overflow-y:auto;">
          ${
            loading
              ? `<div style="padding:14px;color:#94a3b8;font-size:0.83rem;">Loading ${esc(activeConf.label)} scoreboard...</div>`
              : games.length === 0
              ? `<div style="padding:14px;border-radius:11px;background:rgba(12,18,28,0.8);color:#94a3b8;font-size:0.82rem;">No ${esc(
                  activeConf.label
                )} games scheduled on the current active week/day window.</div>`
              : games
                  .map((g) => {
                    const rev = isGameScoreRevealed(g.eventId);
                    const score =
                      g.state === 'pre'
                        ? 'vs'
                        : rev
                        ? `${g.awayScore} - ${g.homeScore}`
                        : '•• - ••';
                    return `
                      <div style="padding:10px 12px;border-radius:11px;background:rgba(12,18,28,0.92);border:1px solid rgba(255,255,255,0.1);display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
                        <div>
                          <div style="font-size:0.72rem;color:#60a5fa;font-weight:800;">${esc(g.statusDetail || g.state)} ${
                      g.broadcast ? `• ${esc(g.broadcast)}` : ''
                    }</div>
                          <div style="font-size:0.9rem;font-weight:900;color:#fff;margin-top:2px;">
                            ${g.awayRank > 0 ? `#${g.awayRank} ` : ''}${esc(g.awayName)} <span style="color:#fcc934;">${esc(
                      score
                    )}</span> ${g.homeRank > 0 ? `#${g.homeRank} ` : ''}${esc(g.homeName)}
                          </div>
                        </div>
                        <div style="display:flex;gap:6px;">
                          <button type="button" data-v85-conf-box="${esc(g.eventId)}" class="secondary-btn" style="padding:5px 10px;font-size:0.74rem;">Box Score</button>
                          <button type="button" data-v85-conf-sk="${esc(g.eventId)}" class="primary-btn" style="padding:5px 10px;font-size:0.74rem;">Scorekeeper</button>
                        </div>
                      </div>`;
                  })
                  .join('')
          }
        </div>
      </div>
    `;

    openModal('NCAA Conference Scoreboards', html);

    document.querySelectorAll('[data-v85-conf]').forEach((b) => {
      b.addEventListener('click', () => {
        const next = NCAA_CONFERENCE_TABS.find((x) => x.key === b.getAttribute('data-v85-conf'));
        if (next) fetchConf(next);
      });
    });
    document.querySelectorAll('[data-v85-conf-box]').forEach((b) => {
      b.addEventListener('click', () => {
        const g = games.find((x) => x.eventId === b.getAttribute('data-v85-conf-box'));
        if (g) openLiveBoxScoreDrawerModal(g, games, openModal, opts);
      });
    });
    document.querySelectorAll('[data-v85-conf-sk]').forEach((b) => {
      b.addEventListener('click', () => {
        const g = games.find((x) => x.eventId === b.getAttribute('data-v85-conf-sk'));
        if (g && typeof opts.onLoadMatchup === 'function') opts.onLoadMatchup(g, false);
      });
    });
  };

  await fetchConf(activeConf);
}

// ============================================================================
// 4. NFL PLAYOFF CLINCHING & MAGIC-NUMBER TRACKER
// ============================================================================

export async function openNflClinchingTrackerModal(openModal) {
  openModal(
    'NFL Playoff Clinching & Magic-Number Tracker',
    `<div style="padding:14px;color:#94a3b8;">Loading live AFC &amp; NFC playoff standings...</div>`
  );
  const standings = await fetchStandingsJson();
  let activeConf = 'AFC';

  const render = () => {
    const confBlock =
      standings.find((c) => String(c.conference || c.name || '').toUpperCase().includes(activeConf)) || standings[0];
    const teams = Array.isArray(confBlock?.teams) ? confBlock.teams.slice() : [];
    teams.sort((a, b) => {
      const sa = Number(a.seed || 99) || 99;
      const sb = Number(b.seed || 99) || 99;
      if (sa !== sb) return sa - sb;
      return Number(b.winPctNum || 0) - Number(a.winPctNum || 0);
    });

    const seed7 = teams[6] || null;
    const seed7Wins = seed7 ? Number(seed7.wins || 0) + 0.5 * Number(seed7.ties || 0) : 0;

    const describeStatus = (t, idx) => {
      const cl = String(t.clincher || '').toLowerCase();
      if (cl.includes('*') || cl.includes('z')) return { label: 'CLINCHED #1 BYE', color: '#50e39a' };
      if (cl.includes('y')) return { label: 'CLINCHED DIVISION', color: '#50e39a' };
      if (cl.includes('x')) return { label: 'CLINCHED PLAYOFFS', color: '#50e39a' };
      if (cl.includes('e')) return { label: 'ELIMINATED', color: '#ff5c6c' };
      const w = Number(t.wins || 0) + 0.5 * Number(t.ties || 0);
      const gp = Number(t.wins || 0) + Number(t.losses || 0) + Number(t.ties || 0);
      const rem = Math.max(0, 17 - gp);
      if (idx === 0) return { label: `#1 BYE PACE (${rem}G left)`, color: '#fcc934' };
      if (idx < 7) {
        const cushion = (w - seed7Wins).toFixed(1).replace(/\.0$/, '');
        return { label: `IN FIELD (+${cushion}G vs #7 cutline • ${rem}G left)`, color: '#38bdf8' };
      }
      const gb = Math.max(0, seed7Wins - w).toFixed(1).replace(/\.0$/, '');
      return { label: `IN THE HUNT (${gb}G back of #7 • ${rem}G left)`, color: '#fcc934' };
    };

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
          <div style="display:flex;gap:6px;">
            ${['AFC', 'NFC']
              .map(
                (c) => `<button type="button" data-v85-nfl-c="${c}" style="padding:7px 16px;border-radius:999px;font-weight:900;font-size:0.8rem;cursor:pointer;background:${
                  activeConf === c ? '#fcc934' : '#121b27'
                };color:${activeConf === c ? '#10161e' : '#fff'};border:1px solid rgba(255,255,255,0.14);">${c} Playoff Picture</button>`
              )
              .join('')}
          </div>
          <span style="font-size:0.74rem;color:#94a3b8;">Top 7 Make Postseason • Seed #1 Bye</span>
        </div>

        <div style="display:flex;flex-direction:column;gap:6px;max-height:370px;overflow-y:auto;">
          ${
            teams.length === 0
              ? `<div style="padding:14px;color:#94a3b8;">Live NFL standings feed is currently offline.</div>`
              : teams
                  .map((t, idx) => {
                    const st = describeStatus(t, idx);
                    const cutlineDivider =
                      idx === 7
                        ? `<div style="padding:4px 10px;border-radius:6px;background:rgba(255,92,108,0.16);color:#ff5c6c;font-size:0.72rem;font-weight:900;text-align:center;letter-spacing:0.08em;">▲ PLAYOFF CUTLINE (SEEDS 1–7) • ▼ BUBBLE / IN THE HUNT</div>`
                        : '';
                    return `
                      ${cutlineDivider}
                      <div style="padding:8px 11px;border-radius:10px;background:rgba(12,18,28,0.92);border:1px solid ${
                        idx < 7 ? 'rgba(80,227,154,0.28)' : 'rgba(255,255,255,0.08)'
                      };display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
                        <div style="display:flex;align-items:center;gap:8px;">
                          <span style="min-width:26px;text-align:center;font-weight:900;color:${
                            idx === 0 ? '#fcc934' : idx < 7 ? '#50e39a' : '#94a3b8'
                          };">#${idx + 1}</span>
                          ${t.logo ? `<img src="${esc(t.logo)}" alt="" style="width:22px;height:22px;object-fit:contain;" />` : ''}
                          <div>
                            <div style="font-weight:900;color:#fff;font-size:0.86rem;">${esc(t.name || t.abbrev)} <span style="color:#94a3b8;font-weight:700;">(${esc(
                      t.record || `${t.wins}-${t.losses}`
                    )})</span></div>
                            <div style="font-size:0.72rem;font-weight:800;color:${st.color};">${esc(st.label)}</div>
                          </div>
                        </div>
                        <div style="font-size:0.75rem;color:#cbd5e1;font-variant-numeric:tabular-nums;">
                          Diff: <strong>${Number(t.diff || 0) > 0 ? `+${t.diff}` : t.diff ?? 0}</strong>
                        </div>
                      </div>`;
                  })
                  .join('')
          }
        </div>
      </div>
    `;

    openModal('NFL Playoff Clinching & Magic-Number Tracker', html);

    document.querySelectorAll('[data-v85-nfl-c]').forEach((b) => {
      b.addEventListener('click', () => {
        activeConf = b.getAttribute('data-v85-nfl-c') || 'AFC';
        render();
      });
    });
  };

  render();
}

// ============================================================================
// 5. HEAD-TO-HEAD MATCHUP PREVIEW CARD
// ============================================================================

export async function openHeadToHeadMatchupPreviewModal(openModal, opts = {}) {
  openModal('Head-to-Head Matchup Preview Card', `<div style="padding:14px;color:#94a3b8;">Loading live slate matchups...</div>`);
  const games = await fetchLiveScoreboardFeed('');
  let selected = games[0] || null;

  const render = () => {
    if (!selected) {
      openModal(
        'Head-to-Head Matchup Preview Card',
        `<div style="padding:14px;color:#94a3b8;">No scheduled matchups available right now.</div>`
      );
      return;
    }
    const rev = isGameScoreRevealed(selected.eventId);
    const scoreDisplay =
      selected.state === 'pre'
        ? 'PRE-GAME PREVIEW'
        : rev
        ? `${selected.awayScore} - ${selected.homeScore} (${selected.statusDetail || selected.state})`
        : `•• - •• (${selected.statusDetail || 'DVR Masked'})`;

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <select id="v85-prev-pick" style="padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);">
          ${games
            .slice(0, 65)
            .map(
              (g) =>
                `<option value="${esc(g.league)}::${esc(g.eventId)}" ${
                  g.eventId === selected.eventId ? 'selected' : ''
                }>[${esc(g.league.toUpperCase())}] ${esc(g.awayName)} @ ${esc(g.homeName)}</option>`
            )
            .join('')}
        </select>

        <div style="padding:14px;border-radius:14px;background:linear-gradient(135deg,rgba(18,28,44,0.95),rgba(10,16,26,0.98));border:1px solid rgba(252,201,52,0.38);">
          <div style="text-align:center;font-size:0.73rem;font-weight:900;color:#fcc934;letter-spacing:0.08em;text-transform:uppercase;">
            ${esc(selected.eventHeadline || (selected.league === 'nfl' ? 'NFL Matchup Preview' : 'NCAA Matchup Preview'))}
          </div>
          <div style="display:grid;grid-template-columns:1fr auto 1fr;align-items:center;gap:10px;margin-top:10px;">
            <div style="text-align:center;">
              ${selected.awayLogo ? `<img src="${esc(selected.awayLogo)}" alt="" style="width:48px;height:48px;object-fit:contain;" />` : ''}
              <div style="font-size:0.98rem;font-weight:900;color:#fff;margin-top:4px;">${
                selected.awayRank > 0 ? `#${selected.awayRank} ` : ''
              }${esc(selected.awayName)}</div>
              <div style="font-size:0.76rem;color:#94a3b8;">Record: ${esc(selected.awayRecord || '—')}</div>
            </div>
            <div style="text-align:center;padding:6px 12px;border-radius:10px;background:#090f17;border:1px solid rgba(255,255,255,0.12);">
              <div style="font-size:0.86rem;font-weight:900;color:#fcc934;">${esc(scoreDisplay)}</div>
              ${selected.broadcast ? `<div style="font-size:0.72rem;color:#38bdf8;margin-top:2px;">TV: ${esc(selected.broadcast)}</div>` : ''}
            </div>
            <div style="text-align:center;">
              ${selected.homeLogo ? `<img src="${esc(selected.homeLogo)}" alt="" style="width:48px;height:48px;object-fit:contain;" />` : ''}
              <div style="font-size:0.98rem;font-weight:900;color:#fff;margin-top:4px;">${
                selected.homeRank > 0 ? `#${selected.homeRank} ` : ''
              }${esc(selected.homeName)}</div>
              <div style="font-size:0.76rem;color:#94a3b8;">Record: ${esc(selected.homeRecord || '—')}</div>
            </div>
          </div>

          <div style="margin-top:12px;padding-top:10px;border-top:1px solid rgba(255,255,255,0.1);display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:8px;font-size:0.77rem;color:#cbd5e1;">
            <div><strong style="color:#94a3b8;">Venue:</strong> ${esc(selected.venue || 'TBD')}</div>
            <div><strong style="color:#94a3b8;">Environment:</strong> ${
              selected.venueIndoor ? 'Indoor / Climate Dome' : 'Outdoor Stadium'
            } ${selected.venueCity ? `(${esc(selected.venueCity)})` : ''}</div>
            ${selected.oddsDetails ? `<div><strong style="color:#94a3b8;">Line:</strong> ${esc(selected.oddsDetails)}</div>` : ''}
            ${selected.overUnder ? `<div><strong style="color:#94a3b8;">O/U:</strong> ${esc(selected.overUnder)}</div>` : ''}
          </div>
        </div>

        <div style="display:flex;justify-content:flex-end;gap:8px;flex-wrap:wrap;">
          <button id="v85-prev-copy" type="button" class="secondary-btn" style="padding:7px 12px;font-size:0.78rem;">Copy Matchup Card</button>
          <button id="v85-prev-box" type="button" class="secondary-btn" style="padding:7px 12px;font-size:0.78rem;">Open Box Score</button>
          <button id="v85-prev-load" type="button" class="primary-btn" style="padding:7px 14px;font-size:0.78rem;">Load Into Scorekeeper</button>
        </div>
      </div>
    `;

    openModal('Head-to-Head Matchup Preview Card', html);

    document.getElementById('v85-prev-pick')?.addEventListener('change', (e) => {
      const [lg, id] = String(e.target.value || '').split('::');
      const next = games.find((x) => x.league === lg && x.eventId === id);
      if (next) {
        selected = next;
        render();
      }
    });
    document.getElementById('v85-prev-copy')?.addEventListener('click', () => {
      const txt = `${selected.awayName} (${selected.awayRecord || '—'}) @ ${selected.homeName} (${
        selected.homeRecord || '—'
      }) • ${selected.statusDetail || ''} ${selected.broadcast ? `• TV: ${selected.broadcast}` : ''} ${
        selected.venue ? `• ${selected.venue}` : ''
      }`;
      navigator.clipboard?.writeText(txt).then(() => {
        if (typeof opts.onNotify === 'function') opts.onNotify('Copied Matchup Preview to clipboard');
      });
    });
    document.getElementById('v85-prev-box')?.addEventListener('click', () => {
      openLiveBoxScoreDrawerModal(selected, games, openModal, opts);
    });
    document.getElementById('v85-prev-load')?.addEventListener('click', () => {
      if (typeof opts.onLoadMatchup === 'function') opts.onLoadMatchup(selected, false);
    });
  };

  render();
}

// ============================================================================
// 6. ZERO-SPOILER DVR LATE-WATCH TOGGLE MODAL
// ============================================================================

export function openDvrSpoilerShieldModal(openModal, opts = {}) {
  const render = () => {
    const on = isDvrSpoilerShieldEnabled();
    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:14px;border-radius:14px;background:rgba(15,23,34,0.95);border:1px solid ${
          on ? 'rgba(252,201,52,0.55)' : 'rgba(255,255,255,0.12)'
        };">
          <div style="font-size:0.73rem;font-weight:900;color:#fcc934;letter-spacing:0.08em;text-transform:uppercase;">Zero-Spoiler Late-Watch Protection</div>
          <div style="font-size:1.05rem;font-weight:900;color:${on ? '#50e39a' : '#fff'};margin-top:3px;">
            DVR Spoiler Shield is currently ${on ? 'ON (Scores Masked •• - ••)' : 'OFF (Live Scores Visible)'}
          </div>
          <p style="font-size:0.81rem;color:#cbd5e1;margin:8px 0 0;">
            Recording an NFL or College game while coaching or attending your kid’s youth game? Turn DVR Spoiler Shield ON to mask all live and final scores across the Live Hub, Red-Zone Ticker, and Box-Score Drawer until you explicitly tap <strong>Reveal</strong> on an individual game.
          </p>
        </div>

        <button id="v85-dvr-toggle-main" type="button" class="primary-btn" style="padding:11px 16px;font-weight:900;">
          ${on ? 'Turn DVR Spoiler Shield OFF (Show All Scores)' : 'Turn DVR Spoiler Shield ON (Mask All Scores)'}
        </button>
      </div>
    `;
    openModal('Zero-Spoiler DVR Late-Watch Mode', html);

    document.getElementById('v85-dvr-toggle-main')?.addEventListener('click', () => {
      const nowOn = toggleDvrSpoilerShield();
      if (typeof opts.onDvrChanged === 'function') opts.onDvrChanged();
      if (typeof opts.onNotify === 'function') {
        opts.onNotify(nowOn ? 'DVR Spoiler Shield ON — scores masked' : 'DVR Spoiler Shield OFF — scores visible');
      }
      render();
    });
  };
  render();
}

// ============================================================================
// 7. 1-TAP LOAD LIVE PRO / COLLEGE MATCHUP INTO SCOREKEEPER
// ============================================================================

export async function openLoadLiveMatchupToScorekeeperModal(openModal, opts = {}) {
  openModal(
    'Load Pro / College Matchup Into Scorekeeper',
    `<div style="padding:14px;color:#94a3b8;">Loading live NFL &amp; NCAA matchups...</div>`
  );
  const games = await fetchLiveScoreboardFeed('');

  const html = `
    <div style="display:flex;flex-direction:column;gap:12px;">
      <div style="padding:12px 14px;border-radius:14px;background:linear-gradient(135deg,rgba(19,43,33,0.88),rgba(12,18,28,0.95));border:1px solid rgba(80,227,154,0.38);">
        <div style="font-size:0.72rem;font-weight:900;color:#50e39a;letter-spacing:0.08em;text-transform:uppercase;">1-Tap Scorekeeper Setup</div>
        <div style="font-size:1.01rem;font-weight:900;color:#fff;margin-top:2px;">Load Real NFL or NCAA Matchup Into Your Scorekeeper</div>
        <div style="font-size:0.77rem;color:#cbd5e1;margin-top:4px;">
          Imports official team names, jersey/helmet hex colors, and official NFL or NCAA rulebook—either at a clean <strong>0–0 Kickoff</strong> so your family can score it live, or synced to the <strong>Live Score &amp; Quarter</strong>.
        </div>
      </div>

      <div style="display:flex;flex-direction:column;gap:7px;max-height:360px;overflow-y:auto;">
        ${
          games.length === 0
            ? `<div style="padding:14px;color:#94a3b8;">No live or upcoming games returned right now.</div>`
            : games
                .slice(0, 60)
                .map((g, idx) => {
                  const rev = isGameScoreRevealed(g.eventId);
                  const sub =
                    g.state === 'pre'
                      ? g.statusDetail || 'Upcoming'
                      : rev
                      ? `${g.awayScore}-${g.homeScore} • ${g.statusDetail || g.state}`
                      : `•• - •• • ${g.statusDetail || 'DVR Masked'}`;
                  return `
                    <div style="padding:10px 12px;border-radius:11px;background:rgba(12,18,28,0.92);border:1px solid rgba(255,255,255,0.1);display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
                      <div>
                        <div style="font-size:0.71rem;font-weight:800;color:#fcc934;">${esc(g.league.toUpperCase())} • ${esc(sub)}</div>
                        <div style="font-size:0.9rem;font-weight:900;color:#fff;margin-top:2px;">${esc(g.awayName)} @ ${esc(
                    g.homeName
                  )}</div>
                      </div>
                      <div style="display:flex;gap:6px;">
                        <button type="button" data-v85-sk-fresh="${idx}" class="secondary-btn" style="padding:6px 10px;font-size:0.74rem;">Load 0–0 Kickoff</button>
                        <button type="button" data-v85-sk-live="${idx}" class="primary-btn" style="padding:6px 10px;font-size:0.74rem;">Mirror Live</button>
                      </div>
                    </div>`;
                })
                .join('')
        }
      </div>
    </div>
  `;

  openModal('Load Pro / College Matchup Into Scorekeeper', html);

  document.querySelectorAll('[data-v85-sk-fresh]').forEach((b) => {
    b.addEventListener('click', () => {
      const g = games[Number(b.getAttribute('data-v85-sk-fresh'))];
      if (g && typeof opts.onLoadMatchup === 'function') opts.onLoadMatchup(g, false);
    });
  });
  document.querySelectorAll('[data-v85-sk-live]').forEach((b) => {
    b.addEventListener('click', () => {
      const g = games[Number(b.getAttribute('data-v85-sk-live'))];
      if (g && typeof opts.onLoadMatchup === 'function') opts.onLoadMatchup(g, true);
    });
  });
}
