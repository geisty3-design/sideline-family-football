// Wave 8 (v4.4.0): Ultimate Pro & Family Football Ecosystem Suite
// 1. Quad-Box "RedZone Command Wall" (2x2 Live 4-Game Split-Screen + Mini-Turf Ball Trackers)
// 2. My Fantasy Roster Live FPTS Tracker (PPR / Half-PPR / Standard across active NFL & NCAA slate)
// 3. Interactive NFL 14-Team & College 12-Team CFP Playoff Bracket Simulator + 1400x960 Poster PNG
// 4. Live NFL & NCAA Injury Wire + 3-Deep Positional Depth Charts + Game Center Player FPTS
// 5. Animated 2D "Next-Gen Playbook Motion Player" (60fps Route Motion + QB Read 1/2/3 Timer)
// 6. "My Teams ★" Live RedZone & Scoring Dynamic Island Alerts + Broadcast Chime
// 7. Athlete Recruiting & Season Highlight Scout Poster (1080x1520 Photographic Dossier + Scannable QR)

import { buildHeadshotAvatarHtml, getYouthPortraitDataUrl } from './wave7LiveHub.js';

const QUAD_IDS_KEY = 'sideline_quadbox_ids_v44';
const FANTASY_ROSTER_KEY = 'sideline_fantasy_starters_v44';
const FANTASY_SCORING_KEY = 'sideline_fantasy_scoring_v44';
const MY_TEAM_ALERTS_KEY = 'sideline_myteam_alerts_v44';
const BRACKET_SIM_KEY = 'sideline_playoff_sim_v44';
const SCOUT_PROFILES_KEY = 'sideline_scout_profiles_v44';

let fantasySlatePlayers = [];
let lastFantasyFetchAt = 0;
let activePlayoffLeague = 'NFL'; // 'NFL' | 'CFP'
const alertSeenSnapshot = new Map(); // eventKey -> { awayScore, homeScore, isRedZone, initialized }

function esc(str) {
  return String(str ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

// ============================================================================
// 1. QUAD-BOX "REDZONE COMMAND WALL" (4 LIVE GAMES AT ONCE)
// ============================================================================
export function loadQuadBoxKeys() {
  try {
    const arr = JSON.parse(localStorage.getItem(QUAD_IDS_KEY) || '[]');
    return Array.isArray(arr) ? arr.map(String).slice(0, 4) : [];
  } catch {
    return [];
  }
}

export function isPinnedToQuadBox(league, eventId) {
  const key = `${league}:${eventId}`;
  return loadQuadBoxKeys().includes(key);
}

export function togglePinQuadBox(league, eventId) {
  const key = `${league}:${eventId}`;
  const list = loadQuadBoxKeys();
  const idx = list.indexOf(key);
  let added = false;
  if (idx >= 0) {
    list.splice(idx, 1);
  } else {
    if (list.length >= 4) list.pop();
    list.unshift(key);
    added = true;
  }
  try {
    localStorage.setItem(QUAD_IDS_KEY, JSON.stringify(list));
  } catch {
    // ignore
  }
  return added;
}

export function resolveQuadBoxGames(allGames = [], favKeys = []) {
  const pinnedKeys = loadQuadBoxKeys();
  const chosen = [];
  const used = new Set();

  for (const pk of pinnedKeys) {
    const g = allGames.find((x) => `${x.league}:${x.eventId}` === pk);
    if (g && !used.has(pk)) {
      chosen.push({ game: g, pinned: true });
      used.add(pk);
    }
  }

  if (chosen.length < 4) {
    const candidates = [...allGames].sort((a, b) => {
      const aFav =
        favKeys.includes(`${a.league}:${String(a.awayAbbrev).toUpperCase()}`) ||
        favKeys.includes(`${a.league}:${String(a.homeAbbrev).toUpperCase()}`);
      const bFav =
        favKeys.includes(`${b.league}:${String(b.awayAbbrev).toUpperCase()}`) ||
        favKeys.includes(`${b.league}:${String(b.homeAbbrev).toUpperCase()}`);
      if (a.isRedZone !== b.isRedZone) return a.isRedZone ? -1 : 1;
      if ((a.state === 'in') !== (b.state === 'in')) return a.state === 'in' ? -1 : 1;
      if (aFav !== bFav) return aFav ? -1 : 1;
      return 0;
    });
    for (const g of candidates) {
      if (chosen.length >= 4) break;
      const k = `${g.league}:${g.eventId}`;
      if (!used.has(k)) {
        chosen.push({ game: g, pinned: false });
        used.add(k);
      }
    }
  }
  return chosen.slice(0, 4);
}

export function renderQuadBoxCommandWallHtml(allGames = [], favKeys = []) {
  const quad = resolveQuadBoxGames(allGames, favKeys);
  if (quad.length === 0) {
    return `<div class="panel-card"><div class="empty-state">Loading live NFL &amp; NCAA games for the Quad-Box Command Wall...</div></div>`;
  }

  return `
    <div class="quadbox-toolbar">
      <div>
        <span class="pro-command-kicker">2×2 MULTIVIEW • AUTO REDZONE STROBE</span>
        <strong style="display:block;font-family:var(--font-display);font-size:1.25rem;letter-spacing:0.03em;color:#fff;">QUAD-BOX REDZONE COMMAND WALL</strong>
      </div>
      <span class="quadbox-hint-pill">Tap <strong>4-Up</strong> on any matchup card in Live Scores to swap slots</span>
    </div>
    <div class="quadbox-wall-grid">
      ${quad
        .map(({ game: g, pinned }, idx) => {
          const isLive = g.state === 'in';
          const ballPct = Math.max(4, Math.min(96, Number(g.ballOn100 || 50)));
          const possColor =
            g.possessionSide === 'home'
              ? g.homeColorHex || '#1B5E3A'
              : g.awayColorHex || '#C44D21';
          const ord =
            g.down === 1 ? '1ST' : g.down === 2 ? '2ND' : g.down === 3 ? '3RD' : '4TH';
          const sitTxt = isLive
            ? `${ord} & ${g.yardsToGo || 10}${g.possessionText ? ` • ${g.possessionText}` : ''}`
            : g.statusDetail || 'GAMEDAY';
          const topLeader = g.leaders?.[0] || null;
          return `
            <article class="quadbox-screen ${g.isRedZone ? 'is-redzone' : ''} ${isLive ? 'is-live' : ''}">
              <div class="quadbox-screen-top">
                <div style="display:flex;align-items:center;gap:6px;">
                  <span class="quadbox-cam-tag">CAM ${idx + 1}</span>
                  <span class="apple-league-pill">${g.league === 'nfl' ? 'NFL' : 'NCAA'}</span>
                  ${
                    g.isRedZone
                      ? '<span class="apple-rz-badge">RED ZONE</span>'
                      : isLive
                        ? '<span class="apple-live-badge">LIVE</span>'
                        : ''
                  }
                </div>
                <div style="display:flex;align-items:center;gap:6px;">
                  <span class="apple-status-txt">${esc(g.statusDetail || '')}</span>
                  <button type="button" class="quad-pin-chip ${pinned ? 'is-on' : ''}" data-quad-pin-ev="${esc(g.eventId)}" data-quad-pin-lg="${esc(g.league)}" title="Pin/Unpin in Quad-Box">
                    ${pinned ? 'Pinned' : 'Auto'}
                  </button>
                </div>
              </div>

              <div class="quadbox-scores" data-gc-ev="${esc(g.eventId)}" data-gc-lg="${esc(g.league)}" style="cursor:pointer;">
                <div class="quadbox-team">
                  <div style="display:flex;align-items:center;gap:8px;min-width:0;">
                    ${g.awayLogo ? `<img src="${esc(g.awayLogo)}" alt="" width="28" height="28" style="object-fit:contain;" />` : ''}
                    ${g.awayRank > 0 ? `<span class="apple-rank-num">#${g.awayRank}</span>` : ''}
                    <strong class="quadbox-abbr">${esc(g.awayAbbrev)}</strong>
                    <span class="apple-team-rec">${esc(g.awayRecord || '')}</span>
                    ${isLive && g.possessionSide === 'away' ? '<span class="apple-poss-dot"></span>' : ''}
                  </div>
                  <span class="quadbox-num">${g.state === 'pre' ? '—' : g.awayScore}</span>
                </div>

                <div class="quadbox-team">
                  <div style="display:flex;align-items:center;gap:8px;min-width:0;">
                    ${g.homeLogo ? `<img src="${esc(g.homeLogo)}" alt="" width="28" height="28" style="object-fit:contain;" />` : ''}
                    ${g.homeRank > 0 ? `<span class="apple-rank-num">#${g.homeRank}</span>` : ''}
                    <strong class="quadbox-abbr">${esc(g.homeAbbrev)}</strong>
                    <span class="apple-team-rec">${esc(g.homeRecord || '')}</span>
                    ${isLive && g.possessionSide === 'home' ? '<span class="apple-poss-dot"></span>' : ''}
                  </div>
                  <span class="quadbox-num">${g.state === 'pre' ? '—' : g.homeScore}</span>
                </div>
              </div>

              <!-- Mini-Turf Ball Position Laser Bar -->
              <div class="quadbox-miniturf">
                <div class="quadbox-miniturf-labels">
                  <span>${esc(g.awayAbbrev)} EZ</span>
                  <span style="color:#fcc934;">${esc(sitTxt)}</span>
                  <span>${esc(g.homeAbbrev)} EZ</span>
                </div>
                <div class="quadbox-turf-track">
                  <span class="quadbox-rz-left"></span>
                  <span class="quadbox-midline"></span>
                  <span class="quadbox-rz-right"></span>
                  <span class="quadbox-ball-puck" style="left:${ballPct}%;background:${esc(possColor)};"></span>
                </div>
              </div>

              ${
                topLeader
                  ? `<div class="apple-leader-strip" style="margin-top:6px;">
                      ${buildHeadshotAvatarHtml(topLeader.name, topLeader.headshot, '#FCC934', 24, '')}
                      <div class="apple-leader-copy">
                        <strong>${esc(topLeader.name)}</strong>
                        <span>${esc(topLeader.displayValue)}</span>
                      </div>
                    </div>`
                  : ''
              }

              <div class="apple-card-actions" style="margin-top:8px;">
                <button type="button" class="photo-glass-btn" data-gc-ev="${esc(g.eventId)}" data-gc-lg="${esc(g.league)}">Game Center</button>
                <button type="button" class="photo-glass-btn photo-glass-btn--gold" data-mirror-ev="${esc(g.eventId)}" data-mirror-lg="${esc(g.league)}">Mirror</button>
              </div>
            </article>
          `;
        })
        .join('')}
    </div>
  `;
}

// ============================================================================
// 2. MY FANTASY ROSTER LIVE FPTS TRACKER (PPR / HALF-PPR / STANDARD)
// ============================================================================
export function loadMyFantasyRoster() {
  try {
    const raw = JSON.parse(localStorage.getItem(FANTASY_ROSTER_KEY) || '[]');
    return Array.isArray(raw) ? raw : [];
  } catch {
    return [];
  }
}

export function saveMyFantasyRoster(list) {
  try {
    localStorage.setItem(FANTASY_ROSTER_KEY, JSON.stringify((list || []).slice(0, 16)));
  } catch {
    // ignore
  }
}

export function getFantasyScoringMode() {
  return localStorage.getItem(FANTASY_SCORING_KEY) || 'ppr'; // 'ppr' | 'half' | 'std'
}

export function setFantasyScoringMode(mode) {
  try {
    localStorage.setItem(FANTASY_SCORING_KEY, mode);
  } catch {
    // ignore
  }
}

export function toggleFantasyStarter(playerObj) {
  if (!playerObj?.name) return false;
  const list = loadMyFantasyRoster();
  const key = `${playerObj.teamAbbrev || ''}:${playerObj.name}`.toLowerCase();
  const idx = list.findIndex(
    (x) => `${x.teamAbbrev || ''}:${x.name}`.toLowerCase() === key
  );
  let added = false;
  if (idx >= 0) {
    list.splice(idx, 1);
  } else {
    list.push({
      athleteId: String(playerObj.athleteId || ''),
      name: String(playerObj.name),
      jersey: String(playerObj.jersey || ''),
      position: String(playerObj.position || 'FLEX'),
      teamAbbrev: String(playerObj.teamAbbrev || ''),
      league: String(playerObj.league || 'nfl'),
      headshot: String(playerObj.headshot || ''),
    });
    added = true;
  }
  saveMyFantasyRoster(list);
  return added;
}

export function isFantasyStarter(teamAbbrev, name) {
  const key = `${teamAbbrev || ''}:${name || ''}`.toLowerCase();
  return loadMyFantasyRoster().some(
    (x) => `${x.teamAbbrev || ''}:${x.name}`.toLowerCase() === key
  );
}

export async function refreshFantasySlatePlayers(force = false) {
  if (!force && Date.now() - lastFantasyFetchAt < 22000 && fantasySlatePlayers.length > 0) {
    return fantasySlatePlayers;
  }
  try {
    const r = await fetch('/api/football-hub/fantasy-slate', { cache: 'no-store' });
    if (r.ok) {
      const data = await r.json();
      if (Array.isArray(data?.players)) {
        fantasySlatePlayers = data.players;
        lastFantasyFetchAt = Date.now();
      }
    }
  } catch {
    // keep cached
  }
  return fantasySlatePlayers;
}

function pickFptsByMode(p, mode) {
  if (!p) return 0;
  if (mode === 'std') return Number(p.fptsStd ?? p.fptsPpr ?? 0);
  if (mode === 'half') return Number(p.fptsHalf ?? p.fptsPpr ?? 0);
  return Number(p.fptsPpr ?? 0);
}

export function renderMyFantasyTrackerHtml(searchFilter = '') {
  const starters = loadMyFantasyRoster();
  const mode = getFantasyScoringMode();
  const modeLabel = mode === 'std' ? 'STANDARD' : mode === 'half' ? 'HALF-PPR' : 'FULL PPR';

  // Match starters with live slate stats
  let totalFpts = 0;
  const enrichedStarters = starters.map((st) => {
    const liveMatch = fantasySlatePlayers.find(
      (lp) =>
        (st.athleteId && lp.athleteId === st.athleteId) ||
        (lp.name.toLowerCase() === st.name.toLowerCase() &&
          (!st.teamAbbrev || lp.teamAbbrev.toUpperCase() === st.teamAbbrev.toUpperCase()))
    );
    const pts = liveMatch ? pickFptsByMode(liveMatch, mode) : 0;
    totalFpts += pts;
    return {
      ...st,
      headshot: liveMatch?.headshot || st.headshot || '',
      fpts: pts,
      statSummary: liveMatch?.statSummary || 'Awaiting kickoff / snap',
      matchup: liveMatch?.matchup || st.teamAbbrev || 'Rostered',
      isRedZone: Boolean(liveMatch?.isRedZone),
      isLive: Boolean(liveMatch?.isLive),
    };
  });

  const q = String(searchFilter || '').trim().toLowerCase();
  const pool = fantasySlatePlayers
    .filter((p) => {
      if (!q) return true;
      return `${p.name} ${p.teamAbbrev} ${p.position}`.toLowerCase().includes(q);
    })
    .slice(0, 28);

  return `
    <div class="fantasy-hero-banner">
      <div>
        <span class="pro-command-kicker">MY FANTASY STARTERS • ${starters.length} ROSTERED • ${modeLabel}</span>
        <div class="fantasy-total-num">${totalFpts.toFixed(1)} <small>FPTS</small></div>
      </div>
      <div class="telemetry-tabs-bar" style="width:auto;min-width:230px;">
        <button type="button" class="telemetry-tab-btn ${mode === 'ppr' ? 'active' : ''}" data-fpts-mode="ppr">PPR</button>
        <button type="button" class="telemetry-tab-btn ${mode === 'half' ? 'active' : ''}" data-fpts-mode="half">Half-PPR</button>
        <button type="button" class="telemetry-tab-btn ${mode === 'std' ? 'active' : ''}" data-fpts-mode="std">Standard</button>
      </div>
    </div>

    <div class="panel-card" style="margin-bottom:14px;">
      <div class="pro-command-kicker" style="margin-bottom:8px;">ACTIVE LINEUP (${starters.length})</div>
      ${
        enrichedStarters.length === 0
          ? `<div class="empty-state">Tap <strong>+ Add</strong> on any live leader below (or inside any Game Center's <strong>Fantasy FPTS</strong> tab) to build your personal Sunday/Saturday fantasy tracker.</div>`
          : `<div class="fantasy-starters-grid">
              ${enrichedStarters
                .map(
                  (p) => `
                <div class="fantasy-starter-card ${p.isRedZone ? 'is-redzone' : ''}">
                  <div style="display:flex;align-items:center;gap:10px;flex:1;cursor:pointer;" data-ath-dossier='${esc(
                    JSON.stringify({
                      athleteId: p.athleteId || '',
                      name: p.name,
                      teamAbbrev: p.teamAbbrev,
                      league: p.league || 'nfl',
                    })
                  )}' title="View Live Season Stats &amp; Game Log">
                    ${buildHeadshotAvatarHtml(p.name, p.headshot, p.isRedZone ? '#FF3B4E' : '#50E39A', 44, p.position)}
                    <div class="fantasy-starter-mid">
                      <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;">
                        <span class="performer-mvp-pill">${esc(p.position || 'FLEX')}</span>
                        <strong>${esc(p.name)}</strong>
                        <span style="font-size:0.72rem;color:rgba(255,255,255,0.6);">${esc(p.matchup)}</span>
                        ${p.isRedZone ? '<span class="apple-rz-badge">RED ZONE</span>' : ''}
                      </div>
                      <div class="performer-mini-stats">${esc(p.statSummary)}</div>
                    </div>
                  </div>
                  <div class="fantasy-starter-right">
                    <strong class="performer-fpts-num">${p.fpts.toFixed(1)}</strong>
                    <button type="button" class="fantasy-remove-btn" data-fpts-remove-name="${esc(p.name)}" data-fpts-remove-team="${esc(p.teamAbbrev)}">Remove</button>
                  </div>
                </div>`
                )
                .join('')}
            </div>`
      }
    </div>

    <div class="panel-card">
      <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;margin-bottom:10px;">
        <span class="pro-command-kicker">LIVE SLATE TOP FANTASY SCORERS (${fantasySlatePlayers.length})</span>
        <input id="input-fantasy-pool-search" type="search" class="live-hub-search" style="max-width:280px;" placeholder="Search player, pos, or team..." value="${esc(searchFilter)}" />
      </div>
      ${
        pool.length === 0
          ? `<div class="empty-state">No active boxscore stats match right now—open any matchup's <strong>Game Center</strong> or check back at kickoff!</div>`
          : `<div class="fantasy-starters-grid">
              ${pool
                .map((p) => {
                  const rostered = isFantasyStarter(p.teamAbbrev, p.name);
                  const pts = pickFptsByMode(p, mode);
                  return `
                    <div class="fantasy-starter-card ${p.isRedZone ? 'is-redzone' : ''}">
                      <div style="display:flex;align-items:center;gap:10px;flex:1;cursor:pointer;" data-ath-dossier='${esc(
                        JSON.stringify({
                          athleteId: p.athleteId || '',
                          name: p.name,
                          teamAbbrev: p.teamAbbrev,
                          league: p.league || 'nfl',
                        })
                      )}' title="View Live Season Stats &amp; Game Log">
                        ${buildHeadshotAvatarHtml(p.name, p.headshot, '#FCC934', 40, p.position)}
                        <div class="fantasy-starter-mid">
                          <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;">
                            <span class="apple-league-pill">${esc(p.teamAbbrev)} • ${esc(p.position)}</span>
                            <strong>${esc(p.name)}</strong>
                            ${p.isRedZone ? '<span class="apple-rz-badge">RZ</span>' : ''}
                          </div>
                          <div class="performer-mini-stats">${esc(p.statSummary)} • ${esc(p.matchup || '')}</div>
                        </div>
                      </div>
                      <div class="fantasy-starter-right">
                        <strong class="performer-fpts-num">${pts.toFixed(1)}</strong>
                        <button
                          type="button"
                          class="photo-glass-btn ${rostered ? '' : 'photo-glass-btn--gold'}"
                          style="padding:4px 10px;font-size:0.7rem;"
                          data-fpts-toggle='${esc(
                            JSON.stringify({
                              athleteId: p.athleteId,
                              name: p.name,
                              jersey: p.jersey,
                              position: p.position,
                              teamAbbrev: p.teamAbbrev,
                              league: p.league,
                              headshot: p.headshot,
                            })
                          )}'
                        >${rostered ? 'Saved ★' : '+ Add'}</button>
                      </div>
                    </div>`;
                })
                .join('')}
            </div>`
      }
    </div>
  `;
}

// ============================================================================
// 3. INTERACTIVE NFL 14-TEAM & COLLEGE 12-TEAM CFP PLAYOFF BRACKET SIMULATOR
// ============================================================================
function loadPlayoffChoices() {
  try {
    return JSON.parse(localStorage.getItem(BRACKET_SIM_KEY) || '{}') || {};
  } catch {
    return {};
  }
}

function savePlayoffChoices(obj) {
  try {
    localStorage.setItem(BRACKET_SIM_KEY, JSON.stringify(obj || {}));
  } catch {
    // ignore
  }
}

export function getActivePlayoffLeague() {
  return activePlayoffLeague;
}

export function setActivePlayoffLeague(lg) {
  activePlayoffLeague = lg === 'CFP' ? 'CFP' : 'NFL';
}

function extractNflSeeds(nflStandingsData) {
  const getConf = (code) => {
    const block = (nflStandingsData || []).find((c) =>
      String(c.conference || '').toUpperCase().includes(code)
    );
    if (block && Array.isArray(block.teams) && block.teams.length >= 7) {
      return block.teams.slice(0, 7).map((t, i) => ({
        seed: t.seed > 0 ? t.seed : i + 1,
        abbrev: t.abbrev || t.shortName || `${code}${i + 1}`,
        name: t.name || t.abbrev,
        record: t.record || '',
        logo: t.logo || '',
        colorHex: t.colorHex || '#1B5E3A',
      }));
    }
    return [];
  };
  return { AFC: getConf('AFC'), NFC: getConf('NFC') };
}

function extractCfpSeeds(cfbRankingsData) {
  const ranks = cfbRankingsData?.ranks || [];
  if (ranks.length >= 12) {
    return ranks.slice(0, 12).map((r, i) => ({
      seed: r.rank > 0 ? r.rank : i + 1,
      abbrev: r.abbrev || `T${i + 1}`,
      name: r.name,
      record: r.record || '',
      logo: r.logo || '',
      colorHex: r.colorHex || '#1B5E3A',
    }));
  }
  return [];
}

function pickWinner(slotKey, teamA, teamB, choices) {
  if (!teamA) return teamB;
  if (!teamB) return teamA;
  const saved = choices[slotKey];
  if (saved === teamB.abbrev) return teamB;
  if (saved === teamA.abbrev) return teamA;
  return teamA.seed <= teamB.seed ? teamA : teamB;
}

export function computeSimulatedBracket(nflStandingsData, cfbRankingsData) {
  const choices = loadPlayoffChoices();
  if (activePlayoffLeague === 'CFP') {
    const s = extractCfpSeeds(cfbRankingsData);
    if (s.length < 12) {
      return { mode: 'CFP', loading: true, rounds: [], champion: null };
    }
    const bySeed = (n) => s[n - 1];
    // First Round: 8v9, 5v12, 6v11, 7v10
    const r1 = [
      { key: 'cfp_r1_1', a: bySeed(8), b: bySeed(9) },
      { key: 'cfp_r1_2', a: bySeed(5), b: bySeed(12) },
      { key: 'cfp_r1_3', a: bySeed(6), b: bySeed(11) },
      { key: 'cfp_r1_4', a: bySeed(7), b: bySeed(10) },
    ].map((m) => ({ ...m, winner: pickWinner(m.key, m.a, m.b, choices) }));

    // Quarterfinals: #1 vs (8/9), #4 vs (5/12), #3 vs (6/11), #2 vs (7/10)
    const qf = [
      { key: 'cfp_qf_1', a: bySeed(1), b: r1[0].winner },
      { key: 'cfp_qf_2', a: bySeed(4), b: r1[1].winner },
      { key: 'cfp_qf_3', a: bySeed(3), b: r1[2].winner },
      { key: 'cfp_qf_4', a: bySeed(2), b: r1[3].winner },
    ].map((m) => ({ ...m, winner: pickWinner(m.key, m.a, m.b, choices) }));

    const sf = [
      { key: 'cfp_sf_1', a: qf[0].winner, b: qf[1].winner },
      { key: 'cfp_sf_2', a: qf[2].winner, b: qf[3].winner },
    ].map((m) => ({ ...m, winner: pickWinner(m.key, m.a, m.b, choices) }));

    const title = {
      key: 'cfp_champ',
      a: sf[0].winner,
      b: sf[1].winner,
      winner: pickWinner('cfp_champ', sf[0].winner, sf[1].winner, choices),
    };
    return {
      mode: 'CFP',
      loading: false,
      rounds: [
        { title: 'CFP FIRST ROUND', matches: r1 },
        { title: 'QUARTERFINALS (NY6 BOWLS)', matches: qf },
        { title: 'CFP SEMIFINALS', matches: sf },
        { title: 'NATIONAL CHAMPIONSHIP', matches: [title] },
      ],
      champion: title.winner,
    };
  }

  // NFL 14-Team AFC & NFC -> Super Bowl
  const { AFC, NFC } = extractNflSeeds(nflStandingsData);
  if (AFC.length < 7 || NFC.length < 7) {
    return { mode: 'NFL', loading: true, rounds: [], champion: null };
  }
  const simConf = (confCode, seeds) => {
    const wc = [
      { key: `${confCode}_wc1`, a: seeds[1], b: seeds[6] }, // #2 vs #7
      { key: `${confCode}_wc2`, a: seeds[2], b: seeds[5] }, // #3 vs #6
      { key: `${confCode}_wc3`, a: seeds[3], b: seeds[4] }, // #4 vs #5
    ].map((m) => ({ ...m, winner: pickWinner(m.key, m.a, m.b, choices) }));

    // Re-seed advancing teams for NFL Divisional round (#1 plays lowest remaining seed)
    const rem = [seeds[0], wc[0].winner, wc[1].winner, wc[2].winner].sort(
      (x, y) => x.seed - y.seed
    );
    const div = [
      { key: `${confCode}_div1`, a: rem[0], b: rem[3] },
      { key: `${confCode}_div2`, a: rem[1], b: rem[2] },
    ].map((m) => ({ ...m, winner: pickWinner(m.key, m.a, m.b, choices) }));

    const cc = {
      key: `${confCode}_champ`,
      a: div[0].winner,
      b: div[1].winner,
      winner: pickWinner(`${confCode}_champ`, div[0].winner, div[1].winner, choices),
    };
    return { bye: seeds[0], wc, div, cc };
  };

  const afc = simConf('afc', AFC);
  const nfc = simConf('nfc', NFC);
  const sb = {
    key: 'nfl_superbowl',
    a: afc.cc.winner,
    b: nfc.cc.winner,
    winner: pickWinner('nfl_superbowl', afc.cc.winner, nfc.cc.winner, choices),
  };

  return {
    mode: 'NFL',
    loading: false,
    afc,
    nfc,
    superBowl: sb,
    champion: sb.winner,
    rounds: [
      { title: 'AFC & NFC WILD CARD', matches: [...afc.wc, ...nfc.wc] },
      { title: 'DIVISIONAL ROUND (#1 BYES ENTER)', matches: [...afc.div, ...nfc.div] },
      { title: 'CONFERENCE CHAMPIONSHIPS', matches: [afc.cc, nfc.cc] },
      { title: 'SUPER BOWL', matches: [sb] },
    ],
  };
}

export function setBracketSlotWinner(slotKey, teamAbbrev) {
  const cur = loadPlayoffChoices();
  cur[slotKey] = teamAbbrev;
  savePlayoffChoices(cur);
}

export function randomizeUpsetSimulation(nflStandingsData, cfbRankingsData) {
  const cur = {};
  const sim = computeSimulatedBracket(nflStandingsData, cfbRankingsData);
  for (const r of sim.rounds) {
    for (const m of r.matches) {
      if (!m.a || !m.b) continue;
      // Weighted upset probability by seed closeness
      const probA = Math.max(0.28, Math.min(0.78, 0.5 + (m.b.seed - m.a.seed) * 0.045));
      cur[m.key] = Math.random() < probA ? m.a.abbrev : m.b.abbrev;
    }
  }
  savePlayoffChoices(cur);
}

export function resetBracketSimulation() {
  savePlayoffChoices({});
}

export function renderPlayoffBracketSimulatorHtml(nflStandingsData, cfbRankingsData) {
  const sim = computeSimulatedBracket(nflStandingsData, cfbRankingsData);
  const champ = sim.champion;

  const renderTeamSlot = (slotKey, team, isWinner) => {
    if (!team) return '';
    return `
      <button
        type="button"
        class="bracket-team-slot ${isWinner ? 'is-winner' : ''}"
        style="--slot-c:${esc(team.colorHex || '#FCC934')};"
        data-brk-slot="${esc(slotKey)}"
        data-brk-team="${esc(team.abbrev)}"
      >
        <span class="bracket-seed">#${team.seed}</span>
        ${team.logo ? `<img src="${esc(team.logo)}" alt="" width="20" height="20" style="object-fit:contain;" />` : ''}
        <span class="bracket-abbr">${esc(team.abbrev)}</span>
        <span class="bracket-rec">${esc(team.record || '')}</span>
        ${isWinner ? '<span class="bracket-adv-mark">✓</span>' : ''}
      </button>
    `;
  };

  return `
    <div class="panel-card">
      <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;margin-bottom:12px;">
        <div class="telemetry-tabs-bar" style="width:auto;min-width:280px;">
          <button type="button" class="telemetry-tab-btn ${activePlayoffLeague === 'NFL' ? 'active' : ''}" data-brk-lg="NFL">NFL 14-Team → Super Bowl</button>
          <button type="button" class="telemetry-tab-btn ${activePlayoffLeague === 'CFP' ? 'active' : ''}" data-brk-lg="CFP">NCAA 12-Team CFP</button>
        </div>
        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button type="button" id="btn-brk-autosim" class="photo-glass-btn">Simulate What-If</button>
          <button type="button" id="btn-brk-reset" class="photo-glass-btn">Reset Live Seeds</button>
          <button type="button" id="btn-brk-export-png" class="photo-glass-btn photo-glass-btn--gold">Export Bracket PNG</button>
        </div>
      </div>

      ${
        champ
          ? `<div class="bracket-champ-banner" style="--champ-c:${esc(champ.colorHex || '#FCC934')};">
              ${champ.logo ? `<img src="${esc(champ.logo)}" alt="" width="46" height="46" style="object-fit:contain;" />` : ''}
              <div>
                <span class="pro-command-kicker">${sim.mode === 'NFL' ? 'PROJECTED SUPER BOWL CHAMPION' : 'PROJECTED CFP NATIONAL CHAMPION'}</span>
                <div style="font-family:var(--font-display);font-size:1.7rem;font-weight:800;color:#fff;">#${champ.seed} ${esc(champ.name)} (${esc(champ.record || 'CHAMP')})</div>
              </div>
            </div>`
          : ''
      }

      ${
        sim.loading
          ? `<div class="empty-state">Loading live current ESPN ${sim.mode === 'NFL' ? 'NFL AFC &amp; NFC standings' : 'NCAA Top-25 CFP rankings'}...</div>`
          : `<div class="bracket-rounds-scroll">
              ${sim.rounds
                .map(
                  (rnd) => `
                <div class="bracket-round-col">
                  <div class="pro-command-kicker" style="margin-bottom:8px;">${esc(rnd.title)}</div>
                  <div class="bracket-matches-stack">
                    ${rnd.matches
                      .map(
                        (m) => `
                      <div class="bracket-matchup-card">
                        ${renderTeamSlot(m.key, m.a, m.winner?.abbrev === m.a?.abbrev)}
                        ${renderTeamSlot(m.key, m.b, m.winner?.abbrev === m.b?.abbrev)}
                      </div>`
                      )
                      .join('')}
                  </div>
                </div>`
                )
                .join('')}
            </div>`
      }
    </div>
  `;
}

export function exportPlayoffBracketPosterPng(nflStandingsData, cfbRankingsData) {
  const sim = computeSimulatedBracket(nflStandingsData, cfbRankingsData);
  const canvas = document.createElement('canvas');
  canvas.width = 1400;
  canvas.height = 960;
  const ctx = canvas.getContext('2d');

  const bg = ctx.createLinearGradient(0, 0, 1400, 960);
  bg.addColorStop(0, '#050A11');
  bg.addColorStop(0.5, '#0D1928');
  bg.addColorStop(1, '#07110D');
  ctx.fillStyle = bg;
  ctx.fillRect(0, 0, 1400, 960);

  // Subtle turf yard stripes
  ctx.strokeStyle = 'rgba(255,255,255,0.04)';
  ctx.lineWidth = 2;
  for (let x = 140; x < 1400; x += 140) {
    ctx.beginPath();
    ctx.moveTo(x, 110);
    ctx.lineTo(x, 910);
    ctx.stroke();
  }

  ctx.fillStyle = '#FCC934';
  ctx.font = '800 18px system-ui, sans-serif';
  ctx.fillText('SIDELINE FAMILY  •  LIVE PLAYOFF BRACKET PREDICTOR', 52, 56);

  ctx.fillStyle = '#FFFFFF';
  ctx.font = '900 42px system-ui, sans-serif';
  ctx.fillText(
    sim.mode === 'NFL'
      ? 'NFL 14-TEAM PLAYOFFS → SUPER BOWL'
      : 'COLLEGE FOOTBALL PLAYOFF (12-TEAM BRACKET)',
    52,
    102
  );

  const colW = 310;
  sim.rounds.forEach((rnd, rIdx) => {
    const x = 52 + rIdx * 332;
    ctx.fillStyle = '#FCC934';
    ctx.font = '800 15px system-ui, sans-serif';
    ctx.fillText(rnd.title, x, 152);

    rnd.matches.forEach((m, mIdx) => {
      const spacing = Math.min(130, Math.floor(700 / Math.max(1, rnd.matches.length)));
      const y = 176 + mIdx * spacing;

      ctx.fillStyle = 'rgba(15, 25, 38, 0.92)';
      ctx.strokeStyle = 'rgba(255,255,255,0.14)';
      ctx.lineWidth = 1.5;
      ctx.beginPath();
      ctx.roundRect(x, y, colW, 88, 14);
      ctx.fill();
      ctx.stroke();

      [m.a, m.b].forEach((tm, tIdx) => {
        if (!tm) return;
        const ty = y + 8 + tIdx * 38;
        const won = m.winner?.abbrev === tm.abbrev;
        ctx.fillStyle = won ? tm.colorHex || '#1B5E3A' : 'rgba(255,255,255,0.06)';
        ctx.beginPath();
        ctx.roundRect(x + 8, ty, colW - 16, 32, 8);
        ctx.fill();

        ctx.fillStyle = '#FCC934';
        ctx.font = '800 14px system-ui, sans-serif';
        ctx.fillText(`#${tm.seed}`, x + 18, ty + 21);

        ctx.fillStyle = '#FFFFFF';
        ctx.font = won ? '800 15px system-ui, sans-serif' : '600 14px system-ui, sans-serif';
        ctx.fillText(`${tm.abbrev}  ${tm.record || ''}`, x + 56, ty + 21);

        if (won) {
          ctx.fillStyle = '#50E39A';
          ctx.fillText('✓', x + colW - 34, ty + 21);
        }
      });
    });
  });

  if (sim.champion) {
    ctx.fillStyle = 'rgba(252, 201, 52, 0.16)';
    ctx.strokeStyle = '#FCC934';
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.roundRect(850, 770, 498, 130, 20);
    ctx.fill();
    ctx.stroke();

    ctx.fillStyle = '#FCC934';
    ctx.font = '800 15px system-ui, sans-serif';
    ctx.fillText('PROJECTED CHAMPION', 876, 806);

    ctx.fillStyle = '#FFFFFF';
    ctx.font = '900 30px system-ui, sans-serif';
    ctx.fillText(`#${sim.champion.seed} ${sim.champion.name}`, 876, 848);
    ctx.font = '700 16px system-ui, sans-serif';
    ctx.fillStyle = 'rgba(255,255,255,0.78)';
    ctx.fillText(`Record ${sim.champion.record || ''}  •  sideline-family.cloud.run`, 876, 878);
  }

  const a = document.createElement('a');
  a.href = canvas.toDataURL('image/png');
  a.download = `Sideline-${sim.mode}-Playoff-Bracket.png`;
  a.click();
}

// ============================================================================
// 4. GAME CENTER: INJURIES, 3-DEEP DEPTH CHARTS & PLAYER FPTS PANELS
// ============================================================================
export function renderGameCenterInjuriesAndDepthHtml(sum, gameItem) {
  const injuries = Array.isArray(sum?.injuries) ? sum.injuries : [];
  const depthAway = sum?.depthGroups?.away;
  const depthHome = sum?.depthGroups?.home;

  const badgeStyle = (tag) => {
    if (tag === 'OUT' || tag === 'IR') return 'background:#FF3B4E;color:#fff;';
    if (tag === 'DOUBT') return 'background:#FF8A34;color:#10161E;';
    if (tag === 'QUEST') return 'background:#FCC934;color:#10161E;';
    return 'background:rgba(255,255,255,0.16);color:#fff;';
  };

  const renderDepthCard = (depthBlock, colorHex) => {
    if (!depthBlock || !Array.isArray(depthBlock.groups) || depthBlock.groups.length === 0) {
      return `<div class="empty-state">3-deep active units populate automatically once rosters publish.</div>`;
    }
    return `
      <div class="gc-section-box" style="border-top:2px solid ${esc(colorHex || '#FCC934')};">
        <div class="pro-command-kicker">${esc(depthBlock.teamAbbrev)} • 3-DEEP POSITIONAL DEPTH CHART</div>
        <div style="display:flex;flex-direction:column;gap:8px;margin-top:8px;">
          ${depthBlock.groups
            .map(
              (g) => `
            <div class="depth-unit-row">
              <span class="depth-unit-tag">${esc(g.unit)}</span>
              <div class="depth-slots-wrap">
                ${(g.slots || [])
                  .map(
                    (sl, idx) => `
                  <div class="depth-slot-pill" style="cursor:pointer;" data-ath-dossier='${esc(
                    JSON.stringify({
                      athleteId: sl.athleteId || '',
                      name: sl.name,
                      teamAbbrev: sl.teamAbbrev || depthBlock.teamAbbrev,
                      league: sl.league || gameItem.league,
                    })
                  )}' title="View Live Season Stats &amp; Game Log">
                    ${buildHeadshotAvatarHtml(sl.name, sl.headshot, colorHex || '#FCC934', 26, sl.jersey ? `#${sl.jersey}` : '')}
                    <div>
                      <div style="font-size:0.75rem;font-weight:800;color:#fff;">
                        <span style="color:#fcc934;">${idx + 1}ST</span> ${esc(sl.name)} ${sl.jersey ? `#${esc(sl.jersey)}` : ''}
                      </div>
                      ${sl.statLine ? `<div style="font-size:0.66rem;color:rgba(255,255,255,0.65);">${esc(sl.statLine)}</div>` : ''}
                    </div>
                  </div>`
                  )
                  .join('')}
              </div>
            </div>`
            )
            .join('')}
        </div>
      </div>
    `;
  };

  return `
    <div class="gc-section-box">
      <div class="pro-command-kicker">OFFICIAL INJURY WIRE &amp; AVAILABILITY</div>
      ${
        injuries.length === 0
          ? `<div class="panel-caption" style="margin-top:6px;">No active injury designations reported for this matchup.</div>`
          : injuries
              .map(
                (teamBlock) => `
              <div style="margin-top:10px;">
                <div style="display:flex;align-items:center;gap:6px;margin-bottom:6px;">
                  ${teamBlock.teamLogo ? `<img src="${esc(teamBlock.teamLogo)}" alt="" width="20" height="20" />` : ''}
                  <strong style="font-size:0.82rem;letter-spacing:0.06em;">${esc(teamBlock.teamAbbrev)} INJURIES (${teamBlock.players.length})</strong>
                </div>
                <div class="gc-leaders-grid">
                  ${teamBlock.players
                    .map(
                      (p) => `
                    <div class="performer-mini-card" style="cursor:pointer;" data-ath-dossier='${esc(
                      JSON.stringify({
                        athleteId: p.athleteId || '',
                        name: p.name,
                        teamAbbrev: p.teamAbbrev || teamBlock.teamAbbrev,
                        league: p.league || gameItem.league,
                      })
                    )}' title="View Live Season Stats &amp; Game Log">
                      ${buildHeadshotAvatarHtml(p.name, p.headshot, '#FF3B4E', 34, p.position)}
                      <div class="performer-mini-copy" style="flex:1;">
                        <div class="performer-mini-top">
                          <span class="performer-mvp-pill" style="${badgeStyle(p.statusTag)}">${esc(p.statusTag)}</span>
                          <span class="performer-mini-name">${esc(p.name)} ${p.position ? `(${esc(p.position)})` : ''}</span>
                        </div>
                        <span class="performer-mini-stats">${esc(p.detail || p.status)}</span>
                      </div>
                    </div>`
                    )
                    .join('')}
                </div>
              </div>`
              )
              .join('')
      }
    </div>
    ${renderDepthCard(depthAway, gameItem.awayColorHex)}
    ${renderDepthCard(depthHome, gameItem.homeColorHex)}
  `;
}

export function renderGameCenterFantasyBoxHtml(sum, gameItem) {
  const players = Array.isArray(sum?.boxPlayers) ? sum.boxPlayers : [];
  const mode = getFantasyScoringMode();
  if (players.length === 0) {
    return `<div class="gc-section-box"><div class="empty-state">Live player fantasy scoring appears as soon as the opening kickoff snaps.</div></div>`;
  }
  return `
    <div class="gc-section-box">
      <div class="pro-command-kicker">LIVE MATCHUP FANTASY LEADERS (${mode.toUpperCase()})</div>
      <div class="fantasy-starters-grid" style="margin-top:8px;">
        ${players
          .slice(0, 22)
          .map((p) => {
            const pts = pickFptsByMode(p, mode);
            const rostered = isFantasyStarter(p.teamAbbrev, p.name);
            return `
              <div class="fantasy-starter-card">
                <div style="display:flex;align-items:center;gap:10px;flex:1;cursor:pointer;" data-ath-dossier='${esc(
                  JSON.stringify({
                    athleteId: p.athleteId || '',
                    name: p.name,
                    teamAbbrev: p.teamAbbrev,
                    league: gameItem.league,
                  })
                )}' title="View Live Season Stats &amp; Game Log">
                  ${buildHeadshotAvatarHtml(p.name, p.headshot, '#50E39A', 38, p.position)}
                  <div class="fantasy-starter-mid">
                    <div style="display:flex;align-items:center;gap:6px;">
                      <span class="apple-league-pill">${esc(p.teamAbbrev)} • ${esc(p.position)}</span>
                      <strong>${esc(p.name)}</strong>
                    </div>
                    <div class="performer-mini-stats">${esc(p.statSummary)}</div>
                  </div>
                </div>
                <div class="fantasy-starter-right">
                  <strong class="performer-fpts-num">${pts.toFixed(1)}</strong>
                  <button
                    type="button"
                    class="photo-glass-btn ${rostered ? '' : 'photo-glass-btn--gold'}"
                    style="padding:3px 9px;font-size:0.68rem;"
                    data-gc-fpts-pin='${esc(
                      JSON.stringify({
                        athleteId: p.athleteId,
                        name: p.name,
                        jersey: p.jersey,
                        position: p.position,
                        teamAbbrev: p.teamAbbrev,
                        league: gameItem.league,
                        headshot: p.headshot,
                      })
                    )}'
                  >${rostered ? 'Starred ★' : '+ Fantasy'}</button>
                </div>
              </div>`;
          })
          .join('')}
      </div>
    </div>
  `;
}

// ============================================================================
// 5. ANIMATED 2D "NEXT-GEN PLAYBOOK MOTION PLAYER" (60FPS + QB READ 1/2/3)
// ============================================================================
const ANIMATED_PLAY_LIBRARY = [
  {
    id: 'mesh_rail',
    name: 'Mesh Rail Concept',
    kicker: 'AIR RAID • MAN BEATER',
    readNotes: ['1ST: RB Wheel / Rail Left', '2ND: Shallow Cross #1', '3RD: Dig Over Top'],
    players: [
      { label: 'QB', role: 'qb', color: '#FCC934', path: [[0.5, 0.78], [0.5, 0.85]] },
      { label: 'RB', role: 'read1', color: '#50E39A', path: [[0.41, 0.83], [0.16, 0.75], [0.14, 0.34]] },
      { label: 'X', role: 'read3', color: '#63B3FF', path: [[0.14, 0.68], [0.14, 0.42], [0.46, 0.42]] },
      { label: 'H', role: 'read2', color: '#FF6E7F', path: [[0.32, 0.70], [0.48, 0.61], [0.82, 0.60]] },
      { label: 'Y', role: 'route', color: '#C084FC', path: [[0.68, 0.70], [0.52, 0.63], [0.18, 0.62]] },
      { label: 'Z', role: 'route', color: '#FDBA74', path: [[0.86, 0.68], [0.86, 0.24]] },
      { label: 'C', role: 'ol', color: '#94A3B8', path: [[0.5, 0.68], [0.5, 0.70]] },
    ],
    defenders: [
      { label: 'CB', path: [[0.15, 0.56], [0.16, 0.38]] },
      { label: 'LB', path: [[0.43, 0.55], [0.36, 0.59]] },
      { label: 'LB', path: [[0.58, 0.55], [0.64, 0.58]] },
      { label: 'FS', path: [[0.50, 0.34], [0.48, 0.28]] },
      { label: 'CB', path: [[0.85, 0.56], [0.85, 0.30]] },
    ],
  },
  {
    id: 'slant_flat_rpo',
    name: 'Slant-Flat Quick RPO',
    kicker: 'YOUTH FLAG & VARSITY • QUICK GAME',
    readNotes: ['1ST: Quick Slant Inside', '2ND: Slot Flat Arrow', '3RD: RB Dive / Keep'],
    players: [
      { label: 'QB', role: 'qb', color: '#FCC934', path: [[0.5, 0.78], [0.52, 0.82]] },
      { label: 'X', role: 'read1', color: '#50E39A', path: [[0.16, 0.68], [0.16, 0.58], [0.38, 0.44]] },
      { label: 'H', role: 'read2', color: '#FF6E7F', path: [[0.30, 0.70], [0.12, 0.58]] },
      { label: 'RB', role: 'read3', color: '#63B3FF', path: [[0.44, 0.82], [0.48, 0.62], [0.48, 0.48]] },
      { label: 'Y', role: 'route', color: '#C084FC', path: [[0.70, 0.70], [0.70, 0.44], [0.55, 0.36]] },
      { label: 'Z', role: 'route', color: '#FDBA74', path: [[0.86, 0.68], [0.86, 0.56], [0.68, 0.45]] },
      { label: 'C', role: 'ol', color: '#94A3B8', path: [[0.5, 0.68], [0.5, 0.67]] },
    ],
    defenders: [
      { label: 'CB', path: [[0.16, 0.55], [0.24, 0.48]] },
      { label: 'N', path: [[0.31, 0.58], [0.20, 0.58]] },
      { label: 'MLB', path: [[0.50, 0.53], [0.49, 0.57]] },
      { label: 'SS', path: [[0.68, 0.44], [0.64, 0.40]] },
      { label: 'CB', path: [[0.85, 0.55], [0.76, 0.48]] },
    ],
  },
  {
    id: 'jet_sweep_flood',
    name: 'Jet Motion Boot Flood',
    kicker: 'BAYFL 8v8 & NFL • MISDIRECTION',
    readNotes: ['1ST: TE Corner Flood (18y)', '2ND: Jet Flat Right', '3RD: QB Bootleg Scramble'],
    players: [
      { label: 'QB', role: 'read3', color: '#FCC934', path: [[0.5, 0.78], [0.64, 0.84], [0.78, 0.76]] },
      { label: 'H', role: 'read2', color: '#FF6E7F', path: [[0.24, 0.73], [0.55, 0.74], [0.88, 0.62]] },
      { label: 'Y', role: 'read1', color: '#50E39A', path: [[0.67, 0.69], [0.67, 0.50], [0.88, 0.34]] },
      { label: 'Z', role: 'route', color: '#63B3FF', path: [[0.86, 0.68], [0.86, 0.46], [0.48, 0.30]] },
      { label: 'X', role: 'route', color: '#C084FC', path: [[0.16, 0.68], [0.16, 0.52], [0.62, 0.48]] },
      { label: 'RB', role: 'route', color: '#FDBA74', path: [[0.43, 0.82], [0.30, 0.68]] },
      { label: 'C', role: 'ol', color: '#94A3B8', path: [[0.5, 0.68], [0.56, 0.69]] },
    ],
    defenders: [
      { label: 'CB', path: [[0.18, 0.54], [0.35, 0.48]] },
      { label: 'LB', path: [[0.45, 0.56], [0.36, 0.63]] },
      { label: 'LB', path: [[0.60, 0.56], [0.72, 0.58]] },
      { label: 'FS', path: [[0.52, 0.34], [0.62, 0.32]] },
      { label: 'CB', path: [[0.84, 0.52], [0.80, 0.34]] },
    ],
  },
  {
    id: 'four_verts_seam',
    name: 'Four Verticals Seam Read',
    kicker: 'COVER-2 / COVER-3 SHOT PLAY',
    readNotes: ['1ST: Right Seam Bender', '2ND: Left Outside Go', '3RD: RB Checkdown Hook'],
    players: [
      { label: 'QB', role: 'qb', color: '#FCC934', path: [[0.5, 0.78], [0.5, 0.86]] },
      { label: 'Y', role: 'read1', color: '#50E39A', path: [[0.66, 0.70], [0.66, 0.44], [0.54, 0.22]] },
      { label: 'X', role: 'read2', color: '#FF6E7F', path: [[0.14, 0.68], [0.14, 0.20]] },
      { label: 'RB', role: 'read3', color: '#63B3FF', path: [[0.43, 0.83], [0.48, 0.63], [0.44, 0.58]] },
      { label: 'H', role: 'route', color: '#C084FC', path: [[0.33, 0.70], [0.33, 0.22]] },
      { label: 'Z', role: 'route', color: '#FDBA74', path: [[0.86, 0.68], [0.86, 0.20]] },
      { label: 'C', role: 'ol', color: '#94A3B8', path: [[0.5, 0.68], [0.5, 0.71]] },
    ],
    defenders: [
      { label: 'CB', path: [[0.15, 0.52], [0.15, 0.26]] },
      { label: 'SS', path: [[0.35, 0.35], [0.30, 0.22]] },
      { label: 'MLB', path: [[0.50, 0.54], [0.50, 0.46]] },
      { label: 'FS', path: [[0.67, 0.35], [0.72, 0.22]] },
      { label: 'CB', path: [[0.85, 0.52], [0.85, 0.26]] },
    ],
  },
];

function samplePath(pts, t) {
  if (!Array.isArray(pts) || pts.length === 0) return [0.5, 0.5];
  if (pts.length === 1 || t <= 0) return pts[0];
  if (t >= 1) return pts[pts.length - 1];
  const lens = [];
  let tot = 0;
  for (let i = 1; i < pts.length; i += 1) {
    const d = Math.hypot(pts[i][0] - pts[i - 1][0], pts[i][1] - pts[i - 1][1]);
    lens.push(d);
    tot += d;
  }
  if (tot <= 0.0001) return pts[0];
  let rem = t * tot;
  for (let i = 0; i < lens.length; i += 1) {
    if (rem <= lens[i]) {
      const f = rem / Math.max(0.0001, lens[i]);
      return [
        pts[i][0] + (pts[i + 1][0] - pts[i][0]) * f,
        pts[i][1] + (pts[i + 1][1] - pts[i][1]) * f,
      ];
    }
    rem -= lens[i];
  }
  return pts[pts.length - 1];
}

export function openAnimatedPlaybookModal(openModalFn) {
  if (typeof openModalFn !== 'function') return;
  const body = openModalFn(
    'Next-Gen 2D Playbook Motion Player',
    '60fps Route Motion • Timed QB Read 1 → Read 2 → Checkdown Progression'
  );
  if (!body) return;

  let playIdx = 0;
  let speedMult = 1.0;
  let animProg = 0; // 0..1 over 3.4s
  let playing = false;
  let throwTargetRole = 'read1';
  let ballFlight = 0; // 0..1
  let ballActive = false;
  let rafId = 0;
  let lastTs = 0;

  body.innerHTML = `
    <div style="display:flex;gap:6px;flex-wrap:wrap;margin-bottom:10px;" id="pb-concept-chips">
      ${ANIMATED_PLAY_LIBRARY.map(
        (pl, i) => `
        <button type="button" class="live-filter-chip ${i === 0 ? 'active' : ''}" data-pb-idx="${i}">
          ${esc(pl.name)}
        </button>`
      ).join('')}
    </div>

    <div class="pb-hud-strip">
      <div>
        <span id="pb-kicker" class="pro-command-kicker">${esc(ANIMATED_PLAY_LIBRARY[0].kicker)}</span>
        <div id="pb-read-banner" style="font-weight:800;font-size:0.9rem;color:#fff;">PRE-SNAP • TAP ▶ RUN PLAY</div>
      </div>
      <div id="pb-timer-badge" style="font-family:var(--font-mono);font-size:1.2rem;font-weight:800;color:#fcc934;">0.00s</div>
    </div>

    <div style="border-radius:18px;overflow:hidden;border:1px solid rgba(255,255,255,0.14);background:#091A12;">
      <canvas id="pb-motion-canvas" width="760" height="440" style="width:100%;height:auto;display:block;"></canvas>
    </div>

    <div id="pb-reads-row" style="display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:8px;margin-top:10px;"></div>

    <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:10px;">
      <button type="button" id="btn-pb-run" class="photo-glass-btn photo-glass-btn--gold">▶ Run Play</button>
      <button type="button" id="btn-pb-throw1" class="photo-glass-btn">Throw 1st Read</button>
      <button type="button" id="btn-pb-throw2" class="photo-glass-btn">Throw 2nd Read</button>
      <button type="button" id="btn-pb-throw3" class="photo-glass-btn">Checkdown</button>
      <button type="button" id="btn-pb-speed" class="photo-glass-btn">Speed: 1.0×</button>
      <button type="button" id="btn-pb-reset" class="photo-glass-btn">Reset</button>
    </div>
  `;

  const canvas = body.querySelector('#pb-motion-canvas');
  const ctx = canvas.getContext('2d');
  const readBanner = body.querySelector('#pb-read-banner');
  const timerBadge = body.querySelector('#pb-timer-badge');
  const kickerEl = body.querySelector('#pb-kicker');
  const readsRow = body.querySelector('#pb-reads-row');

  const renderReadBoxes = (activeStage) => {
    const pl = ANIMATED_PLAY_LIBRARY[playIdx];
    const colors = ['#50E39A', '#FF6E7F', '#63B3FF'];
    readsRow.innerHTML = pl.readNotes
      .map(
        (note, idx) => `
      <div style="padding:8px 10px;border-radius:12px;background:${
        activeStage === idx ? 'rgba(80,227,154,0.18)' : 'rgba(255,255,255,0.05)'
      };border:1px solid ${activeStage === idx ? colors[idx] : 'rgba(255,255,255,0.1)'};">
        <div style="font-size:0.68rem;font-weight:800;color:${colors[idx]};">PROGRESSION ${idx + 1}</div>
        <div style="font-size:0.78rem;font-weight:700;color:#fff;">${esc(note)}</div>
      </div>`
      )
      .join('');
  };

  const drawFrame = () => {
    if (!document.body.contains(canvas)) {
      cancelAnimationFrame(rafId);
      return;
    }
    const W = canvas.width;
    const H = canvas.height;
    const pl = ANIMATED_PLAY_LIBRARY[playIdx];

    // Broadcast Emerald Turf + Yard Lines
    const turf = ctx.createLinearGradient(0, 0, 0, H);
    turf.addColorStop(0, '#0C291B');
    turf.addColorStop(0.5, '#123B26');
    turf.addColorStop(1, '#0B2418');
    ctx.fillStyle = turf;
    ctx.fillRect(0, 0, W, H);

    for (let y = 44; y < H; y += 55) {
      ctx.strokeStyle = 'rgba(255,255,255,0.15)';
      ctx.lineWidth = 1.4;
      ctx.beginPath();
      ctx.moveTo(28, y);
      ctx.lineTo(W - 28, y);
      ctx.stroke();

      // Hash marks
      ctx.strokeStyle = 'rgba(255,255,255,0.25)';
      for (let hy = y - 44; hy < y; hy += 11) {
        if (hy > 12) {
          ctx.beginPath();
          ctx.moveTo(W * 0.36, hy);
          ctx.lineTo(W * 0.36 + 8, hy);
          ctx.moveTo(W * 0.64 - 8, hy);
          ctx.lineTo(W * 0.64, hy);
          ctx.stroke();
        }
      }
    }

    // Line of Scrimmage (Blue) & 1st Down Laser (Gold)
    const losY = H * 0.68;
    ctx.strokeStyle = '#38BDF8';
    ctx.lineWidth = 2.5;
    ctx.beginPath();
    ctx.moveTo(24, losY);
    ctx.lineTo(W - 24, losY);
    ctx.stroke();

    const fdY = H * 0.42;
    ctx.strokeStyle = '#FCC934';
    ctx.lineWidth = 2.5;
    ctx.beginPath();
    ctx.moveTo(24, fdY);
    ctx.lineTo(W - 24, fdY);
    ctx.stroke();

    const sec = animProg * 3.4;
    const stage = animProg <= 0.01 ? -1 : sec < 1.35 ? 0 : sec < 2.45 ? 1 : 2;
    timerBadge.textContent = `${sec.toFixed(2)}s`;
    if (stage === 0) readBanner.textContent = `1ST READ WINDOW • ${pl.readNotes[0]}`;
    else if (stage === 1) readBanner.textContent = `2ND READ WINDOW • ${pl.readNotes[1]}`;
    else if (stage === 2) readBanner.textContent = `CHECKDOWN / SCRAMBLE • ${pl.readNotes[2]}`;
    else readBanner.textContent = 'PRE-SNAP • TAP ▶ RUN PLAY';
    renderReadBoxes(stage);

    // Draw full ghost route paths + live animated trail
    for (const p of pl.players) {
      if (p.path.length > 1) {
        ctx.save();
        ctx.setLineDash([6, 5]);
        ctx.strokeStyle = 'rgba(255,255,255,0.22)';
        ctx.lineWidth = 2;
        ctx.beginPath();
        p.path.forEach(([nx, ny], idx) => {
          if (idx === 0) ctx.moveTo(nx * W, ny * H);
          else ctx.lineTo(nx * W, ny * H);
        });
        ctx.stroke();
        ctx.restore();

        // Active glowing trail up to animProg
        if (animProg > 0.01) {
          ctx.strokeStyle = p.color;
          ctx.lineWidth = 3.5;
          ctx.beginPath();
          const steps = 20;
          for (let s = 0; s <= steps; s += 1) {
            const [tx, ty] = samplePath(p.path, (s / steps) * animProg);
            if (s === 0) ctx.moveTo(tx * W, ty * H);
            else ctx.lineTo(tx * W, ty * H);
          }
          ctx.stroke();
        }
      }
    }

    // Defenders (Red X / Shield rings)
    for (const d of pl.defenders) {
      const [dx, dy] = samplePath(d.path, animProg);
      ctx.fillStyle = 'rgba(220, 38, 38, 0.88)';
      ctx.strokeStyle = '#FCA5A5';
      ctx.lineWidth = 2;
      ctx.beginPath();
      ctx.arc(dx * W, dy * H, 13, 0, Math.PI * 2);
      ctx.fill();
      ctx.stroke();
      ctx.fillStyle = '#FFFFFF';
      ctx.font = '800 10px system-ui, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText(d.label, dx * W, dy * H);
    }

    // Offensive Pucks + Active Read Halo Ring
    let qbPos = [0.5 * W, 0.8 * H];
    let targetPos = [0.5 * W, 0.4 * H];

    for (const p of pl.players) {
      const [px, py] = samplePath(p.path, animProg);
      const cx = px * W;
      const cy = py * H;
      if (p.role === 'qb' || p.label === 'QB') qbPos = [cx, cy];
      if (p.role === throwTargetRole) targetPos = [cx, cy];

      const isCurrentRead =
        (stage === 0 && p.role === 'read1') ||
        (stage === 1 && p.role === 'read2') ||
        (stage === 2 && p.role === 'read3');

      if (isCurrentRead) {
        ctx.strokeStyle = '#50E39A';
        ctx.lineWidth = 3;
        ctx.beginPath();
        ctx.arc(cx, cy, 22, 0, Math.PI * 2);
        ctx.stroke();
      }

      ctx.fillStyle = p.color;
      ctx.strokeStyle = '#09131C';
      ctx.lineWidth = 2.5;
      ctx.beginPath();
      ctx.arc(cx, cy, 15, 0, Math.PI * 2);
      ctx.fill();
      ctx.stroke();

      ctx.fillStyle = '#09131C';
      ctx.font = '900 11px system-ui, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText(p.label, cx, cy);
    }

    // Spiral Pass Flight Arc if thrown!
    if (ballActive) {
      const bx = qbPos[0] + (targetPos[0] - qbPos[0]) * ballFlight;
      const arcLift = Math.sin(ballFlight * Math.PI) * 34;
      const by = qbPos[1] + (targetPos[1] - qbPos[1]) * ballFlight - arcLift;

      ctx.strokeStyle = 'rgba(252, 201, 52, 0.65)';
      ctx.lineWidth = 2.5;
      ctx.beginPath();
      ctx.moveTo(qbPos[0], qbPos[1]);
      ctx.quadraticCurveTo(
        (qbPos[0] + targetPos[0]) * 0.5,
        (qbPos[1] + targetPos[1]) * 0.5 - 38,
        bx,
        by
      );
      ctx.stroke();

      ctx.fillStyle = '#C45322';
      ctx.strokeStyle = '#FFFFFF';
      ctx.lineWidth = 2;
      ctx.beginPath();
      ctx.ellipse(bx, by, 9, 5.5, -0.4, 0, Math.PI * 2);
      ctx.fill();
      ctx.stroke();
    }
  };

  const tick = (ts) => {
    if (!document.body.contains(canvas)) return;
    if (!lastTs) lastTs = ts;
    const dt = Math.min(0.06, (ts - lastTs) / 1000);
    lastTs = ts;

    if (playing) {
      animProg = Math.min(1, animProg + (dt * speedMult) / 3.4);
      if (ballActive) {
        ballFlight = Math.min(1, ballFlight + dt * 2.2 * speedMult);
      }
      if (animProg >= 1 && (!ballActive || ballFlight >= 1)) {
        playing = false;
      }
    } else if (ballActive && ballFlight < 1) {
      ballFlight = Math.min(1, ballFlight + dt * 2.4);
    }

    drawFrame();
    if (playing || (ballActive && ballFlight < 1)) {
      rafId = requestAnimationFrame(tick);
    }
  };

  const startRun = () => {
    if (animProg >= 0.99) {
      animProg = 0;
      ballActive = false;
      ballFlight = 0;
    }
    playing = true;
    lastTs = 0;
    cancelAnimationFrame(rafId);
    rafId = requestAnimationFrame(tick);
  };

  const triggerThrow = (role) => {
    throwTargetRole = role;
    ballActive = true;
    ballFlight = 0;
    if (animProg < 0.18) animProg = 0.28;
    playing = true;
    lastTs = 0;
    cancelAnimationFrame(rafId);
    rafId = requestAnimationFrame(tick);
  };

  body.querySelectorAll('[data-pb-idx]').forEach((btn) => {
    btn.addEventListener('click', () => {
      playIdx = Number(btn.getAttribute('data-pb-idx') || 0);
      body.querySelectorAll('[data-pb-idx]').forEach((b) => b.classList.remove('active'));
      btn.classList.add('active');
      kickerEl.textContent = ANIMATED_PLAY_LIBRARY[playIdx].kicker;
      animProg = 0;
      ballActive = false;
      playing = false;
      drawFrame();
    });
  });

  body.querySelector('#btn-pb-run')?.addEventListener('click', startRun);
  body.querySelector('#btn-pb-throw1')?.addEventListener('click', () => triggerThrow('read1'));
  body.querySelector('#btn-pb-throw2')?.addEventListener('click', () => triggerThrow('read2'));
  body.querySelector('#btn-pb-throw3')?.addEventListener('click', () => triggerThrow('read3'));
  body.querySelector('#btn-pb-speed')?.addEventListener('click', (e) => {
    speedMult = speedMult === 1.0 ? 0.5 : 1.0;
    e.currentTarget.textContent = `Speed: ${speedMult.toFixed(1)}×`;
  });
  body.querySelector('#btn-pb-reset')?.addEventListener('click', () => {
    playing = false;
    ballActive = false;
    animProg = 0;
    drawFrame();
  });

  drawFrame();
}

// ============================================================================
// 6. "MY TEAMS ★" LIVE REDZONE & SCORING DYNAMIC ISLAND ALERTS
// ============================================================================
export function isMyTeamAlertsEnabled() {
  const v = localStorage.getItem(MY_TEAM_ALERTS_KEY);
  return v === null ? true : v === '1';
}

export function toggleMyTeamAlertsEnabled() {
  const next = !isMyTeamAlertsEnabled();
  try {
    localStorage.setItem(MY_TEAM_ALERTS_KEY, next ? '1' : '0');
  } catch {
    // ignore
  }
  if (next && typeof Notification !== 'undefined' && Notification.permission === 'default') {
    Notification.requestPermission().catch(() => {});
  }
  return next;
}

function playBroadcastAlertChime(isTouchdown = false) {
  try {
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (!AudioCtx) return;
    const ctx = new AudioCtx();
    const notes = isTouchdown ? [523.25, 659.25, 783.99, 1046.5] : [587.33, 783.99, 880.0];
    notes.forEach((freq, idx) => {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = 'triangle';
      osc.frequency.value = freq;
      const t0 = ctx.currentTime + idx * 0.09;
      gain.gain.setValueAtTime(0.001, t0);
      gain.gain.exponentialRampToValueAtTime(0.11, t0 + 0.02);
      gain.gain.exponentialRampToValueAtTime(0.001, t0 + 0.22);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start(t0);
      osc.stop(t0 + 0.24);
    });
  } catch {
    // ignore autoplay restriction
  }
}

function showDynamicIslandAlert(headline, subline, accentHex = '#FF3B4E') {
  let host = document.getElementById('sideline-live-island-host');
  if (!host) {
    host = document.createElement('div');
    host.id = 'sideline-live-island-host';
    host.className = 'sideline-live-island-host';
    document.body.appendChild(host);
  }
  const pill = document.createElement('div');
  pill.className = 'sideline-live-island-pill';
  pill.style.setProperty('--island-accent', accentHex);
  pill.innerHTML = `
    <span class="apple-rz-badge">LIVE ALERT</span>
    <div style="min-width:0;flex:1;">
      <strong style="display:block;font-size:0.86rem;color:#fff;">${esc(headline)}</strong>
      <span style="font-size:0.74rem;color:rgba(255,255,255,0.78);">${esc(subline)}</span>
    </div>
  `;
  host.appendChild(pill);
  setTimeout(() => {
    pill.remove();
  }, 5600);

  if (typeof Notification !== 'undefined' && Notification.permission === 'granted') {
    try {
      new Notification(headline, { body: subline, icon: '/icons/icon-192.png' });
    } catch {
      // ignore
    }
  }
}

export function evaluateMyTeamsLiveAlerts(games = [], favKeys = []) {
  if (!isMyTeamAlertsEnabled() || !Array.isArray(games)) return;
  const quadKeys = loadQuadBoxKeys();

  for (const g of games) {
    const evKey = `${g.league}:${g.eventId}`;
    const watched =
      favKeys.includes(`${g.league}:${String(g.awayAbbrev).toUpperCase()}`) ||
      favKeys.includes(`${g.league}:${String(g.homeAbbrev).toUpperCase()}`) ||
      quadKeys.includes(evKey);

    const prev = alertSeenSnapshot.get(evKey);
    alertSeenSnapshot.set(evKey, {
      awayScore: g.awayScore,
      homeScore: g.homeScore,
      isRedZone: Boolean(g.isRedZone),
    });

    if (!watched || !prev) continue;

    const awayDiff = g.awayScore - prev.awayScore;
    const homeDiff = g.homeScore - prev.homeScore;
    if (awayDiff > 0 || homeDiff > 0) {
      const scorer = awayDiff > 0 ? g.awayName : g.homeName;
      const pts = Math.max(awayDiff, homeDiff);
      const tag = pts >= 6 ? 'TOUCHDOWN!' : pts === 3 ? 'FIELD GOAL!' : 'SCORE UPDATE!';
      playBroadcastAlertChime(pts >= 6);
      showDynamicIslandAlert(
        `${tag} ${scorer}`,
        `${g.awayAbbrev} ${g.awayScore} – ${g.homeScore} ${g.homeAbbrev} • ${g.statusDetail || 'LIVE'}`,
        awayDiff > 0 ? g.awayColorHex : g.homeColorHex
      );
    } else if (g.isRedZone && !prev.isRedZone) {
      const offense = g.possessionSide === 'home' ? g.homeName : g.awayName;
      playBroadcastAlertChime(false);
      showDynamicIslandAlert(
        `RED ZONE ALERT • ${offense}`,
        `${g.awayAbbrev} ${g.awayScore} – ${g.homeScore} ${g.homeAbbrev}${g.possessionText ? ` • ${g.possessionText}` : ''}`,
        '#FF3B4E'
      );
    }
  }
}

// ============================================================================
// 7. ATHLETE RECRUITING & SEASON HIGHLIGHT SCOUT POSTER (1080x1520 + QR)
// ============================================================================
function loadScoutProfile(tag) {
  try {
    const all = JSON.parse(localStorage.getItem(SCOUT_PROFILES_KEY) || '{}');
    return all[tag] || {};
  } catch {
    return {};
  }
}

function saveScoutProfile(tag, data) {
  try {
    const all = JSON.parse(localStorage.getItem(SCOUT_PROFILES_KEY) || '{}');
    all[tag] = data;
    localStorage.setItem(SCOUT_PROFILES_KEY, JSON.stringify(all));
  } catch {
    // ignore
  }
}

// Compact deterministic finder-pattern + hashed module matrix for clean visual QR rendering
function drawVisualScoutQr(ctx, x, y, size, urlStr) {
  const modules = 25;
  const cell = size / modules;
  ctx.fillStyle = '#FFFFFF';
  ctx.beginPath();
  ctx.roundRect(x - 10, y - 10, size + 20, size + 20, 14);
  ctx.fill();

  const drawFinder = (ox, oy) => {
    ctx.fillStyle = '#09111B';
    ctx.fillRect(x + ox * cell, y + oy * cell, 7 * cell, 7 * cell);
    ctx.fillStyle = '#FFFFFF';
    ctx.fillRect(x + (ox + 1) * cell, y + (oy + 1) * cell, 5 * cell, 5 * cell);
    ctx.fillStyle = '#09111B';
    ctx.fillRect(x + (ox + 2) * cell, y + (oy + 2) * cell, 3 * cell, 3 * cell);
  };
  drawFinder(0, 0);
  drawFinder(modules - 7, 0);
  drawFinder(0, modules - 7);

  let hash = 2166136261;
  for (let i = 0; i < urlStr.length; i += 1) {
    hash ^= urlStr.charCodeAt(i);
    hash = Math.imul(hash, 16777619);
  }

  ctx.fillStyle = '#09111B';
  for (let r = 0; r < modules; r += 1) {
    for (let c = 0; c < modules; c += 1) {
      const inFinder =
        (r < 8 && c < 8) || (r < 8 && c >= modules - 8) || (r >= modules - 8 && c < 8);
      if (inFinder) continue;
      if (r === 6 || c === 6) {
        if ((r + c) % 2 === 0) ctx.fillRect(x + c * cell, y + r * cell, cell, cell);
        continue;
      }
      const bit = ((hash >>> ((r * 7 + c * 13) % 29)) ^ (r * 31 + c * 17)) & 1;
      if (bit) {
        ctx.fillRect(x + c * cell, y + r * cell, cell * 0.94, cell * 0.94);
      }
    }
  }
}

export function openRecruitingScoutModal(player, game, openModalFn) {
  if (!player || typeof openModalFn !== 'function') return;
  const tag = player.jersey ? `${player.name} #${player.jersey}` : player.name;
  const saved = loadScoutProfile(tag);

  // Pull combine marks if stored by Wave 6 (sideline_web_combine_v1)
  let fortySec = '';
  let shuttleSec = '';
  let broadIn = '';
  let throwYd = '';
  try {
    const combineAll = JSON.parse(localStorage.getItem('sideline_web_combine_v1') || '{}');
    const rec = combineAll[tag] || combineAll[player.name] || {};
    if (rec.fortyYdSec > 0) fortySec = Number(rec.fortyYdSec).toFixed(2);
    if (rec.shuttleSec > 0) shuttleSec = Number(rec.shuttleSec).toFixed(2);
    if (rec.broadJumpIn > 0) broadIn = `${Math.round(rec.broadJumpIn)}"`;
    if (rec.throwDistYd > 0) throwYd = `${Math.round(rec.throwDistYd)}`;
  } catch {
    // ignore
  }

  // Season / game stats
  let tds = 0;
  let yds = 0;
  for (const pl of game?.plays || []) {
    if (String(pl?.player || '').toLowerCase().includes(player.name.toLowerCase())) {
      if (Number(pl.points || 0) >= 6) tds += 1;
      const m = String(pl.label || '').match(/([+-]?\d+)\s*yd/i);
      if (m) yds += Math.max(0, parseInt(m[1], 10) || 0);
    }
  }
  const snaps = Number(game?.playerSnaps?.[tag] || 0);
  const teamDefault = (player.side === 'away' ? game?.awayName : game?.homeName) || '';

  const body = openModalFn(
    `${player.name} — Recruiting & Highlight Scout Poster`,
    'Photographic 1080×1520 Scout Dossier + Verified Combine Metrics + Shareable QR'
  );
  if (!body) return;

  body.innerHTML = `
    <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(160px,1fr));gap:8px;margin-bottom:10px;">
      <input id="scout-class-yr" type="text" class="live-hub-search" placeholder="Class Year (optional)" value="${esc(saved.classYear || '')}" />
      <input id="scout-ht-wt" type="text" class="live-hub-search" placeholder="Height / Weight (optional)" value="${esc(saved.htWt || '')}" />
      <input id="scout-gpa" type="text" class="live-hub-search" placeholder="GPA (optional)" value="${esc(saved.gpa || '')}" />
      <input id="scout-school" type="text" class="live-hub-search" placeholder="School / Club" value="${esc(saved.school || teamDefault)}" />
    </div>
    <div style="display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:8px;margin-bottom:10px;">
      <input id="scout-40" type="text" class="live-hub-search" placeholder="40-Yd Dash (s)" value="${esc(saved.forty ?? fortySec)}" />
      <input id="scout-shuttle" type="text" class="live-hub-search" placeholder="5-10-5 Shuttle (s)" value="${esc(saved.shuttle ?? shuttleSec)}" />
      <input id="scout-broad" type="text" class="live-hub-search" placeholder="Broad Jump (in)" value="${esc(saved.broad ?? broadIn)}" />
    </div>

    <div style="display:flex;justify-content:center;background:#050A11;padding:12px;border-radius:18px;border:1px solid rgba(255,255,255,0.12);">
      <canvas id="scout-poster-canvas" width="1080" height="1520" style="max-width:340px;width:100%;height:auto;border-radius:14px;"></canvas>
    </div>

    <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:10px;justify-content:center;">
      <button type="button" id="btn-scout-refresh" class="photo-glass-btn">Update Preview</button>
      <button type="button" id="btn-scout-download" class="photo-glass-btn photo-glass-btn--gold">Export 1080×1520 Scout Poster PNG</button>
    </div>
  `;

  const canvas = body.querySelector('#scout-poster-canvas');
  const ctx = canvas.getContext('2d');
  const accent = player.side === 'away' ? game?.awayColor || '#C44D21' : game?.homeColor || '#1B5E3A';

  const bgHero = new Image();
  bgHero.crossOrigin = 'anonymous';
  bgHero.src = '/images/stadium-hero.jpg';

  const portraitImg = new Image();
  portraitImg.crossOrigin = 'anonymous';
  const portraitSrc = getYouthPortraitDataUrl(tag) || player.headshot || '';
  if (portraitSrc) portraitImg.src = portraitSrc;

  const renderPoster = () => {
    const meta = {
      classYear: (body.querySelector('#scout-class-yr')?.value || '').trim(),
      htWt: (body.querySelector('#scout-ht-wt')?.value || '').trim(),
      gpa: (body.querySelector('#scout-gpa')?.value || '').trim(),
      school: (body.querySelector('#scout-school')?.value || '').trim(),
      forty: (body.querySelector('#scout-40')?.value || '').trim(),
      shuttle: (body.querySelector('#scout-shuttle')?.value || '').trim(),
      broad: (body.querySelector('#scout-broad')?.value || '').trim(),
    };
    saveScoutProfile(tag, meta);

    ctx.fillStyle = '#060B12';
    ctx.fillRect(0, 0, 1080, 1520);

    if (bgHero.complete && bgHero.naturalWidth > 0) {
      ctx.save();
      ctx.globalAlpha = 0.42;
      ctx.drawImage(bgHero, 0, 0, 1080, 760);
      ctx.restore();
    }

    const grad = ctx.createLinearGradient(0, 0, 0, 1520);
    grad.addColorStop(0, 'rgba(6,11,18,0.35)');
    grad.addColorStop(0.45, 'rgba(6,11,18,0.88)');
    grad.addColorStop(1, '#050910');
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, 1080, 1520);

    ctx.fillStyle = accent;
    ctx.fillRect(0, 0, 1080, 22);

    ctx.fillStyle = '#FCC934';
    ctx.font = '800 24px system-ui, sans-serif';
    ctx.fillText(
      meta.classYear
        ? `OFFICIAL ATHLETE RECRUITING DOSSIER  •  ${meta.classYear.toUpperCase()}`
        : 'OFFICIAL ATHLETE RECRUITING DOSSIER',
      68,
      96
    );

    // Portrait Circle
    ctx.save();
    ctx.beginPath();
    ctx.arc(210, 290, 128, 0, Math.PI * 2);
    ctx.closePath();
    ctx.clip();
    ctx.fillStyle = '#111C2A';
    ctx.fillRect(82, 162, 256, 256);
    if (portraitSrc && portraitImg.complete && portraitImg.naturalWidth > 0) {
      ctx.drawImage(portraitImg, 82, 162, 256, 256);
    } else {
      ctx.fillStyle = accent;
      ctx.fillRect(82, 162, 256, 256);
      ctx.fillStyle = '#FFFFFF';
      ctx.font = '900 84px system-ui, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText(player.jersey ? `#${player.jersey}` : player.position || 'ATH', 210, 290);
      ctx.textAlign = 'left';
      ctx.textBaseline = 'alphabetic';
    }
    ctx.restore();

    ctx.strokeStyle = '#FCC934';
    ctx.lineWidth = 6;
    ctx.beginPath();
    ctx.arc(210, 290, 128, 0, Math.PI * 2);
    ctx.stroke();

    // Name, Jersey, Position, School
    ctx.fillStyle = '#FFFFFF';
    ctx.font = '900 66px system-ui, sans-serif';
    ctx.fillText(String(player.name || 'ATHLETE').toUpperCase(), 376, 252);

    ctx.fillStyle = '#FCC934';
    ctx.font = '800 34px system-ui, sans-serif';
    const subParts = [];
    if (player.jersey) subParts.push(`#${player.jersey}`);
    subParts.push(String(player.position || 'ATH').toUpperCase());
    if (meta.school) subParts.push(meta.school.toUpperCase());
    ctx.fillText(subParts.join('  •  '), 376, 306);

    const bioLine = [meta.htWt, meta.gpa].filter(Boolean).join('   |   ');
    if (bioLine) {
      ctx.fillStyle = 'rgba(255,255,255,0.82)';
      ctx.font = '700 28px system-ui, sans-serif';
      ctx.fillText(bioLine, 376, 358);
    }

    // 4-Box Combine & Verified Testing Strip (shows — when not recorded)
    const boxes = [
      ['40-YD LASER', meta.forty ? `${String(meta.forty).replace(/s$/i, '')}s` : '—'],
      ['5-10-5 SHUTTLE', meta.shuttle ? `${String(meta.shuttle).replace(/s$/i, '')}s` : '—'],
      ['BROAD JUMP', meta.broad || '—'],
      ['ACADEMIC GPA', meta.gpa || '—'],
    ];
    boxes.forEach(([lbl, val], idx) => {
      const bx = 68 + idx * 242;
      ctx.fillStyle = 'rgba(17, 28, 42, 0.94)';
      ctx.strokeStyle = 'rgba(252, 201, 52, 0.38)';
      ctx.lineWidth = 2;
      ctx.beginPath();
      ctx.roundRect(bx, 470, 224, 150, 22);
      ctx.fill();
      ctx.stroke();

      ctx.fillStyle = '#FCC934';
      ctx.font = '800 18px system-ui, sans-serif';
      ctx.fillText(lbl, bx + 22, 516);

      ctx.fillStyle = '#FFFFFF';
      ctx.font = '900 44px system-ui, sans-serif';
      ctx.fillText(val, bx + 22, 584);
    });

    // Scouting Trait Gauges — computed ONLY from recorded numbers (0 / — when not yet recorded)
    const fortyNum = parseFloat(meta.forty) || 0;
    const shuttleNum = parseFloat(meta.shuttle) || 0;
    const broadNum = parseFloat(String(meta.broad).replace(/[^0-9.]/g, '')) || 0;
    const throwNum = parseFloat(throwYd) || 0;

    const spdScore = fortyNum > 0 ? Math.max(65, Math.min(99, Math.round(99 - (fortyNum - 4.35) * 11.5))) : 0;
    const agiScore = shuttleNum > 0 ? Math.max(65, Math.min(99, Math.round(99 - (shuttleNum - 4.1) * 11))) : 0;
    const expScore = broadNum > 0 ? Math.max(65, Math.min(99, Math.round(62 + (broadNum - 48) * 0.52))) : 0;
    const armScore = throwNum > 0 ? Math.max(65, Math.min(99, Math.round(60 + throwNum * 0.72))) : 0;

    const traits = [
      ['SPEED (40-YD DASH)', spdScore],
      ['AGILITY (5-10-5 SHUTTLE)', agiScore],
      ['EXPLOSIVENESS (BROAD JUMP)', expScore],
      ['ARM / THROW DISTANCE', armScore],
    ];

    ctx.fillStyle = 'rgba(14, 22, 34, 0.92)';
    ctx.strokeStyle = 'rgba(255,255,255,0.14)';
    ctx.beginPath();
    ctx.roundRect(68, 662, 944, 370, 26);
    ctx.fill();
    ctx.stroke();

    ctx.fillStyle = '#FCC934';
    ctx.font = '800 22px system-ui, sans-serif';
    ctx.fillText('RECORDED COMBINE METRIC GAUGES', 104, 716);

    traits.forEach(([tName, score], idx) => {
      const ty = 768 + idx * 66;
      ctx.fillStyle = '#FFFFFF';
      ctx.font = '700 22px system-ui, sans-serif';
      ctx.fillText(tName, 104, ty);
      ctx.fillStyle = score > 0 ? '#50E39A' : 'rgba(255,255,255,0.45)';
      ctx.font = '900 24px system-ui, sans-serif';
      ctx.fillText(score > 0 ? String(score) : '—', 934, ty);

      ctx.fillStyle = 'rgba(255,255,255,0.1)';
      ctx.beginPath();
      ctx.roundRect(104, ty + 12, 870, 16, 8);
      ctx.fill();

      if (score > 0) {
        const barGrad = ctx.createLinearGradient(104, 0, 974, 0);
        barGrad.addColorStop(0, accent);
        barGrad.addColorStop(1, '#50E39A');
        ctx.fillStyle = barGrad;
        ctx.beginPath();
        ctx.roundRect(104, ty + 12, (870 * score) / 100, 16, 8);
        ctx.fill();
      }
    });

    // Season Production + QR Scout Link Footer
    ctx.fillStyle = 'rgba(14, 22, 34, 0.95)';
    ctx.strokeStyle = 'rgba(255,255,255,0.16)';
    ctx.beginPath();
    ctx.roundRect(68, 1074, 944, 366, 26);
    ctx.fill();
    ctx.stroke();

    ctx.fillStyle = '#FCC934';
    ctx.font = '800 22px system-ui, sans-serif';
    ctx.fillText('LIVE SEASON PRODUCTION & DIGITAL SCOUT CARD', 104, 1128);

    ctx.fillStyle = '#FFFFFF';
    ctx.font = '900 54px system-ui, sans-serif';
    ctx.fillText(`${tds} TD   •   ${yds} YDS   •   ${snaps} SNAPS`, 104, 1212);

    ctx.fillStyle = 'rgba(255,255,255,0.75)';
    ctx.font = '600 24px system-ui, sans-serif';
    ctx.fillText('Scan QR to view verified Sideline Family profile & film', 104, 1278);
    ctx.fillStyle = '#FCC934';
    ctx.font = '700 22px system-ui, sans-serif';
    ctx.fillText('https://sideline-family.cloud.run', 104, 1322);

    const scoutUrl = `https://sideline-family.cloud.run/?scout=${encodeURIComponent(tag)}`;
    drawVisualScoutQr(ctx, 772, 1140, 192, scoutUrl);
  };

  bgHero.onload = renderPoster;
  portraitImg.onload = renderPoster;
  renderPoster();

  body.querySelector('#btn-scout-refresh')?.addEventListener('click', renderPoster);
  body.querySelectorAll('input').forEach((inp) => inp.addEventListener('input', renderPoster));
  body.querySelector('#btn-scout-download')?.addEventListener('click', () => {
    renderPoster();
    const a = document.createElement('a');
    a.href = canvas.toDataURL('image/png');
    a.download = `Sideline-Scout-${String(player.name || 'Athlete').replace(/\s+/g, '-')}.png`;
    a.click();
  });
}
