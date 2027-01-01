import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { isDivision2Team } from './src/d2Schools.js';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const firebaseConfigPath = path.join(__dirname, 'firebase-applet-config.json');
const firebaseConfig = JSON.parse(fs.readFileSync(firebaseConfigPath, 'utf8'));
const firebaseConfigModuleJs = `export default ${JSON.stringify(firebaseConfig, null, 2)};\n`;

const publicDir = path.join(__dirname, 'public');
const srcDir = path.join(__dirname, 'src');

const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.webmanifest': 'application/manifest+json; charset=utf-8',
  '.apk': 'application/vnd.android.package-archive',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.webp': 'image/webp',
  '.mp4': 'video/mp4',
  '.ics': 'text/calendar; charset=utf-8',
  '.ico': 'image/x-icon',
};

// --- In-Memory Cache for Pro (NFL) & NCAA D1-D3 Teams and Rosters ---
let cachedTeamsDirectory = null;
let cachedTeamsExpiresAt = 0;
const rosterCache = new Map(); // key: `${league}:${teamId}` -> { expiresAt, payload }
const tournamentRooms = new Map(); // key: code (4-10 uppercase alphanumeric) -> { writeToken, updatedAt, tournament }
const TOURNAMENT_ROOM_TTL_MS = 48 * 60 * 60 * 1000;

function pruneTournamentRooms() {
  const now = Date.now();
  for (const [key, val] of tournamentRooms.entries()) {
    if (!val || now - (val.updatedAt || 0) > TOURNAMENT_ROOM_TTL_MS) {
      tournamentRooms.delete(key);
    }
  }
  while (tournamentRooms.size > 400) {
    const oldestKey = tournamentRooms.keys().next().value;
    if (!oldestKey) break;
    tournamentRooms.delete(oldestKey);
  }
}

const pressBoxRooms = new Map(); // key: roomCode (4-10 uppercase alphanumeric) -> { updatedAt, matchupLabel, spotters: Map, events: [] }
const PRESS_BOX_TTL_MS = 48 * 60 * 60 * 1000;

function prunePressBoxRooms() {
  const now = Date.now();
  for (const [key, val] of pressBoxRooms.entries()) {
    if (!val || now - (val.updatedAt || 0) > PRESS_BOX_TTL_MS) {
      pressBoxRooms.delete(key);
    }
  }
  while (pressBoxRooms.size > 400) {
    const oldestKey = pressBoxRooms.keys().next().value;
    if (!oldestKey) break;
    pressBoxRooms.delete(oldestKey);
  }
}

function summarizePressBoxEvents(events) {
  const byAthlete = new Map();
  for (const ev of events || []) {
    if (!ev || !ev.athlete) continue;
    const key = `${ev.side || 'home'}::${ev.athlete}`;
    if (!byAthlete.has(key)) {
      byAthlete.set(key, {
        side: ev.side === 'away' ? 'away' : 'home',
        athlete: ev.athlete,
        rushCar: 0,
        rushYds: 0,
        rec: 0,
        recYds: 0,
        tds: 0,
        tackles: 0,
        flagPulls: 0,
        tfl: 0,
        sacks: 0,
        pbu: 0,
        ints: 0,
        forcedFumbles: 0,
      });
    }
    const row = byAthlete.get(key);
    const yds = Number(ev.yards || 0);
    switch (ev.statType) {
      case 'rush':
        row.rushCar += 1;
        row.rushYds += yds;
        break;
      case 'rec':
        row.rec += 1;
        row.recYds += yds;
        break;
      case 'td':
        row.tds += 1;
        break;
      case 'tackle':
        row.tackles += 1;
        break;
      case 'flag_pull':
        row.flagPulls += 1;
        break;
      case 'tfl':
        row.tackles += 1;
        row.tfl += 1;
        break;
      case 'sack':
        row.tackles += 1;
        row.tfl += 1;
        row.sacks += 1;
        break;
      case 'pbu':
        row.pbu += 1;
        break;
      case 'int':
        row.ints += 1;
        break;
      case 'ff':
        row.forcedFumbles += 1;
        break;
      default:
        break;
    }
  }
  return [...byAthlete.values()];
}

// V6.0 Major Stores: Athlete Recruiting Vault, League Commissioner Portal & Dual-Wrist Referee Crew Sync
function clampIntServer(val, lo, hi, fallback) {
  const n = Number(val);
  return Number.isFinite(n) ? Math.max(lo, Math.min(hi, Math.trunc(n))) : fallback;
}

const athleteVaultProfiles = new Map(); // code -> { writeToken, updatedAt, profile }
const leagueCommissionerHubs = new Map(); // code -> { commissionerToken, updatedAt, leagueName, divisionLabel, seasonYear, games: [] }
const refCrewRooms = new Map(); // 6-digit pin -> { seq, updatedAt, officials: Map, state, signal }

function pruneV6Stores() {
  const now = Date.now();
  const longTtl = 14 * 24 * 60 * 60 * 1000;
  const refTtl = 24 * 60 * 60 * 1000;
  for (const [k, v] of athleteVaultProfiles.entries()) {
    if (!v || now - (v.updatedAt || 0) > longTtl) athleteVaultProfiles.delete(k);
  }
  while (athleteVaultProfiles.size > 500) {
    const first = athleteVaultProfiles.keys().next().value;
    if (!first) break;
    athleteVaultProfiles.delete(first);
  }
  for (const [k, v] of leagueCommissionerHubs.entries()) {
    if (!v || now - (v.updatedAt || 0) > longTtl) leagueCommissionerHubs.delete(k);
  }
  while (leagueCommissionerHubs.size > 300) {
    const first = leagueCommissionerHubs.keys().next().value;
    if (!first) break;
    leagueCommissionerHubs.delete(first);
  }
  for (const [k, v] of refCrewRooms.entries()) {
    if (!v || now - (v.updatedAt || 0) > refTtl) refCrewRooms.delete(k);
  }
  while (refCrewRooms.size > 400) {
    const first = refCrewRooms.keys().next().value;
    if (!first) break;
    refCrewRooms.delete(first);
  }
}

// V7.0 Major Store: Silent Coach-to-Wrist Huddle Play-Caller (/api/wrist-playcall)
const wristPlaycallRooms = new Map(); // 6-digit pin -> { seq, updatedAt, currentCall, history: [] }

function pruneV7Stores() {
  const now = Date.now();
  const ttl = 24 * 60 * 60 * 1000;
  for (const [k, v] of wristPlaycallRooms.entries()) {
    if (!v || now - (v.updatedAt || 0) > ttl) wristPlaycallRooms.delete(k);
  }
  while (wristPlaycallRooms.size > 400) {
    const first = wristPlaycallRooms.keys().next().value;
    if (!first) break;
    wristPlaycallRooms.delete(first);
  }
}

function computeLeaguePortalStandings(games) {
  const teams = new Map();
  const performers = new Map();
  for (const g of games || []) {
    if (!g || !g.awayName || !g.homeName) continue;
    const as = Number(g.awayScore);
    const hs = Number(g.homeScore);
    if (!Number.isFinite(as) || !Number.isFinite(hs)) continue;
    for (const nm of [g.awayName, g.homeName]) {
      if (!teams.has(nm)) {
        teams.set(nm, { team: nm, w: 0, l: 0, t: 0, gp: 0, pf: 0, pa: 0, diff: 0 });
      }
    }
    const a = teams.get(g.awayName);
    const h = teams.get(g.homeName);
    a.gp += 1;
    h.gp += 1;
    a.pf += as;
    a.pa += hs;
    a.diff = a.pf - a.pa;
    h.pf += hs;
    h.pa += as;
    h.diff = h.pf - h.pa;
    if (as > hs) {
      a.w += 1;
      h.l += 1;
    } else if (hs > as) {
      h.w += 1;
      a.l += 1;
    } else {
      a.t += 1;
      h.t += 1;
    }
    if (g.mvpPlayer) {
      const pKey = `${g.mvpPlayer} (${g.mvpTeam || ''})`.trim();
      performers.set(pKey, (performers.get(pKey) || 0) + 1);
    }
  }
  const standings = [...teams.values()].sort((x, y) => {
    const px = x.w * 2 + x.t;
    const py = y.w * 2 + y.t;
    if (py !== px) return py - px;
    if (y.diff !== x.diff) return y.diff - x.diff;
    if (y.pf !== x.pf) return y.pf - x.pf;
    return x.team.localeCompare(y.team);
  });
  const topPerformers = [...performers.entries()]
    .map(([label, awards]) => ({ label, awards }))
    .sort((a, b) => b.awards - a.awards)
    .slice(0, 12);
  return { standings, topPerformers };
}

function normalizeHex(raw, fallback = '#1B5E3A') {
  const cleaned = String(raw || '').replace(/^#/, '').trim();
  if (/^[0-9a-fA-F]{6}$/.test(cleaned)) {
    return `#${cleaned.toUpperCase()}`;
  }
  return fallback;
}

function extractTeamsArray(espnJson) {
  try {
    const rawList = espnJson?.sports?.[0]?.leagues?.[0]?.teams;
    if (!Array.isArray(rawList)) return [];
    return rawList.map((entry) => entry?.team || entry).filter((t) => t && t.id);
  } catch {
    return [];
  }
}

async function fetchJsonWithTimeout(url, timeoutMs = 9000) {
  const ctrl = new AbortController();
  const timer = setTimeout(() => ctrl.abort(), timeoutMs);
  try {
    const resp = await fetch(url, {
      signal: ctrl.signal,
      headers: {
        Accept: 'application/json',
        'User-Agent': 'SidelineFamilyScorekeeper/1.0',
      },
    });
    if (!resp.ok) throw new Error(`Upstream HTTP ${resp.status}`);
    return await resp.json();
  } finally {
    clearTimeout(timer);
  }
}

async function loadAllProAndCollegeTeams() {
  const now = Date.now();
  if (cachedTeamsDirectory && now < cachedTeamsExpiresAt) {
    return cachedTeamsDirectory;
  }

  const [nflJson, fbsJson, fcsJson, allCfbJson] = await Promise.all([
    fetchJsonWithTimeout('https://site.api.espn.com/apis/site/v2/sports/football/nfl/teams?limit=100'),
    fetchJsonWithTimeout(
      'https://site.api.espn.com/apis/site/v2/sports/football/college-football/teams?groups=80&limit=300'
    ),
    fetchJsonWithTimeout(
      'https://site.api.espn.com/apis/site/v2/sports/football/college-football/teams?groups=81&limit=300'
    ),
    fetchJsonWithTimeout(
      'https://site.api.espn.com/apis/site/v2/sports/football/college-football/teams?limit=1000'
    ),
  ]);

  const fbsIds = new Set(extractTeamsArray(fbsJson).map((t) => String(t.id)));
  const fcsIds = new Set(extractTeamsArray(fcsJson).map((t) => String(t.id)));

  const directory = [];

  for (const t of extractTeamsArray(nflJson)) {
    directory.push({
      id: String(t.id),
      league: 'nfl',
      division: 'nfl',
      divisionLabel: 'Pro (NFL)',
      ruleLevelId: 'pro_nfl',
      displayName: t.displayName || `${t.location || ''} ${t.name || ''}`.trim(),
      shortName: t.shortDisplayName || t.name || t.displayName || 'NFL Team',
      abbreviation: t.abbreviation || '',
      location: t.location || '',
      mascot: t.name || '',
      color: normalizeHex(t.color, '#1E3A5F'),
      alternateColor: normalizeHex(t.alternateColor, '#C44D21'),
      logo: t.logos?.[0]?.href || '',
    });
  }

  for (const t of extractTeamsArray(allCfbJson)) {
    const idStr = String(t.id);
    let division = 'd3';
    let divisionLabel = 'NCAA Division III';
    if (fbsIds.has(idStr)) {
      division = 'd1_fbs';
      divisionLabel = 'NCAA D1 (FBS)';
    } else if (fcsIds.has(idStr)) {
      division = 'd1_fcs';
      divisionLabel = 'NCAA D1 (FCS)';
    } else if (isDivision2Team(t)) {
      division = 'd2';
      divisionLabel = 'NCAA Division II';
    }

    directory.push({
      id: idStr,
      league: 'college-football',
      division,
      divisionLabel,
      ruleLevelId: 'college',
      displayName: t.displayName || `${t.location || ''} ${t.name || ''}`.trim(),
      shortName: t.shortDisplayName || t.location || t.displayName || 'College Team',
      abbreviation: t.abbreviation || '',
      location: t.location || '',
      mascot: t.name || '',
      color: normalizeHex(t.color, '#1B5E3A'),
      alternateColor: normalizeHex(t.alternateColor, '#C44D21'),
      logo: t.logos?.[0]?.href || '',
    });
  }

  directory.sort((a, b) => a.displayName.localeCompare(b.displayName));
  cachedTeamsDirectory = directory;
  cachedTeamsExpiresAt = now + 6 * 60 * 60 * 1000; // 6 hours
  return directory;
}

function normalizeUnitName(rawGroup) {
  const g = String(rawGroup || '').toLowerCase();
  if (g.includes('off')) return 'Offense';
  if (g.includes('def')) return 'Defense';
  if (g.includes('spec') || g.includes('kick') || g.includes('punt')) return 'Special Teams';
  return 'Roster';
}

function inferUnitFromPosition(pos) {
  const p = String(pos || '').toUpperCase();
  if (['QB', 'RB', 'FB', 'WR', 'TE', 'OL', 'OT', 'OG', 'C', 'G', 'T'].includes(p)) return 'Offense';
  if (['DL', 'DE', 'DT', 'NT', 'EDGE', 'LB', 'ILB', 'OLB', 'MLB', 'DB', 'CB', 'S', 'FS', 'SS', 'SAF'].includes(p))
    return 'Defense';
  if (['K', 'PK', 'P', 'LS', 'KR', 'PR'].includes(p)) return 'Special Teams';
  return 'Roster';
}

function resolveEspnHeadshot(athleteObj, league = 'nfl', idFallback = '') {
  if (!athleteObj) return '';
  const direct =
    typeof athleteObj.headshot === 'string'
      ? athleteObj.headshot
      : athleteObj.headshot?.href || '';
  if (direct) return String(direct);
  const id = String(athleteObj.id || idFallback || '');
  if (/^[0-9]+$/.test(id)) {
    const sportPath = league === 'college-football' ? 'college-football' : 'nfl';
    return `https://a.espncdn.com/i/headshots/${sportPath}/players/full/${id}.png`;
  }
  return '';
}

function resolveEspnTeamLogo(teamObj, league = 'nfl') {
  if (!teamObj) return '';
  const href = teamObj.logo || teamObj.logos?.[0]?.href || '';
  if (href) return String(href);
  const abbr = String(teamObj.abbreviation || '').toLowerCase();
  const id = String(teamObj.id || '');
  if (league === 'nfl' && abbr) {
    return `https://a.espncdn.com/i/teamlogos/nfl/500/${abbr}.png`;
  }
  if (id) {
    return `https://a.espncdn.com/i/teamlogos/ncaa/500/${id}.png`;
  }
  return '';
}

function parseAthletesFromRosterJson(data, league = 'nfl') {
  const rawAthletes = data?.athletes || data?.team?.athletes || [];
  const players = [];
  const seen = new Set();

  const pushPlayer = (item, unitHint = '') => {
    if (!item || typeof item !== 'object') return;
    const name = String(item.fullName || item.displayName || item.shortName || '').trim();
    if (!name) return;
    const id = String(item.id || `${name}_${item.jersey || ''}`);
    if (seen.has(id)) return;
    seen.add(id);

    const pos =
      item.position?.abbreviation ||
      item.position?.shortName ||
      item.position?.name ||
      'ATH';
    const jersey = item.jersey != null ? String(item.jersey).trim() : '';
    const unit = unitHint ? normalizeUnitName(unitHint) : inferUnitFromPosition(pos);
    const year = item.experience?.abbreviation || item.experience?.displayValue || '';

    players.push({
      id,
      name,
      jersey,
      position: String(pos).toUpperCase().slice(0, 10),
      unit,
      year: String(year),
      headshot: resolveEspnHeadshot(item, league, id),
    });
  };

  for (const entry of rawAthletes) {
    if (Array.isArray(entry?.items)) {
      const groupName = entry.position || entry.displayName || '';
      for (const item of entry.items) {
        pushPlayer(item, groupName);
      }
    } else {
      pushPlayer(entry);
    }
  }

  return players;
}

function extractPlayersFromGameSummary(summaryJson, targetTeamId, league = 'college-football') {
  const players = [];
  const seen = new Set();

  const addCandidate = (athleteObj, posFallback = 'ATH') => {
    if (!athleteObj) return;
    const name = String(athleteObj.displayName || athleteObj.fullName || athleteObj.shortName || '').trim();
    if (!name) return;
    const key = String(athleteObj.id || name);
    if (seen.has(key)) return;
    seen.add(key);

    const jersey = athleteObj.jersey != null ? String(athleteObj.jersey).trim() : '';
    const pos = String(
      athleteObj.position?.abbreviation || posFallback || 'ATH'
    )
      .toUpperCase()
      .slice(0, 10);

    players.push({
      id: key,
      name,
      jersey,
      position: pos,
      unit: inferUnitFromPosition(pos),
      year: '',
      headshot: resolveEspnHeadshot(athleteObj, league, key),
    });
  };

  const catToPos = {
    passing: 'QB',
    rushing: 'RB',
    receiving: 'WR',
    defensive: 'DEF',
    interceptions: 'DB',
    kicking: 'K',
    punting: 'P',
    kickReturns: 'KR',
    puntReturns: 'PR',
  };

  for (const teamBlock of summaryJson?.boxscore?.players || []) {
    if (String(teamBlock?.team?.id || '') !== String(targetTeamId)) continue;
    for (const statGroup of teamBlock?.statistics || []) {
      const fallbackPos = catToPos[statGroup?.name] || 'ATH';
      for (const row of statGroup?.athletes || []) {
        addCandidate(row?.athlete, fallbackPos);
      }
    }
  }

  for (const leaderBlock of summaryJson?.leaders || []) {
    if (String(leaderBlock?.team?.id || '') !== String(targetTeamId)) continue;
    for (const cat of leaderBlock?.leaders || []) {
      const fallbackPos = catToPos[cat?.name] || 'ATH';
      for (const l of cat?.leaders || []) {
        addCandidate(l?.athlete, fallbackPos);
      }
    }
  }

  return players;
}

const POSITION_SORT_RANK = {
  QB: 1,
  RB: 2,
  FB: 3,
  WR: 4,
  TE: 5,
  OL: 6,
  OT: 6,
  OG: 6,
  C: 6,
  DL: 7,
  DE: 7,
  DT: 7,
  EDGE: 7,
  LB: 8,
  DB: 9,
  CB: 9,
  S: 9,
  K: 10,
  PK: 10,
  P: 11,
  LS: 12,
};

function sortRosterPlayers(players) {
  return [...players].sort((a, b) => {
    const ra = POSITION_SORT_RANK[a.position] || 99;
    const rb = POSITION_SORT_RANK[b.position] || 99;
    if (ra !== rb) return ra - rb;
    const ja = Number.parseInt(a.jersey, 10);
    const jb = Number.parseInt(b.jersey, 10);
    if (!Number.isNaN(ja) && !Number.isNaN(jb) && ja !== jb) return ja - jb;
    return a.name.localeCompare(b.name);
  });
}

async function loadTeamRoster(league, teamId) {
  const cacheKey = `${league}:${teamId}`;
  const now = Date.now();
  const hit = rosterCache.get(cacheKey);
  if (hit && now < hit.expiresAt) {
    return hit.payload;
  }

  // Stage 1: Primary ESPN Team Roster endpoint
  let rosterJson = null;
  try {
    rosterJson = await fetchJsonWithTimeout(
      `https://site.api.espn.com/apis/site/v2/sports/football/${league}/teams/${teamId}/roster?limit=500`
    );
  } catch {
    rosterJson = null;
  }

  let players = rosterJson ? parseAthletesFromRosterJson(rosterJson, league) : [];
  let sourceNote = 'Official Active Roster';
  let teamMeta = rosterJson?.team || null;

  // Stage 2: Fallback to ?enable=roster if Stage 1 was empty
  if (players.length === 0) {
    try {
      const teamWithRoster = await fetchJsonWithTimeout(
        `https://site.api.espn.com/apis/site/v2/sports/football/${league}/teams/${teamId}?enable=roster`
      );
      teamMeta = teamMeta || teamWithRoster?.team || null;
      players = parseAthletesFromRosterJson(teamWithRoster, league);
    } catch {
      // Proceed to Stage 3
    }
  }

  // Stage 3 (D2/D3 Small-College Deep Boxscore Fallback): extract active game participants
  // from recent completed games on the school's schedule when full table is unpublished.
  if (players.length === 0 && league === 'college-football') {
    try {
      const schedJson = await fetchJsonWithTimeout(
        `https://site.api.espn.com/apis/site/v2/sports/football/college-football/teams/${teamId}/schedule`
      );
      teamMeta = teamMeta || schedJson?.team || null;
      const events = Array.isArray(schedJson?.events) ? schedJson.events : [];
      const completedIds = events
        .filter((ev) => ev?.competitions?.[0]?.status?.type?.completed)
        .map((ev) => String(ev.id))
        .slice(-3)
        .reverse();

      const merged = new Map();
      for (const evId of completedIds) {
        try {
          const sumJson = await fetchJsonWithTimeout(
            `https://site.api.espn.com/apis/site/v2/sports/football/college-football/summary?event=${evId}`
          );
          for (const pl of extractPlayersFromGameSummary(sumJson, teamId, league)) {
            if (!merged.has(pl.name)) merged.set(pl.name, pl);
          }
        } catch {
          // Continue checking remaining games
        }
      }
      players = Array.from(merged.values());
      if (players.length > 0) {
        sourceNote = 'Active Season Game Participants (Boxscore Roster)';
      }
    } catch {
      // Handled gracefully by client with Quick Paste option
    }
  }

  const payload = {
    league,
    teamId: String(teamId),
    teamName: teamMeta?.displayName || teamMeta?.name || '',
    players: sortRosterPlayers(players),
    sourceNote,
  };

  rosterCache.set(cacheKey, {
    expiresAt: now + 60 * 60 * 1000,
    payload,
  });
  return payload;
}

function sendJson(res, statusCode, obj) {
  res.writeHead(statusCode, {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'public, max-age=120',
    'X-Content-Type-Options': 'nosniff',
  });
  res.end(JSON.stringify(obj));
}

function sendFile(res, filePath) {
  fs.readFile(filePath, (err, content) => {
    if (err) {
      res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
      res.end('Not Found');
      return;
    }
    const ext = path.extname(filePath).toLowerCase();
    const base = path.basename(filePath);
    const contentType = MIME_TYPES[ext] || 'application/octet-stream';
    const noCache = ext === '.html' || base === 'sw.js' || base === 'assetlinks.json';
    const headers = {
      'Content-Type': contentType,
      'Cache-Control': noCache ? 'no-cache' : 'public, max-age=300',
      'X-Content-Type-Options': 'nosniff',
    };
    if (ext === '.apk') {
      headers['Content-Disposition'] = `attachment; filename="${base}"`;
      headers['Content-Length'] = String(content.length);
    }
    res.writeHead(200, headers);
    res.end(content);
  });
}

function safeResolve(baseDir, relPath) {
  const resolved = path.resolve(baseDir, '.' + relPath);
  if (resolved !== baseDir && !resolved.startsWith(baseDir + path.sep)) {
    return null;
  }
  return resolved;
}

function resolveBallOn100FromPossText(possText, awayAbbr, homeAbbr, fallbackYard, possSide) {
  const clean = String(possText || '').trim();
  if (clean === '50') return 50;
  if (clean) {
    const parts = clean.split(/\s+/);
    if (parts.length === 2) {
      const yd = parseInt(parts[1], 10) || 0;
      if (yd >= 1 && yd <= 50) {
        if (parts[0].toUpperCase() === String(awayAbbr || '').toUpperCase()) return yd;
        if (parts[0].toUpperCase() === String(homeAbbr || '').toUpperCase()) return 100 - yd;
      }
    }
  }
  if (fallbackYard >= 1 && fallbackYard <= 99) return fallbackYard;
  return possSide === 'away' ? 25 : 75;
}

function parseClockToSeconds(disp) {
  const clean = String(disp || '').trim();
  if (!clean) return 0;
  const parts = clean.split(':');
  if (parts.length === 2) {
    const m = parseInt(parts[0], 10) || 0;
    const s = parseInt(parts[1], 10) || 0;
    return Math.max(0, m * 60 + s);
  }
  return Math.max(0, parseInt(clean, 10) || 0);
}

function extractEventTopLeaders(comp, awayObj, homeObj, league) {
  const out = [];
  const seen = new Set();
  const pushFromCats = (cats, fallbackAbbrev = '') => {
    if (!Array.isArray(cats)) return;
    for (const cat of cats) {
      const top = cat?.leaders?.[0];
      const ath = top?.athlete;
      if (!top || !ath) continue;
      const name = String(ath.shortName || ath.displayName || '').trim();
      const val = String(top.displayValue || '').trim();
      if (!name || !val) continue;
      const key = `${cat.name || ''}_${ath.id || name}`;
      if (seen.has(key)) continue;
      seen.add(key);
      out.push({
        category: String(cat.shortDisplayName || cat.displayName || cat.name || 'Leader').slice(0, 18),
        name,
        jersey: ath.jersey ? String(ath.jersey) : '',
        position: String(ath.position?.abbreviation || '').slice(0, 6),
        teamAbbrev: String(ath.team?.abbreviation || fallbackAbbrev || ''),
        displayValue: val,
        headshot: resolveEspnHeadshot(ath, league),
      });
      if (out.length >= 4) return;
    }
  };
  pushFromCats(comp?.leaders, '');
  if (out.length < 3) {
    pushFromCats(awayObj?.leaders, awayObj?.team?.abbreviation || '');
    pushFromCats(homeObj?.leaders, homeObj?.team?.abbreviation || '');
  }
  return out.slice(0, 3);
}

function parseEspnScoreboardEvents(root, league, ruleLevelId) {
  const events = Array.isArray(root?.events) ? root.events : [];
  const out = [];
  for (const ev of events) {
    const comp = ev?.competitions?.[0];
    const competitors = Array.isArray(comp?.competitors) ? comp.competitors : [];
    if (!ev?.id || competitors.length < 2) continue;
    const awayObj = competitors.find((c) => c.homeAway === 'away') || competitors[0];
    const homeObj = competitors.find((c) => c.homeAway === 'home') || competitors[1];
    const awayTeam = awayObj?.team || {};
    const homeTeam = homeObj?.team || {};

    const awayId = String(awayTeam.id || '');
    const homeId = String(homeTeam.id || '');
    const awayAbbr = awayTeam.abbreviation || 'AWY';
    const homeAbbr = homeTeam.abbreviation || 'HOM';
    const status = ev.status || comp.status || {};
    const stType = status.type || {};
    const state = stType.state || 'pre';
    const statusDetail = stType.shortDetail || stType.detail || '';
    const isHalftime =
      String(stType.name || '').toUpperCase().includes('HALFTIME') ||
      statusDetail.toLowerCase().includes('halftime');

    const awayRawRank = Number(awayObj?.curatedRank?.current || 99);
    const homeRawRank = Number(homeObj?.curatedRank?.current || 99);
    const awayRank = awayRawRank >= 1 && awayRawRank <= 25 ? awayRawRank : 0;
    const homeRank = homeRawRank >= 1 && homeRawRank <= 25 ? homeRawRank : 0;

    const sit = comp.situation || null;
    let possessionSide = 'away';
    let down = 1;
    let yardsToGo = 10;
    let ballOn100 = 25;
    let awayTimeouts = 3;
    let homeTimeouts = 3;
    let lastPlayId = '';
    let lastPlayText = '';
    let possessionText = '';
    let isRedZone = false;

    if (sit) {
      if (String(sit.possession || '') === homeId) possessionSide = 'home';
      else if (String(sit.possession || '') === awayId) possessionSide = 'away';
      down = sit.down >= 1 && sit.down <= 4 ? sit.down : 1;
      yardsToGo = sit.distance >= 1 && sit.distance <= 99 ? sit.distance : 10;
      awayTimeouts = Math.max(0, Math.min(3, Number(sit.awayTimeouts ?? 3)));
      homeTimeouts = Math.max(0, Math.min(3, Number(sit.homeTimeouts ?? 3)));
      possessionText = String(sit.possessionText || '').trim();
      ballOn100 = resolveBallOn100FromPossText(
        possessionText,
        awayAbbr,
        homeAbbr,
        Number(sit.yardLine || 25),
        possessionSide
      );
      lastPlayId = String(sit.lastPlay?.id || '');
      lastPlayText = String(sit.lastPlay?.text || '').trim();
      isRedZone =
        Boolean(sit.isRedZone) ||
        (state === 'in' &&
          ((possessionSide === 'away' && ballOn100 >= 80) ||
            (possessionSide === 'home' && ballOn100 <= 20)));
    }

    const broadcast =
      comp?.broadcasts?.[0]?.names?.[0] ||
      comp?.geoBroadcasts?.[0]?.media?.shortName ||
      '';
    const oddsObj = comp?.odds?.[0] || null;
    const oddsDetails = String(oddsObj?.details || '').trim();
    const overUnder = oddsObj?.overUnder ? Number(oddsObj.overUnder) : 0;
    const venue = String(comp?.venue?.fullName || '').trim();
    const venueCity = String(comp?.venue?.address?.city || '').trim();
    const venueState = String(comp?.venue?.address?.state || '').trim();
    const venueIndoor = Boolean(comp?.venue?.indoor);
    const eventHeadline = String(
      comp?.notes?.[0]?.headline || ev?.notes?.[0]?.headline || ''
    ).trim();
    const seasonType = Number(ev?.season?.type || root?.season?.type || 2);
    const weekNumber = Number(ev?.week?.number || root?.week?.number || 0);

    out.push({
      eventId: String(ev.id),
      league,
      ruleLevelId,
      shortTitle: ev.shortName || `${awayAbbr} @ ${homeAbbr}`,
      eventHeadline,
      seasonType,
      weekNumber,
      kickoffIso: String(ev.date || ''),
      state,
      statusDetail,
      isHalftime,
      isRedZone,
      broadcast: String(broadcast),
      oddsDetails,
      overUnder,
      venue,
      venueCity,
      venueState,
      venueIndoor,
      possessionText,
      awayTeamId: awayId,
      awayName: awayTeam.shortDisplayName || awayTeam.name || awayTeam.displayName || 'Away',
      awayDisplayName: awayTeam.displayName || awayTeam.shortDisplayName || 'Away',
      awayAbbrev: awayAbbr,
      awayColorHex: normalizeHex(awayTeam.color, '#C44D21'),
      awayLogo: resolveEspnTeamLogo(awayTeam, league),
      awayRecord: String(awayObj?.records?.[0]?.summary || ''),
      awayRank,
      awayScore: parseInt(awayObj.score || '0', 10) || 0,
      awayLinescores: Array.isArray(awayObj.linescores)
        ? awayObj.linescores.map((ls) => Math.round(Number(ls?.value || 0)))
        : [],
      homeTeamId: homeId,
      homeName: homeTeam.shortDisplayName || homeTeam.name || homeTeam.displayName || 'Home',
      homeDisplayName: homeTeam.displayName || homeTeam.shortDisplayName || 'Home',
      homeAbbrev: homeAbbr,
      homeColorHex: normalizeHex(homeTeam.color, '#1B5E3A'),
      homeLogo: resolveEspnTeamLogo(homeTeam, league),
      homeRecord: String(homeObj?.records?.[0]?.summary || ''),
      homeRank,
      homeScore: parseInt(homeObj.score || '0', 10) || 0,
      homeLinescores: Array.isArray(homeObj.linescores)
        ? homeObj.linescores.map((ls) => Math.round(Number(ls?.value || 0)))
        : [],
      period: Math.max(1, Number(status.period || 1)),
      clockSeconds: parseClockToSeconds(status.displayClock || '15:00'),
      possessionSide,
      down,
      yardsToGo,
      ballOn100,
      awayTimeouts,
      homeTimeouts,
      lastPlayId,
      lastPlayText,
      leaders: extractEventTopLeaders(comp, awayObj, homeObj, league),
    });
  }
  return out;
}

const bleacherCastRooms = new Map(); // roomCode -> { writeToken, updatedAt, gameState, reactions, picks }
const weatherCache = new Map(); // key -> { expiresAt, payload }
const hubCache = new Map(); // key -> { expiresAt, payload }

async function fetchNflStandingsHub() {
  const hit = hubCache.get('nfl_standings');
  if (hit && Date.now() < hit.expiresAt) return hit.payload;

  const json = await fetchJsonWithTimeout(
    'https://site.api.espn.com/apis/v2/sports/football/nfl/standings',
    9000
  );
  const conferences = [];
  const parseEntries = (entries, confName, divName = '') => {
    if (!Array.isArray(entries)) return [];
    const list = [];
    for (const e of entries) {
      const t = e?.team;
      if (!t) continue;
      const statMap = {};
      for (const s of e?.stats || []) {
        if (s?.name) {
          statMap[s.name] = s.displayValue ?? s.value ?? '';
          statMap[`${s.name}_num`] = Number(s.value ?? 0);
        }
      }
      const wins = Math.round(Number(statMap.wins_num || 0));
      const losses = Math.round(Number(statMap.losses_num || 0));
      const ties = Math.round(Number(statMap.ties_num || 0));
      const seed = Math.round(Number(statMap.playoffSeed_num || 0));
      const pf = Math.round(Number(statMap.pointsFor_num || 0));
      const pa = Math.round(Number(statMap.pointsAgainst_num || 0));
      const diff = pf - pa;
      const totalGames = wins + losses + ties;
      const winPctNum =
        Number.isFinite(statMap.winPercent_num) && totalGames > 0 && statMap.winPercent_num > 0
          ? Number(statMap.winPercent_num)
          : totalGames > 0
            ? (wins + 0.5 * ties) / totalGames
            : 0;
      const clincher = String(statMap.clincher || e?.note?.description || t?.clincher || '')
        .trim()
        .toLowerCase();
      list.push({
        conference: confName,
        division: divName,
        seed,
        clincher,
        teamId: String(t.id || ''),
        name: t.displayName || t.shortDisplayName || t.name || 'Team',
        shortName: t.shortDisplayName || t.name || 'Team',
        abbrev: t.abbreviation || '',
        logo: resolveEspnTeamLogo(t, 'nfl'),
        colorHex: normalizeHex(t.color, '#1E3A5F'),
        wins,
        losses,
        ties,
        record:
          statMap.overall ||
          (ties > 0 ? `${wins}-${losses}-${ties}` : `${wins}-${losses}`),
        winPct: String(statMap.winPercent || (totalGames > 0 ? winPctNum.toFixed(3).replace(/^0/, '') : '.000')),
        winPctNum,
        pf,
        pa,
        diffNum: diff,
        diff: (diff >= 0 ? `+${diff}` : String(diff)),
        streak: String(statMap.streak || ''),
      });
    }
    list.sort((a, b) => {
      if (a.seed > 0 && b.seed > 0 && a.seed !== b.seed) return a.seed - b.seed;
      if (b.wins !== a.wins) return b.wins - a.wins;
      return a.losses - b.losses;
    });
    return list;
  };

  for (const conf of json?.children || []) {
    const confLabel = conf?.abbreviation || conf?.shortName || conf?.name || 'NFL';
    let teams = [];
    if (Array.isArray(conf?.children) && conf.children.length > 0) {
      for (const div of conf.children) {
        teams.push(...parseEntries(div?.standings?.entries, confLabel, div?.name || ''));
      }
    } else {
      teams = parseEntries(conf?.standings?.entries, confLabel, '');
    }
    teams.sort((a, b) => {
      if (a.seed > 0 && b.seed > 0 && a.seed !== b.seed) return a.seed - b.seed;
      if (b.wins !== a.wins) return b.wins - a.wins;
      return a.losses - b.losses;
    });
    conferences.push({ conference: confLabel, teams });
  }

  hubCache.set('nfl_standings', { expiresAt: Date.now() + 5 * 60 * 1000, payload: conferences });
  return conferences;
}

async function fetchCfbRankingsHub() {
  const hit = hubCache.get('cfb_rankings');
  if (hit && Date.now() < hit.expiresAt) return hit.payload;

  const json = await fetchJsonWithTimeout(
    'https://site.api.espn.com/apis/site/v2/sports/football/college-football/rankings',
    9000
  );
  const polls = Array.isArray(json?.rankings) ? json.rankings : [];
  const primary =
    polls.find((p) => Array.isArray(p?.ranks) && p.ranks.length > 0) || polls[0] || {};
  const ranks = (primary?.ranks || []).slice(0, 25).map((r) => {
    const t = r?.team || {};
    const cur = Number(r?.current || 0);
    const prev = Number(r?.previous || 0);
    const delta = prev > 0 ? prev - cur : 0;
    const display =
      t.location && t.name
        ? `${t.location} ${t.name}`
        : t.nickname || t.location || t.name || 'College';
    return {
      rank: cur,
      prevRank: prev,
      trend: delta,
      points: Math.round(Number(r?.points || 0)),
      record: String(r?.recordSummary || ''),
      teamId: String(t.id || ''),
      name: display,
      shortName: t.location || t.nickname || display,
      abbrev: String(t.abbreviation || ''),
      logo: resolveEspnTeamLogo(t, 'college-football'),
      colorHex: normalizeHex(t.color, '#1B5E3A'),
    };
  });
  const payload = {
    pollName: String(primary?.name || 'College Football Top 25'),
    shortPollName: String(primary?.shortName || 'Top 25'),
    ranks,
  };
  hubCache.set('cfb_rankings', { expiresAt: Date.now() + 5 * 60 * 1000, payload });
  return payload;
}

async function fetchFootballNewsHub() {
  const hit = hubCache.get('football_news');
  if (hit && Date.now() < hit.expiresAt) return hit.payload;

  const [nflJson, cfbJson] = await Promise.all([
    fetchJsonWithTimeout(
      'https://site.api.espn.com/apis/site/v2/sports/football/nfl/news?limit=12',
      8000
    ).catch(() => ({ articles: [] })),
    fetchJsonWithTimeout(
      'https://site.api.espn.com/apis/site/v2/sports/football/college-football/news?limit=12',
      8000
    ).catch(() => ({ articles: [] })),
  ]);

  const mapArticle = (a, leagueTag) => {
    if (!a || !a.headline) return null;
    const img =
      a.images?.find((im) => im?.url && !String(im.url).includes('.svg'))?.url ||
      a.images?.[0]?.url ||
      '';
    return {
      id: String(a.id || a.headline.slice(0, 28)),
      league: leagueTag,
      headline: String(a.headline).trim(),
      description: String(a.description || '').trim(),
      published: String(a.published || ''),
      imageUrl: String(img),
      articleUrl: String(a.links?.web?.href || ''),
    };
  };

  const merged = [
    ...(nflJson?.articles || []).map((a) => mapArticle(a, 'NFL')),
    ...(cfbJson?.articles || []).map((a) => mapArticle(a, 'NCAA')),
  ]
    .filter(Boolean)
    .sort((a, b) => String(b.published).localeCompare(String(a.published)))
    .slice(0, 20);

  hubCache.set('football_news', { expiresAt: Date.now() + 2 * 60 * 1000, payload: merged });
  return merged;
}

async function fetchGameCenterSummary(league, eventId) {
  const cacheKey = `game_summary:${league}:${eventId}`;
  const hit = hubCache.get(cacheKey);
  if (hit && Date.now() < hit.expiresAt) return hit.payload;

  const json = await fetchJsonWithTimeout(
    `https://site.api.espn.com/apis/site/v2/sports/football/${league}/summary?event=${eventId}`,
    9000
  );

  // 1. Side-by-side Team Stat Comparison Rows
  const rawTeams = json?.boxscore?.teams || [];
  const awayStatMap = {};
  const homeStatMap = {};
  const comp = json?.header?.competitions?.[0];
  const competitors = comp?.competitors || [];
  const awayComp = competitors.find((c) => c.homeAway === 'away') || competitors[0] || {};
  const homeComp = competitors.find((c) => c.homeAway === 'home') || competitors[1] || {};
  const awayId = String(awayComp?.team?.id || awayComp?.id || '');
  const homeId = String(homeComp?.team?.id || homeComp?.id || '');

  for (const tb of rawTeams) {
    const tid = String(tb?.team?.id || '');
    const target = tid === homeId ? homeStatMap : awayStatMap;
    for (const st of tb?.statistics || []) {
      if (st?.name) {
        target[st.name] = {
          label: st.label || st.name,
          value: String(st.displayValue ?? ''),
        };
      }
    }
  }

  const statKeys = [
    ['totalYards', 'Total Yards'],
    ['netPassingYards', 'Pass Yards'],
    ['rushingYards', 'Rush Yards'],
    ['firstDowns', '1st Downs'],
    ['thirdDownEff', '3rd Down'],
    ['turnovers', 'Turnovers'],
    ['possessionTime', 'Possession'],
  ];
  const teamStats = [];
  for (const [k, lbl] of statKeys) {
    if (awayStatMap[k] || homeStatMap[k]) {
      teamStats.push({
        key: k,
        label: lbl,
        awayValue: awayStatMap[k]?.value || '0',
        homeValue: homeStatMap[k]?.value || '0',
      });
    }
  }

  // 2. Top Performers with Official Headshots
  const leaders = [];
  for (const lb of json?.leaders || []) {
    const tAbbrev = String(lb?.team?.abbreviation || '');
    const tLogo = resolveEspnTeamLogo(lb?.team, league);
    for (const cat of (lb?.leaders || []).slice(0, 3)) {
      const top = cat?.leaders?.[0];
      const ath = top?.athlete;
      if (!top || !ath) continue;
      leaders.push({
        athleteId: String(ath.id || ''),
        league,
        teamAbbrev: tAbbrev,
        teamLogo: tLogo,
        category: String(cat.displayName || cat.name || 'Leader'),
        name: String(ath.displayName || ath.shortName || ''),
        jersey: ath.jersey ? String(ath.jersey) : '',
        position: String(ath.position?.abbreviation || ''),
        statLine: String(top.displayValue || ''),
        headshot: resolveEspnHeadshot(ath, league),
      });
    }
  }

  // 3. Scoring Plays Timeline
  const scoringPlays = (json?.scoringPlays || []).map((sp) => ({
    id: String(sp?.id || ''),
    period: Number(sp?.period?.number || 1),
    clock: String(sp?.clock?.displayValue || ''),
    teamAbbrev: String(sp?.team?.abbreviation || ''),
    teamLogo: resolveEspnTeamLogo(sp?.team, league),
    type: String(sp?.scoringType?.abbreviation || sp?.type?.abbreviation || 'SCORE'),
    text: String(sp?.text || ''),
    awayScore: Number(sp?.awayScore ?? 0),
    homeScore: Number(sp?.homeScore ?? 0),
  }));

  let winProbHomePct = 50;
  const wpArr = json?.winprobability;
  if (Array.isArray(wpArr) && wpArr.length > 0) {
    winProbHomePct = Math.round(Number(wpArr[wpArr.length - 1]?.homeWinPercentage || 0.5) * 1000) / 10;
  } else if (json?.predictor?.homeTeam?.gameProjection) {
    winProbHomePct = Math.round(Number(json.predictor.homeTeam.gameProjection) * 10) / 10;
  }

  // 4. Wave 8: Live Injury Wire (OUT / DOUBTFUL / QUESTIONABLE / IR)
  const injuries = extractGameInjuries(json, league);

  // 5. Wave 8: Individual Boxscore Player Fantasy Stats (Std / Half-PPR / PPR) + 3-Deep Positional Depth Chart
  const { boxPlayers, depthGroups } = await extractGameBoxPlayersAndDepth(
    json,
    league,
    awayId,
    homeId,
    String(awayComp?.team?.abbreviation || 'AWY'),
    String(homeComp?.team?.abbreviation || 'HOM')
  );

  const payload = {
    ok: true,
    league,
    eventId,
    awayAbbrev: String(awayComp?.team?.abbreviation || 'AWY'),
    homeAbbrev: String(homeComp?.team?.abbreviation || 'HOM'),
    awayScore: Number(awayComp?.score || 0),
    homeScore: Number(homeComp?.score || 0),
    statusDetail: String(comp?.status?.type?.shortDetail || comp?.status?.type?.detail || ''),
    winProbHomePct,
    teamStats,
    leaders,
    scoringPlays,
    injuries,
    boxPlayers,
    depthGroups,
  };
  hubCache.set(cacheKey, { expiresAt: Date.now() + 25 * 1000, payload });
  return payload;
}

function normalizeInjuryTag(rawStatus) {
  const s = String(rawStatus || '').trim().toUpperCase();
  if (s.includes('IR') || s.includes('INJURED RESERVE')) return 'IR';
  if (s.includes('OUT')) return 'OUT';
  if (s.includes('DOUBT')) return 'DOUBT';
  if (s.includes('QUEST')) return 'QUEST';
  if (s.includes('PROB')) return 'PROB';
  if (s.includes('SUSP')) return 'SUSP';
  return s.slice(0, 8) || 'NOTE';
}

function extractGameInjuries(summaryJson, league) {
  const blocks = Array.isArray(summaryJson?.injuries) ? summaryJson.injuries : [];
  const out = [];
  for (const b of blocks) {
    const tAbbrev = String(b?.team?.abbreviation || b?.team?.displayName || '');
    const tLogo = resolveEspnTeamLogo(b?.team, league);
    const items = [];
    for (const inj of (b?.injuries || []).slice(0, 18)) {
      const ath = inj?.athlete || {};
      const name = String(ath.displayName || ath.shortName || '').trim();
      if (!name) continue;
      const rawStatus = inj?.status || inj?.type?.description || inj?.type?.abbreviation || 'Questionable';
      const detail =
        String(inj?.details?.type || inj?.shortComment || inj?.longComment || '')
          .trim()
          .slice(0, 120);
      items.push({
        id: String(ath.id || name),
        athleteId: ath.id ? String(ath.id) : '',
        league,
        teamAbbrev: tAbbrev,
        name,
        jersey: ath.jersey ? String(ath.jersey) : '',
        position: String(ath.position?.abbreviation || '').slice(0, 6),
        status: String(rawStatus),
        statusTag: normalizeInjuryTag(rawStatus),
        detail,
        headshot: resolveEspnHeadshot(ath, league),
      });
    }
    if (items.length > 0) {
      out.push({ teamAbbrev: tAbbrev, teamLogo: tLogo, players: items });
    }
  }
  return out;
}

function classifyDepthBucket(pos) {
  const p = String(pos || '').toUpperCase();
  if (p === 'QB') return 'QB';
  if (['RB', 'FB', 'HB'].includes(p)) return 'RB';
  if (['WR', 'TE', 'SE', 'FL'].includes(p)) return 'WR / TE';
  if (['OT', 'OG', 'C', 'OL', 'T', 'G', 'LS'].includes(p)) return 'OL';
  if (['DE', 'DT', 'NT', 'DL', 'EDGE'].includes(p)) return 'DL / EDGE';
  if (['LB', 'ILB', 'OLB', 'MLB'].includes(p)) return 'LB';
  if (['CB', 'S', 'SS', 'FS', 'DB', 'SAF'].includes(p)) return 'DB';
  if (['K', 'PK', 'P', 'KR', 'PR'].includes(p)) return 'SPEC';
  return 'FLEX';
}

async function extractGameBoxPlayersAndDepth(
  summaryJson,
  league,
  awayId,
  homeId,
  awayAbbrev,
  homeAbbrev
) {
  const playerStatsMap = new Map();
  const boxBlocks = Array.isArray(summaryJson?.boxscore?.players)
    ? summaryJson.boxscore.players
    : [];

  for (const tb of boxBlocks) {
    const tId = String(tb?.team?.id || '');
    const tAbbrev = String(tb?.team?.abbreviation || (tId === homeId ? homeAbbrev : awayAbbrev));
    const side = tId === homeId ? 'home' : 'away';

    for (const statGroup of tb?.statistics || []) {
      const cat = String(statGroup?.name || '').toLowerCase();
      const keys = (statGroup?.keys || statGroup?.labels || []).map((x) => String(x).toLowerCase());
      for (const entry of statGroup?.athletes || []) {
        const ath = entry?.athlete || {};
        const name = String(ath.displayName || ath.shortName || '').trim();
        if (!name) continue;
        const pKey = `${tAbbrev}:${ath.id || name}`;
        if (!playerStatsMap.has(pKey)) {
          playerStatsMap.set(pKey, {
            athleteId: String(ath.id || ''),
            name,
            jersey: ath.jersey ? String(ath.jersey) : '',
            position: String(ath.position?.abbreviation || '').slice(0, 6),
            side,
            teamId: tId,
            teamAbbrev: tAbbrev,
            headshot: resolveEspnHeadshot(ath, league),
            passYds: 0,
            passTD: 0,
            ints: 0,
            rushYds: 0,
            rushTD: 0,
            rec: 0,
            recYds: 0,
            recTD: 0,
            tackles: 0,
            sacks: 0,
            defInt: 0,
            fgMade: 0,
            xpMade: 0,
          });
        }
        const rec = playerStatsMap.get(pKey);
        const vals = Array.isArray(entry?.stats) ? entry.stats : [];

        const findNum = (matchFn, fallbackIdx = -1) => {
          let idx = keys.findIndex(matchFn);
          if (idx < 0) idx = fallbackIdx;
          if (idx < 0 || idx >= vals.length) return 0;
          const raw = String(vals[idx] || '0');
          if (raw.includes('/')) {
            return parseFloat(raw.split('/')[0]) || 0;
          }
          return parseFloat(raw.replace(/[^0-9.-]/g, '')) || 0;
        };

        if (cat.includes('pass')) {
          rec.passYds += findNum((k) => k.includes('passingyards') || k === 'yds', 1);
          rec.passTD += findNum((k) => k.includes('passingtouchdowns') || k === 'td', 3);
          rec.ints += findNum((k) => k.includes('interceptions') || k === 'int', 4);
        } else if (cat.includes('rush')) {
          rec.rushYds += findNum((k) => k.includes('rushingyards') || k === 'yds', 1);
          rec.rushTD += findNum((k) => k.includes('rushingtouchdowns') || k === 'td', 3);
        } else if (cat.includes('rec')) {
          rec.rec += findNum((k) => k.includes('receptions') || k === 'rec', 0);
          rec.recYds += findNum((k) => k.includes('receivingyards') || k === 'yds', 1);
          rec.recTD += findNum((k) => k.includes('receivingtouchdowns') || k === 'td', 3);
        } else if (cat.includes('def')) {
          rec.tackles += findNum((k) => k.includes('tot') || k.includes('tackles'), 0);
          rec.sacks += findNum((k) => k.includes('sack'), 2);
        } else if (cat.includes('interception')) {
          rec.defInt += findNum((k) => k === 'int' || k.includes('interceptions'), 0);
        } else if (cat.includes('kick')) {
          rec.fgMade += findNum((k) => k.includes('fieldgoals') || k === 'fg', 0);
          rec.xpMade += findNum((k) => k.includes('extrapoints') || k === 'xp', 3);
        }
      }
    }
  }

  const boxPlayers = [...playerStatsMap.values()]
    .map((p) => {
      const baseFpts =
        p.passYds * 0.04 +
        p.passTD * 4 -
        p.ints * 2 +
        p.rushYds * 0.1 +
        p.rushTD * 6 +
        p.recYds * 0.1 +
        p.recTD * 6 +
        p.sacks * 2 +
        p.defInt * 2 +
        p.tackles * 0.4 +
        p.fgMade * 3 +
        p.xpMade * 1;
      const fptsStd = Math.round(baseFpts * 10) / 10;
      const fptsHalf = Math.round((baseFpts + p.rec * 0.5) * 10) / 10;
      const fptsPpr = Math.round((baseFpts + p.rec * 1.0) * 10) / 10;
      const parts = [];
      if (p.passYds || p.passTD) parts.push(`${p.passYds} PYD${p.passTD ? ` • ${p.passTD} PTD` : ''}`);
      if (p.rushYds || p.rushTD) parts.push(`${p.rushYds} RYD${p.rushTD ? ` • ${p.rushTD} RTD` : ''}`);
      if (p.rec || p.recYds || p.recTD) {
        parts.push(`${p.rec} REC • ${p.recYds} YDS${p.recTD ? ` • ${p.recTD} TD` : ''}`);
      }
      if (!parts.length && (p.sacks || p.defInt || p.tackles)) {
        parts.push(`${p.tackles} TKL${p.sacks ? ` • ${p.sacks} SCK` : ''}${p.defInt ? ` • ${p.defInt} INT` : ''}`);
      }
      if (!parts.length && (p.fgMade || p.xpMade)) {
        parts.push(`${p.fgMade} FG • ${p.xpMade} XP`);
      }
      return {
        ...p,
        league,
        statSummary: parts.join('  |  ') || p.position || 'ACTIVE',
        fptsStd,
        fptsHalf,
        fptsPpr,
      };
    })
    .filter((p) => p.fptsPpr !== 0 || p.passYds > 0 || p.rushYds > 0 || p.rec > 0 || p.tackles > 0)
    .sort((a, b) => b.fptsPpr - a.fptsPpr);

  // Build 3-Deep Positional Depth Charts for Away & Home (from boxscore + cached roster fallback)
  const buildSideDepth = async (side, teamId, teamAbbr) => {
    const bucketOrder = ['QB', 'RB', 'WR / TE', 'OL', 'DL / EDGE', 'LB', 'DB', 'SPEC'];
    const buckets = {};
    for (const b of bucketOrder) buckets[b] = [];
    const seenNames = new Set();

    // 1. Seed active stat leaders first (true on-field 1st/2nd string!)
    for (const bp of boxPlayers.filter((x) => x.side === side)) {
      if (!bp.position) continue;
      const bKey = classifyDepthBucket(bp.position);
      if (buckets[bKey] && buckets[bKey].length < 3 && !seenNames.has(bp.name)) {
        seenNames.add(bp.name);
        buckets[bKey].push({
          athleteId: bp.athleteId || '',
          league,
          teamAbbrev: teamAbbr,
          name: bp.name,
          jersey: bp.jersey,
          position: bp.position,
          headshot: bp.headshot,
          statLine: bp.statSummary,
        });
      }
    }

    // 2. Fill remaining 3-deep slots from live team roster
    if (teamId && /^[0-9]{1,8}$/.test(teamId)) {
      try {
        const r = await loadTeamRoster(league, teamId);
        for (const rp of r?.players || []) {
          const bKey = classifyDepthBucket(rp.position);
          if (buckets[bKey] && buckets[bKey].length < 3 && !seenNames.has(rp.name)) {
            seenNames.add(rp.name);
            buckets[bKey].push({
              athleteId: /^[0-9]+$/.test(String(rp.id || '')) ? String(rp.id) : '',
              league,
              teamAbbrev: teamAbbr,
              name: rp.name,
              jersey: rp.jersey || '',
              position: rp.position || '',
              headshot: rp.headshot || '',
              statLine: '',
            });
          }
        }
      } catch {
        // Optional enrichment
      }
    }

    return {
      teamAbbrev: teamAbbr,
      groups: bucketOrder
        .filter((b) => buckets[b].length > 0)
        .map((b) => ({ unit: b, slots: buckets[b] })),
    };
  };

  const [awayDepth, homeDepth] = await Promise.all([
    buildSideDepth('away', awayId, awayAbbrev),
    buildSideDepth('home', homeId, homeAbbrev),
  ]);

  return {
    boxPlayers: boxPlayers.slice(0, 40),
    depthGroups: { away: awayDepth, home: homeDepth },
  };
}

async function fetchFantasySlateLive() {
  const hit = hubCache.get('fantasy_slate_live');
  if (hit && Date.now() < hit.expiresAt) return hit.payload;

  const [nflRoot, cfbRoot] = await Promise.all([
    fetchJsonWithTimeout(
      'https://site.api.espn.com/apis/site/v2/sports/football/nfl/scoreboard?limit=32',
      8000
    ).catch(() => ({ events: [] })),
    fetchJsonWithTimeout(
      'https://site.api.espn.com/apis/site/v2/sports/football/college-football/scoreboard?limit=45',
      8000
    ).catch(() => ({ events: [] })),
  ]);

  const allGames = [
    ...parseEspnScoreboardEvents(nflRoot, 'nfl', 'pro_nfl'),
    ...parseEspnScoreboardEvents(cfbRoot, 'college-football', 'college'),
  ];
  const activeOrDone = allGames
    .filter((g) => g.state === 'in' || g.state === 'post')
    .sort((a, b) => (a.state === 'in' ? 0 : 1) - (b.state === 'in' ? 0 : 1))
    .slice(0, 14);

  const summaries = await Promise.all(
    activeOrDone.map((g) =>
      fetchGameCenterSummary(g.league, g.eventId)
        .then((s) => ({ game: g, sum: s }))
        .catch(() => null)
    )
  );

  const players = [];
  for (const item of summaries) {
    if (!item || !Array.isArray(item.sum?.boxPlayers)) continue;
    for (const bp of item.sum.boxPlayers) {
      players.push({
        ...bp,
        league: item.game.league,
        eventId: item.game.eventId,
        matchup: `${item.game.awayAbbrev} ${item.game.awayScore}-${item.game.homeScore} ${item.game.homeAbbrev}`,
        statusDetail: item.game.statusDetail,
        isLive: item.game.state === 'in',
        isRedZone: Boolean(item.game.isRedZone),
      });
    }
  }
  players.sort((a, b) => b.fptsPpr - a.fptsPpr);
  const payload = {
    ok: true,
    updatedAt: new Date().toISOString(),
    activeGamesCount: activeOrDone.length,
    players: players.slice(0, 180),
  };
  hubCache.set('fantasy_slate_live', { expiresAt: Date.now() + 25 * 1000, payload });
  return payload;
}

function pruneBleacherRooms() {
  const cutoff = Date.now() - 12 * 60 * 60 * 1000;
  for (const [code, entry] of bleacherCastRooms.entries()) {
    if (!entry || entry.updatedAt < cutoff) {
      bleacherCastRooms.delete(code);
    }
  }
  if (bleacherCastRooms.size > 500) {
    const oldest = [...bleacherCastRooms.entries()].sort((a, b) => a[1].updatedAt - b[1].updatedAt);
    for (let i = 0; i < oldest.length - 450; i += 1) {
      bleacherCastRooms.delete(oldest[i][0]);
    }
  }
}

function readJsonBody(req, maxBytes = 65536) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let total = 0;
    req.on('data', (chunk) => {
      total += chunk.length;
      if (total > maxBytes) {
        reject(new Error('Payload too large'));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => {
      try {
        const raw = Buffer.concat(chunks).toString('utf8').trim();
        resolve(raw ? JSON.parse(raw) : {});
      } catch (e) {
        reject(new Error('Invalid JSON payload'));
      }
    });
    req.on('error', reject);
  });
}

function degToCardinal(deg) {
  const dirs = ['N', 'NE', 'E', 'SE', 'S', 'SW', 'W', 'NW'];
  const norm = ((Number(deg) || 0) % 360 + 360) % 360;
  return dirs[Math.round(norm / 45) % 8];
}

function describeWmoWeather(code) {
  const c = Number(code) || 0;
  if (c === 0) return 'Clear Turf Skies';
  if (c <= 3) return 'Partly Cloudy';
  if (c === 45 || c === 48) return 'Field Fog';
  if (c >= 51 && c <= 67) return 'Rain / Wet Ball';
  if (c >= 71 && c <= 77) return 'Snow / Cold Turf';
  if (c >= 80 && c <= 82) return 'Rain Showers';
  if (c >= 95) return 'Thunderstorm — Check 30m Lightning Rule!';
  return 'Sideline Conditions';
}

function classifyPiaaHeatAlert(feelsLikeF, weatherCode) {
  if (Number(weatherCode) >= 95) {
    return {
      tier: 'lightning',
      badge: '⚡ THUNDERSTORM ALERT — Enforce 30-Min PIAA/NFHS Delay',
    };
  }
  if (feelsLikeF >= 95) {
    return {
      tier: 'danger',
      badge: '🚨 PIAA HEAT DANGER (95°F+) — Mandatory Gear/Water Restrictions',
    };
  }
  if (feelsLikeF >= 88) {
    return {
      tier: 'warning',
      badge: '⚠ PIAA HEAT CAUTION (88°F+) — Mandatory Hydration Breaks Each Quarter',
    };
  }
  if (feelsLikeF >= 82) {
    return {
      tier: 'advisory',
      badge: '💧 Warm Turf (82°F+) — Schedule Extra Water Breaks',
    };
  }
  if (feelsLikeF <= 36) {
    return {
      tier: 'cold',
      badge: '❄ Cold Sideline (≤36°F) — Lock-Screen Scorebug Recommended',
    };
  }
  return {
    tier: 'normal',
    badge: '✓ Ideal Football Weather',
  };
}

const watchSyncRooms = new Map();
const WATCH_SYNC_TTL_MS = 18 * 60 * 60 * 1000;

function pruneWatchSyncRooms() {
  const cutoff = Date.now() - WATCH_SYNC_TTL_MS;
  for (const [pin, entry] of watchSyncRooms.entries()) {
    if (entry.updatedAt < cutoff) {
      watchSyncRooms.delete(pin);
    }
  }
  if (watchSyncRooms.size > 800) {
    const oldest = [...watchSyncRooms.entries()].sort((a, b) => a[1].updatedAt - b[1].updatedAt);
    for (let i = 0; i < 200; i += 1) {
      watchSyncRooms.delete(oldest[i][0]);
    }
  }
}

// Multi-Phone "2-Parent Sideline Crew" Co-Op Sync Rooms (Spotter + Clock/Chain Operator)
const crewSyncRooms = new Map();
const CREW_SYNC_TTL_MS = 18 * 60 * 60 * 1000;

function pruneCrewSyncRooms() {
  const now = Date.now();
  const cutoff = now - CREW_SYNC_TTL_MS;
  for (const [code, room] of crewSyncRooms.entries()) {
    if (room.updatedAt < cutoff) {
      crewSyncRooms.delete(code);
      continue;
    }
    if (room.members instanceof Map) {
      for (const [cid, m] of room.members.entries()) {
        if (now - m.updatedAt > 90 * 1000) {
          room.members.delete(cid);
        }
      }
    }
  }
  if (crewSyncRooms.size > 600) {
    const oldest = [...crewSyncRooms.entries()].sort((a, b) => a[1].updatedAt - b[1].updatedAt);
    for (let i = 0; i < 150; i += 1) {
      crewSyncRooms.delete(oldest[i][0]);
    }
  }
}

function mergeRoleSplitCrewState(existingState, incomingState, role) {
  if (!existingState) return incomingState;
  if (role === 'clock') {
    return normalizeCrossDeviceGameState({
      ...existingState,
      period: incomingState.period ?? existingState.period,
      totalPeriods: incomingState.totalPeriods ?? existingState.totalPeriods,
      periodMinutes: incomingState.periodMinutes ?? existingState.periodMinutes,
      clockSeconds: incomingState.clockSeconds ?? existingState.clockSeconds,
      status: incomingState.status ?? existingState.status,
      awayTimeouts: incomingState.awayTimeouts ?? existingState.awayTimeouts,
      homeTimeouts: incomingState.homeTimeouts ?? existingState.homeTimeouts,
    });
  }
  if (role === 'spotter') {
    return normalizeCrossDeviceGameState({
      ...incomingState,
      clockSeconds: existingState.clockSeconds ?? incomingState.clockSeconds,
      period:
        (incomingState.period || 1) > (existingState.period || 1)
          ? incomingState.period
          : existingState.period ?? incomingState.period,
      awayTimeouts: existingState.awayTimeouts ?? incomingState.awayTimeouts,
      homeTimeouts: existingState.homeTimeouts ?? incomingState.homeTimeouts,
      status:
        incomingState.status === 'final'
          ? 'final'
          : existingState.status ?? incomingState.status,
    });
  }
  return incomingState;
}

function normalizeCrossDeviceGameState(raw) {
  if (!raw || typeof raw !== 'object') return null;
  const g = { ...raw };
  const awayHex = normalizeHex(g.awayColorHex || g.awayColor, '#C44D21');
  const homeHex = normalizeHex(g.homeColorHex || g.homeColor, '#1B5E3A');
  g.awayColorHex = awayHex;
  g.awayColor = awayHex;
  g.homeColorHex = homeHex;
  g.homeColor = homeHex;
  if (Array.isArray(g.awayPeriods) && !Array.isArray(g.awayPeriodScores)) {
    g.awayPeriodScores = [...g.awayPeriods];
  } else if (Array.isArray(g.awayPeriodScores) && !Array.isArray(g.awayPeriods)) {
    g.awayPeriods = [...g.awayPeriodScores];
  }
  if (Array.isArray(g.homePeriods) && !Array.isArray(g.homePeriodScores)) {
    g.homePeriodScores = [...g.homePeriods];
  } else if (Array.isArray(g.homePeriodScores) && !Array.isArray(g.homePeriods)) {
    g.homePeriods = [...g.homePeriodScores];
  }
  return g;
}

// ============================================================================
// V10.0.0 MAJOR STORE — Multi-Device Sideline Mesh, Read-Only Family Ticker,
// Cross-Device Profile/Favorites Bridge & Watch 4 Deduplicated Queue Catch-Up
// ============================================================================
const v10MeshRooms = new Map(); // 6-digit pin -> room object
const v10TickerIndex = new Map(); // 8-char tickerId -> 6-digit pin
const V10_MESH_TTL_MS = 48 * 60 * 60 * 1000;

function generateV10TickerCode(pin) {
  const alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  let seed = Number(pin || 100000) * 2654435761 + (Date.now() & 0xfffff);
  let out = 'SF';
  for (let i = 0; i < 6; i++) {
    seed = (seed * 1664525 + 1013904223) >>> 0;
    out += alphabet[seed % alphabet.length];
  }
  return out;
}

function pruneV10MeshRooms() {
  const now = Date.now();
  for (const [pin, room] of v10MeshRooms.entries()) {
    if (!room || now - (room.updatedAt || 0) > V10_MESH_TTL_MS) {
      if (room?.tickerId) v10TickerIndex.delete(room.tickerId);
      v10MeshRooms.delete(pin);
    } else if (room.peers instanceof Map) {
      for (const [peerId, peer] of room.peers.entries()) {
        if (!peer || now - (peer.lastSeenAt || 0) > 15 * 60 * 1000) {
          room.peers.delete(peerId);
        }
      }
    }
  }
  while (v10MeshRooms.size > 400) {
    const oldestPin = v10MeshRooms.keys().next().value;
    if (!oldestPin) break;
    const oldRoom = v10MeshRooms.get(oldestPin);
    if (oldRoom?.tickerId) v10TickerIndex.delete(oldRoom.tickerId);
    v10MeshRooms.delete(oldestPin);
  }
}

function getOrCreateV10MeshRoom(pin) {
  let room = v10MeshRooms.get(pin);
  if (!room) {
    let tickerId = generateV10TickerCode(pin);
    while (v10TickerIndex.has(tickerId)) {
      tickerId = generateV10TickerCode(pin + Math.floor(Math.random() * 99));
    }
    room = {
      pin,
      tickerId,
      seq: 0,
      updatedAt: Date.now(),
      clockRunning: false,
      gameState: null,
      peers: new Map(), // peerId -> { peerId, role, label, platform, lastSeenAt }
      spotterEvents: [], // { id, ts, side, jersey, statType, yards, note }
      mprSnaps: {}, // "side:#jersey" -> integer snap count
      appliedDedupeIds: new Set(),
      syncedProfile: null, // { updatedAt, top8Pins: [], levelId, awayColor, homeColor }
    };
    v10MeshRooms.set(pin, room);
    v10TickerIndex.set(tickerId, pin);
  }
  return room;
}

function buildV10ReadOnlyTickerPayload(room) {
  const g = room.gameState || {};
  const plays = Array.isArray(g.plays) ? g.plays.slice(0, 60) : [];
  return {
    ok: true,
    readOnly: true,
    tickerId: room.tickerId,
    seq: room.seq,
    updatedAt: room.updatedAt,
    clockRunning: Boolean(room.clockRunning),
    connectedPeerCount: room.peers instanceof Map ? room.peers.size : 0,
    game: {
      title: String(g.title || 'Sideline Family Live Game').slice(0, 90),
      levelId: String(g.levelId || 'youth_flag').slice(0, 40),
      status: String(g.status || 'live').slice(0, 20),
      awayName: String(g.awayName || 'Away').slice(0, 44),
      homeName: String(g.homeName || 'Home').slice(0, 44),
      awayScore: clampIntServer(g.awayScore, 0, 250, 0),
      homeScore: clampIntServer(g.homeScore, 0, 250, 0),
      awayColor: normalizeHex(g.awayColor, '#C44D21'),
      homeColor: normalizeHex(g.homeColor, '#1B5E3A'),
      period: clampIntServer(g.period, 1, 9, 1),
      clockSeconds: clampIntServer(g.clockSeconds, 0, 3600, 720),
      possession: g.possession === 'home' ? 'home' : 'away',
      down: clampIntServer(g.down, 1, 4, 1),
      yardsToGo: clampIntServer(g.yardsToGo, 1, 110, 10),
      ballOn: clampIntServer(g.ballOn, 1, 109, 25),
      fieldLength: clampIntServer(g.fieldLength, 40, 110, 100),
      awayTimeouts: clampIntServer(g.awayTimeouts, 0, 5, 3),
      homeTimeouts: clampIntServer(g.homeTimeouts, 0, 5, 3),
      plays,
    },
    spotterSummary: summarizePressBoxEvents(
      (room.spotterEvents || []).map((ev) => ({
        side: ev.side,
        athlete: ev.jersey,
        statType: ev.statType,
        yards: ev.yards,
      }))
    ),
    mprSnaps: room.mprSnaps || {},
  };
}

const server = http.createServer(async (req, res) => {
  const method = req.method || 'GET';
  const parsedUrl = new URL(req.url || '/', 'http://localhost');
  const pathname = decodeURIComponent(parsedUrl.pathname);

  if (
    pathname.startsWith('/api/v10-mesh') ||
    pathname.startsWith('/api/bleacher-cast') ||
    pathname.startsWith('/api/watch-sync') ||
    pathname.startsWith('/api/crew-sync') ||
    pathname.startsWith('/api/football-hub') ||
    pathname === '/api/live-scoreboard' ||
    pathname === '/api/sideline-weather'
  ) {
    res.setHeader('Access-Control-Allow-Origin', '*');
    res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
    res.setHeader('Access-Control-Allow-Headers', 'Content-Type');
    if (method === 'OPTIONS') {
      res.writeHead(204);
      res.end();
      return;
    }
  }

  if (method !== 'GET' && method !== 'HEAD' && method !== 'POST') {
    sendJson(res, 405, { error: 'Method not allowed' });
    return;
  }

  if (pathname === '/api/health') {
    sendJson(res, 200, { status: 'ok', version: '10.0.0', timestamp: new Date().toISOString() });
    return;
  }

  // V10.0.0 Major Endpoint: Multi-Device Role Mesh + Read-Only Family Ticker + Watch 4 Queue Sync
  if (pathname === '/api/v10-mesh') {
    pruneV10MeshRooms();

    if (method === 'GET') {
      const ticker = String(parsedUrl.searchParams.get('ticker') || '')
        .trim()
        .toUpperCase()
        .replace(/[^A-Z0-9]/g, '');
      if (ticker) {
        const mappedPin = v10TickerIndex.get(ticker);
        const room = mappedPin ? v10MeshRooms.get(mappedPin) : null;
        if (!room) {
          sendJson(res, 404, { error: 'Live Family Ticker room not active or expired.' });
          return;
        }
        sendJson(res, 200, buildV10ReadOnlyTickerPayload(room));
        return;
      }

      const pin = String(parsedUrl.searchParams.get('pin') || '')
        .replace(/[^0-9]/g, '')
        .trim();
      if (!/^[0-9]{6}$/.test(pin)) {
        sendJson(res, 400, { error: 'Valid 6-digit V10 Mesh PIN or ticker code required.' });
        return;
      }
      const room = v10MeshRooms.get(pin);
      if (!room) {
        sendJson(res, 404, { error: 'No active V10 Sideline Mesh room for this 6-digit PIN yet.' });
        return;
      }
      const peerId = String(parsedUrl.searchParams.get('peerId') || '').trim().slice(0, 36);
      const role = String(parsedUrl.searchParams.get('role') || '').trim().slice(0, 28);
      if (peerId && role) {
        room.peers.set(peerId, {
          peerId,
          role,
          label: String(parsedUrl.searchParams.get('label') || role).trim().slice(0, 36),
          platform: String(parsedUrl.searchParams.get('platform') || 'device').trim().slice(0, 20),
          lastSeenAt: Date.now(),
        });
      }
      sendJson(res, 200, {
        ok: true,
        pin,
        tickerId: room.tickerId,
        seq: room.seq,
        updatedAt: room.updatedAt,
        clockRunning: Boolean(room.clockRunning),
        peers: [...room.peers.values()],
        gameState: room.gameState,
        spotterEvents: room.spotterEvents.slice(-80),
        spotterSummary: summarizePressBoxEvents(
          room.spotterEvents.map((ev) => ({
            side: ev.side,
            athlete: ev.jersey,
            statType: ev.statType,
            yards: ev.yards,
          }))
        ),
        mprSnaps: room.mprSnaps,
        syncedProfile: room.syncedProfile,
      });
      return;
    }

    if (method === 'POST') {
      try {
        const body = await readJsonBody(req, 131072);
        const pin = String(body.pin || '')
          .replace(/[^0-9]/g, '')
          .trim();
        if (!/^[0-9]{6}$/.test(pin)) {
          sendJson(res, 400, { error: 'Valid 6-digit numeric V10 Mesh PIN required.' });
          return;
        }
        const room = getOrCreateV10MeshRoom(pin);
        const now = Date.now();
        const action = String(body.action || 'sync_primary').trim();
        const peerId = String(body.peerId || `peer_${action}`).trim().slice(0, 36);
        const role = String(body.role || 'primary').trim().slice(0, 28);
        const platform = String(body.platform || 'web').trim().slice(0, 20);
        const label = String(body.label || role).trim().slice(0, 36);

        room.peers.set(peerId, { peerId, role, label, platform, lastSeenAt: now });

        if (action === 'sync_primary' && body.gameState) {
          const rawGame =
            typeof body.gameState === 'string' ? JSON.parse(body.gameState) : body.gameState;
          const normalized = normalizeCrossDeviceGameState(rawGame);
          if (normalized) {
            // Merge MPR snaps collected from MPR Sub Tracker into normalized playerSnaps
            if (!normalized.playerSnaps || typeof normalized.playerSnaps !== 'object') {
              normalized.playerSnaps = {};
            }
            for (const [tag, cnt] of Object.entries(room.mprSnaps)) {
              const cur = Number(normalized.playerSnaps[tag] || 0);
              if (cnt > cur) normalized.playerSnaps[tag] = cnt;
            }
            room.gameState = normalized;
            room.clockRunning = Boolean(body.clockRunning);
            room.seq += 1;
            room.updatedAt = now;
            // Keep classic /api/watch-sync room mirrored automatically for dual-path Watch 4 parity!
            watchSyncRooms.set(pin, {
              seq: room.seq,
              source: platform,
              clockRunning: room.clockRunning,
              updatedAt: now,
              gameState: normalized,
            });
          }
        } else if (action === 'push_spotter_stat') {
          const dedupeId = String(body.dedupeId || `${peerId}_${now}_${Math.random()}`).slice(0, 64);
          if (!room.appliedDedupeIds.has(dedupeId)) {
            room.appliedDedupeIds.add(dedupeId);
            const side = body.side === 'away' ? 'away' : 'home';
            const jersey = String(body.jersey || '#0').trim().slice(0, 32);
            const statType = String(body.statType || 'tackle').trim().slice(0, 20);
            const yards = clampIntServer(body.yards, -99, 109, 0);
            room.spotterEvents.push({
              id: dedupeId,
              ts: now,
              side,
              jersey,
              statType,
              yards,
            });
            if (room.spotterEvents.length > 250) {
              room.spotterEvents.splice(0, room.spotterEvents.length - 250);
            }
            room.seq += 1;
            room.updatedAt = now;
          }
        } else if (action === 'push_mpr_snap') {
          const tag = String(body.playerTag || '').trim().slice(0, 48);
          const delta = clampIntServer(body.delta, -10, 20, 1);
          if (tag) {
            const nextVal = Math.max(0, Number(room.mprSnaps[tag] || 0) + delta);
            room.mprSnaps[tag] = nextVal;
            if (room.gameState) {
              if (!room.gameState.playerSnaps || typeof room.gameState.playerSnaps !== 'object') {
                room.gameState.playerSnaps = {};
              }
              room.gameState.playerSnaps[tag] = nextVal;
            }
            room.seq += 1;
            room.updatedAt = now;
          }
        } else if (action === 'flush_watch_queue') {
          const items = Array.isArray(body.queue) ? body.queue.slice(0, 80) : [];
          let applied = 0;
          for (const item of items) {
            if (!item || typeof item !== 'object') continue;
            const dId = String(item.id || '').trim().slice(0, 64);
            if (dId && room.appliedDedupeIds.has(dId)) continue;
            if (dId) room.appliedDedupeIds.add(dId);
            if (item.kind === 'mpr' && item.playerTag) {
              const t = String(item.playerTag).slice(0, 48);
              room.mprSnaps[t] = Math.max(
                0,
                Number(room.mprSnaps[t] || 0) + clampIntServer(item.delta, -5, 10, 1)
              );
              applied++;
            } else if (item.kind === 'score' && room.gameState) {
              const pts = clampIntServer(item.points, -8, 8, 0);
              if (item.side === 'away') {
                room.gameState.awayScore = clampIntServer(
                  (room.gameState.awayScore || 0) + pts,
                  0,
                  250,
                  0
                );
              } else {
                room.gameState.homeScore = clampIntServer(
                  (room.gameState.homeScore || 0) + pts,
                  0,
                  250,
                  0
                );
              }
              applied++;
            } else if (item.kind === 'snapshot' && item.gameState) {
              const norm = normalizeCrossDeviceGameState(item.gameState);
              if (norm) {
                room.gameState = norm;
                applied++;
              }
            }
          }
          if (room.appliedDedupeIds.size > 800) {
            const keep = [...room.appliedDedupeIds].slice(-400);
            room.appliedDedupeIds = new Set(keep);
          }
          if (applied > 0) {
            room.seq += 1;
            room.updatedAt = now;
          }
        } else if (action === 'sync_profile' && body.profile && typeof body.profile === 'object') {
          const p = body.profile;
          const pins = Array.isArray(p.top8Pins)
            ? p.top8Pins.slice(0, 8).map((s) => String(s || '').trim().slice(0, 60)).filter(Boolean)
            : [];
          room.syncedProfile = {
            updatedAt: now,
            top8Pins: pins,
            levelId: String(p.levelId || 'youth_flag').slice(0, 40),
            awayName: String(p.awayName || '').slice(0, 44),
            homeName: String(p.homeName || '').slice(0, 44),
            awayColor: normalizeHex(p.awayColor, '#C44D21'),
            homeColor: normalizeHex(p.homeColor, '#1B5E3A'),
          };
          room.seq += 1;
          room.updatedAt = now;
        }

        sendJson(res, 200, {
          ok: true,
          pin,
          tickerId: room.tickerId,
          seq: room.seq,
          updatedAt: room.updatedAt,
          peers: [...room.peers.values()],
          mprSnaps: room.mprSnaps,
          spotterCount: room.spotterEvents.length,
          syncedProfile: room.syncedProfile,
        });
      } catch (err) {
        sendJson(res, 400, {
          error: err instanceof Error ? err.message : 'Unable to process V10 Mesh update.',
        });
      }
      return;
    }
  }

  // Sideline Push-to-Talk "Coach Headset" Walkie-Talkie Audio Burst over Crew Co-Op
  if (pathname === '/api/crew-sync/ptt' && method === 'POST') {
    pruneCrewSyncRooms();
    try {
      const body = await readJsonBody(req, 320000);
      const code = String(body.code || '')
        .trim()
        .toUpperCase()
        .replace(/[^A-Z0-9]/g, '');
      if (!/^[A-Z0-9]{4,10}$/.test(code)) {
        sendJson(res, 400, { error: 'Valid 4-10 character Crew Code required.' });
        return;
      }
      const clientId = String(body.clientId || 'crew_phone').trim().slice(0, 36);
      const memberName = String(body.memberName || 'Coach').trim().slice(0, 24) || 'Coach';
      const audioBase64 = String(body.audioBase64 || '').trim().slice(0, 260000);
      const audioMime = String(body.audioMime || 'audio/wav').trim().slice(0, 40);
      const quickCall = String(body.quickCall || '').trim().slice(0, 140);

      if (!audioBase64 && !quickCall) {
        sendJson(res, 400, { error: 'Audio clip or tactical call required.' });
        return;
      }

      let room = crewSyncRooms.get(code);
      if (!room) {
        room = {
          seq: 1,
          lastClientId: clientId,
          lastRole: 'all',
          clockRunning: false,
          updatedAt: Date.now(),
          members: new Map(),
          gameState: null,
          ptt: null,
        };
      }
      const nextPttSeq = (room.ptt?.seq || 0) + 1;
      room.ptt = {
        seq: nextPttSeq,
        senderId: clientId,
        senderName: memberName,
        audioBase64,
        audioMime,
        quickCall,
        at: Date.now(),
      };
      room.updatedAt = Date.now();
      crewSyncRooms.set(code, room);
      sendJson(res, 200, { ok: true, code, pttSeq: nextPttSeq, at: room.ptt.at });
    } catch (err) {
      sendJson(res, 400, {
        error: err instanceof Error ? err.message : 'Unable to send PTT audio burst.',
      });
    }
    return;
  }

  // Multi-Phone "2-Parent Sideline Crew" Co-Op Sync (Role-Split: Spotter vs Clock Operator vs All)
  if (pathname === '/api/crew-sync') {
    pruneCrewSyncRooms();
    if (method === 'GET') {
      const code = String(parsedUrl.searchParams.get('code') || '')
        .trim()
        .toUpperCase()
        .replace(/[^A-Z0-9]/g, '');
      if (!/^[A-Z0-9]{4,10}$/.test(code)) {
        sendJson(res, 400, { error: 'Valid 4-10 character Crew Code required.' });
        return;
      }
      const clientId = String(parsedUrl.searchParams.get('clientId') || '').trim().slice(0, 36);
      const memberName = String(parsedUrl.searchParams.get('memberName') || '').trim().slice(0, 24);
      const role = String(parsedUrl.searchParams.get('role') || '').trim().slice(0, 16);
      const room = crewSyncRooms.get(code);
      if (!room) {
        sendJson(res, 404, { error: 'No active 2-Parent Crew session for this code yet.' });
        return;
      }
      if (clientId && memberName) {
        room.members.set(clientId, {
          clientId,
          name: memberName,
          role: ['spotter', 'clock', 'all'].includes(role) ? role : 'all',
          updatedAt: Date.now(),
        });
      }
      const members = [...room.members.values()].map((m) => ({
        name: m.name,
        role: m.role,
        updatedAt: m.updatedAt,
      }));
      sendJson(res, 200, {
        ok: true,
        code,
        seq: room.seq,
        lastClientId: room.lastClientId,
        lastRole: room.lastRole,
        clockRunning: Boolean(room.clockRunning),
        updatedAt: room.updatedAt,
        members,
        gameState: room.gameState,
        ptt: room.ptt || null,
      });
      return;
    }

    if (method === 'POST') {
      try {
        const body = await readJsonBody(req, 65536);
        const code = String(body.code || '')
          .trim()
          .toUpperCase()
          .replace(/[^A-Z0-9]/g, '');
        if (!/^[A-Z0-9]{4,10}$/.test(code)) {
          sendJson(res, 400, { error: 'Valid 4-10 character Crew Code required.' });
          return;
        }
        const rawGame =
          typeof body.gameState === 'string' ? JSON.parse(body.gameState) : body.gameState;
        const normalizedIncoming = normalizeCrossDeviceGameState(rawGame);
        if (!normalizedIncoming) {
          sendJson(res, 400, { error: 'Valid gameState object required.' });
          return;
        }
        const clientId = String(body.clientId || 'crew_phone').trim().slice(0, 36);
        const memberName = String(body.memberName || 'Parent').trim().slice(0, 24) || 'Parent';
        const rawRole = String(body.role || 'all').trim().toLowerCase();
        const role = ['spotter', 'clock', 'all'].includes(rawRole) ? rawRole : 'all';

        const existing = crewSyncRooms.get(code);
        const mergedGame = existing?.gameState
          ? mergeRoleSplitCrewState(existing.gameState, normalizedIncoming, role)
          : normalizedIncoming;
        const mergedClockRunning =
          role === 'spotter' && existing
            ? Boolean(existing.clockRunning)
            : Boolean(body.clockRunning);
        const seq = (existing ? existing.seq : 0) + 1;
        const updatedAt = Date.now();
        const membersMap = existing?.members instanceof Map ? existing.members : new Map();
        membersMap.set(clientId, {
          clientId,
          name: memberName,
          role,
          updatedAt,
        });

        crewSyncRooms.set(code, {
          seq,
          lastClientId: clientId,
          lastRole: role,
          clockRunning: mergedClockRunning,
          updatedAt,
          members: membersMap,
          gameState: mergedGame,
          ptt: existing?.ptt || null,
        });

        const members = [...membersMap.values()].map((m) => ({
          name: m.name,
          role: m.role,
          updatedAt: m.updatedAt,
        }));
        sendJson(res, 200, {
          ok: true,
          code,
          seq,
          role,
          clockRunning: mergedClockRunning,
          updatedAt,
          members,
          gameState: mergedGame,
          ptt: existing?.ptt || null,
        });
      } catch (err) {
        sendJson(res, 400, {
          error: err instanceof Error ? err.message : 'Unable to update 2-Parent Crew Sync.',
        });
      }
      return;
    }
  }

  // Standalone Google Pixel Watch 4 <-> Pixel Phone <-> Web Two-Way Live Sync
  if (pathname === '/api/watch-sync') {
    pruneWatchSyncRooms();
    if (method === 'GET') {
      const pin = String(parsedUrl.searchParams.get('pin') || '')
        .replace(/[^0-9]/g, '')
        .trim();
      if (!/^[0-9]{6}$/.test(pin)) {
        sendJson(res, 400, { error: 'Valid 6-digit numeric Watch Sync PIN required.' });
        return;
      }
      const room = watchSyncRooms.get(pin);
      if (!room) {
        sendJson(res, 404, { error: 'No active Watch Sync session for this 6-digit PIN yet.' });
        return;
      }
      res.writeHead(200, {
        'Content-Type': 'application/json; charset=utf-8',
        'Cache-Control': 'no-store',
        'X-Content-Type-Options': 'nosniff',
      });
      res.end(
        JSON.stringify({
          ok: true,
          pin,
          seq: room.seq,
          source: room.source,
          clockRunning: Boolean(room.clockRunning),
          updatedAt: room.updatedAt,
          gameState: room.gameState,
        })
      );
      return;
    }

    if (method === 'POST') {
      try {
        const body = await readJsonBody(req, 65536);
        const pin = String(body.pin || '')
          .replace(/[^0-9]/g, '')
          .trim();
        if (!/^[0-9]{6}$/.test(pin)) {
          sendJson(res, 400, { error: 'Valid 6-digit numeric Watch Sync PIN required.' });
          return;
        }
        const rawGame =
          typeof body.gameState === 'string' ? JSON.parse(body.gameState) : body.gameState;
        const normalizedGame = normalizeCrossDeviceGameState(rawGame);
        if (!normalizedGame) {
          sendJson(res, 400, { error: 'Valid gameState object required.' });
          return;
        }
        const source = String(body.source || 'watch4')
          .trim()
          .slice(0, 20);
        const existing = watchSyncRooms.get(pin);
        const seq = (existing ? existing.seq : 0) + 1;
        const updatedAt = Date.now();
        const clockRunning = Boolean(body.clockRunning);

        watchSyncRooms.set(pin, {
          seq,
          source,
          clockRunning,
          updatedAt,
          gameState: normalizedGame,
        });

        res.writeHead(200, {
          'Content-Type': 'application/json; charset=utf-8',
          'Cache-Control': 'no-store',
          'X-Content-Type-Options': 'nosniff',
        });
        res.end(
          JSON.stringify({
            ok: true,
            pin,
            seq,
            source,
            clockRunning,
            updatedAt,
          })
        );
      } catch (err) {
        sendJson(res, 400, {
          error: err instanceof Error ? err.message : 'Unable to update Watch Sync.',
        });
      }
      return;
    }
  }

  // Native Pixel <-> Live Family Bleacher Cast Sync & Reactions
  if (pathname === '/api/bleacher-cast') {
    pruneBleacherRooms();
    if (method === 'GET') {
      const code = String(parsedUrl.searchParams.get('room') || '')
        .trim()
        .toUpperCase();
      if (!/^[A-Z0-9]{4,12}$/.test(code)) {
        sendJson(res, 400, { error: 'Valid 4-12 character room code required.' });
        return;
      }
      const room = bleacherCastRooms.get(code);
      if (!room) {
        sendJson(res, 404, { error: 'Live Bleacher Cast room not found or ended.' });
        return;
      }
      res.writeHead(200, {
        'Content-Type': 'application/json; charset=utf-8',
        'Cache-Control': 'no-store',
        'X-Content-Type-Options': 'nosniff',
      });
      res.end(
        JSON.stringify({
          roomCode: code,
          updatedAt: room.updatedAt,
          gameState: room.gameState,
          reactions: room.reactions,
          commentary: room.commentary || null,
          picks: Object.values(room.picks || {}),
        })
      );
      return;
    }

    if (method === 'POST') {
      try {
        const body = await readJsonBody(req, 65536);
        const code = String(body.roomCode || '')
          .trim()
          .toUpperCase();
        const token = String(body.writeToken || '').trim();
        if (!/^[A-Z0-9]{4,12}$/.test(code) || token.length < 6) {
          sendJson(res, 400, { error: 'Valid roomCode and writeToken required.' });
          return;
        }
        const existing = bleacherCastRooms.get(code);
        if (existing && existing.writeToken !== token) {
          sendJson(res, 403, { error: 'Room code belongs to another active scorekeeper.' });
          return;
        }
        const gameState =
          typeof body.gameState === 'string' ? JSON.parse(body.gameState) : body.gameState;
        if (!gameState || typeof gameState !== 'object') {
          sendJson(res, 400, { error: 'Valid gameState object required.' });
          return;
        }
        const reactions = existing?.reactions || {
          clap: 0,
          fire: 0,
          football: 0,
          cheer: 0,
          total: 0,
          recent: [],
        };
        const picks = existing?.picks || {};
        const rawCommText = String(body.commentaryText || '')
          .trim()
          .slice(0, 240);
        const rawStinger = String(body.stingerType || '').trim();
        const allowedStingers = new Set(['td', 'charge', 'bell', 'whistle']);
        const cleanStinger = allowedStingers.has(rawStinger) ? rawStinger : '';

        let commentary = existing?.commentary || null;
        if (rawCommText || cleanStinger) {
          commentary = {
            seq: (existing?.commentary?.seq || 0) + 1,
            text: rawCommText,
            stinger: cleanStinger,
            at: Date.now(),
          };
        }

        const updatedAt = Date.now();
        bleacherCastRooms.set(code, {
          writeToken: token,
          updatedAt,
          gameState,
          reactions,
          commentary,
          picks,
        });
        res.writeHead(200, {
          'Content-Type': 'application/json; charset=utf-8',
          'Cache-Control': 'no-store',
          'X-Content-Type-Options': 'nosniff',
        });
        res.end(
          JSON.stringify({
            ok: true,
            roomCode: code,
            updatedAt,
            shareUrl: `https://sideline-family.cloud.run/?cast=${code}`,
            reactions,
            commentary,
            picks: Object.values(picks),
          })
        );
      } catch (err) {
        sendJson(res, 400, {
          error: err instanceof Error ? err.message : 'Unable to update Bleacher Cast.',
        });
      }
      return;
    }
  }

  // Interactive Family "Bleacher Pick'em" Predictions on Live QR Cast (?cast=XXXXXX)
  if (pathname === '/api/bleacher-cast/pick' && method === 'POST') {
    try {
      const body = await readJsonBody(req, 8192);
      const code = String(body.roomCode || '')
        .trim()
        .toUpperCase();
      const room = bleacherCastRooms.get(code);
      if (!room) {
        sendJson(res, 404, { error: 'Live Bleacher Cast room not found.' });
        return;
      }
      const fanName = String(body.fanName || '')
        .trim()
        .slice(0, 22);
      if (!fanName) {
        sendJson(res, 400, { error: 'Enter your name for Family Pick-em.' });
        return;
      }
      const winnerSide = body.winnerSide === 'home' ? 'home' : 'away';
      const totalChoice = body.totalChoice === 'under' ? 'under' : 'over';
      const totalLine = Number.isFinite(Number(body.totalLine))
        ? Number(body.totalLine)
        : 34.5;
      const mvpPick = String(body.mvpPick || '')
        .trim()
        .slice(0, 36);

      if (!room.picks) room.picks = {};
      const key = fanName.toLowerCase();
      if (!room.picks[key] && Object.keys(room.picks).length >= 50) {
        sendJson(res, 400, { error: 'Family Pick-em board is full (50 entries).' });
        return;
      }
      room.picks[key] = {
        fanName,
        winnerSide,
        totalChoice,
        totalLine,
        mvpPick,
        updatedAt: Date.now(),
      };
      sendJson(res, 200, { ok: true, picks: Object.values(room.picks) });
    } catch {
      sendJson(res, 400, { error: 'Invalid Pick-em submission.' });
    }
    return;
  }

  if (pathname === '/api/bleacher-cast/react' && method === 'POST') {
    try {
      const body = await readJsonBody(req, 4096);
      const code = String(body.roomCode || '')
        .trim()
        .toUpperCase();
      const kind = String(body.kind || 'football').trim();
      const sender = String(body.sender || 'Family Fan')
        .trim()
        .slice(0, 22);
      const room = bleacherCastRooms.get(code);
      if (!room) {
        sendJson(res, 404, { error: 'Live Bleacher Cast room not found.' });
        return;
      }
      const allowed = ['clap', 'fire', 'football', 'cheer'];
      const key = allowed.includes(kind) ? kind : 'football';
      room.reactions[key] = (room.reactions[key] || 0) + 1;
      room.reactions.total = (room.reactions.total || 0) + 1;
      const emojiMap = { clap: 'CLAP', fire: 'FIRE', football: 'BALL', cheer: 'CHEER' };
      room.reactions.recent.unshift({
        emoji: emojiMap[key],
        sender: sender || 'Bleachers',
        at: Date.now(),
      });
      if (room.reactions.recent.length > 10) {
        room.reactions.recent.length = 10;
      }
      sendJson(res, 200, { ok: true, reactions: room.reactions });
    } catch {
      sendJson(res, 400, { error: 'Invalid reaction request.' });
    }
    return;
  }

  // Wave 12 (v4.8.0): Saturday Jamboree / 7-on-7 / Flag Tournament Live Hub (?tourney=XXXXXX)
  if (pathname === '/api/tournament-hub') {
    pruneTournamentRooms();
    if (method === 'GET') {
      const code = String(parsedUrl.searchParams.get('code') || '')
        .trim()
        .toUpperCase();
      if (!/^[A-Z0-9]{4,10}$/.test(code)) {
        sendJson(res, 400, { error: 'Valid 4-10 character tournament code required.' });
        return;
      }
      const entry = tournamentRooms.get(code);
      if (!entry) {
        sendJson(res, 404, { error: 'Live Tournament Hub code not found or expired.' });
        return;
      }
      sendJson(res, 200, {
        ok: true,
        code,
        updatedAt: entry.updatedAt,
        shareUrl: `https://sideline-family.cloud.run/?tourney=${code}`,
        tournament: entry.tournament,
      });
      return;
    }

    if (method === 'POST') {
      try {
        const body = await readJsonBody(req, 98304);
        const code = String(body.code || '')
          .trim()
          .toUpperCase();
        const writeToken = String(body.writeToken || '').trim();
        if (!/^[A-Z0-9]{4,10}$/.test(code) || writeToken.length < 8) {
          sendJson(res, 400, { error: 'Valid tournament code and writeToken required.' });
          return;
        }
        const existing = tournamentRooms.get(code);
        if (existing && existing.writeToken !== writeToken) {
          sendJson(res, 403, { error: 'Tournament code belongs to another Tournament Director.' });
          return;
        }
        const rawTourney =
          typeof body.tournament === 'string' ? JSON.parse(body.tournament) : body.tournament;
        if (!rawTourney || typeof rawTourney !== 'object') {
          sendJson(res, 400, { error: 'Valid tournament payload required.' });
          return;
        }

        const sanitizeTeams = Array.isArray(rawTourney.teams)
          ? rawTourney.teams
              .map((t) => String(t || '').trim().slice(0, 44))
              .filter(Boolean)
              .slice(0, 16)
          : [];
        const sanitizeGames = (arr) =>
          (Array.isArray(arr) ? arr : []).slice(0, 48).map((g, idx) => ({
            id: String(g?.id || `g_${idx + 1}`).slice(0, 32),
            round: String(g?.round || 'Pool').slice(0, 32),
            field: String(g?.field || 'Field 1').slice(0, 24),
            kickoff: String(g?.kickoff || '').slice(0, 24),
            away: String(g?.away || 'TBD').slice(0, 44),
            home: String(g?.home || 'TBD').slice(0, 44),
            awayScore:
              g?.awayScore === '' || g?.awayScore === null || g?.awayScore === undefined
                ? null
                : Math.max(0, Math.min(200, Math.trunc(Number(g.awayScore) || 0))),
            homeScore:
              g?.homeScore === '' || g?.homeScore === null || g?.homeScore === undefined
                ? null
                : Math.max(0, Math.min(200, Math.trunc(Number(g.homeScore) || 0))),
            status: String(g?.status || 'Scheduled').slice(0, 20),
          }));

        const tournament = {
          title: String(rawTourney.title || 'Saturday Football Jamboree').trim().slice(0, 72),
          divisionLabel: String(rawTourney.divisionLabel || '').trim().slice(0, 48),
          venue: String(rawTourney.venue || '').trim().slice(0, 64),
          fieldCount: Math.max(1, Math.min(8, Math.trunc(Number(rawTourney.fieldCount) || 2))),
          teams: sanitizeTeams,
          poolGames: sanitizeGames(rawTourney.poolGames),
          bracketGames: sanitizeGames(rawTourney.bracketGames),
        };
        const updatedAt = Date.now();
        tournamentRooms.set(code, {
          writeToken,
          updatedAt,
          tournament,
        });
        sendJson(res, 200, {
          ok: true,
          code,
          updatedAt,
          shareUrl: `https://sideline-family.cloud.run/?tourney=${code}`,
          tournament,
        });
      } catch (err) {
        sendJson(res, 400, {
          error: err instanceof Error ? err.message : 'Unable to publish Tournament Hub.',
        });
      }
      return;
    }
  }

  // V5.0 Major (Wave 13): Multi-Parent "Press-Box Stat Crew" Split Mode (Offense Logger + Defensive Tackle/Flag-Pull Logger)
  if (pathname === '/api/press-box-crew') {
    prunePressBoxRooms();
    if (method === 'GET') {
      const code = String(parsedUrl.searchParams.get('room') || '')
        .trim()
        .toUpperCase();
      if (!/^[A-Z0-9]{4,10}$/.test(code)) {
        sendJson(res, 400, { error: 'Valid 4-10 character Press-Box room code required.' });
        return;
      }
      const room = pressBoxRooms.get(code);
      if (!room) {
        sendJson(res, 200, {
          ok: true,
          roomCode: code,
          updatedAt: Date.now(),
          matchupLabel: '',
          spotters: [],
          events: [],
          rosterTotals: [],
        });
        return;
      }
      sendJson(res, 200, {
        ok: true,
        roomCode: code,
        updatedAt: room.updatedAt,
        matchupLabel: room.matchupLabel || '',
        spotters: [...room.spotters.values()],
        events: room.events.slice(-160),
        rosterTotals: summarizePressBoxEvents(room.events),
      });
      return;
    }

    if (method === 'POST') {
      try {
        const body = await readJsonBody(req, 65536);
        const code = String(body.roomCode || '')
          .trim()
          .toUpperCase();
        if (!/^[A-Z0-9]{4,10}$/.test(code)) {
          sendJson(res, 400, { error: 'Valid 4-10 character roomCode required.' });
          return;
        }
        const spotterName = String(body.spotterName || 'Sideline Spotter')
          .trim()
          .slice(0, 28);
        const role = String(body.role || 'defense')
          .trim()
          .slice(0, 20);
        const matchupLabel = String(body.matchupLabel || '')
          .trim()
          .slice(0, 80);
        const action = String(body.action || 'append').trim();

        let room = pressBoxRooms.get(code);
        if (!room) {
          room = {
            updatedAt: Date.now(),
            matchupLabel,
            spotters: new Map(),
            events: [],
          };
          pressBoxRooms.set(code, room);
        }
        if (matchupLabel) {
          room.matchupLabel = matchupLabel;
        }
        room.spotters.set(`${spotterName}::${role}`, {
          name: spotterName,
          role,
          seenAt: Date.now(),
        });

        const allowedTypes = new Set([
          'rush',
          'rec',
          'td',
          'tackle',
          'flag_pull',
          'tfl',
          'sack',
          'pbu',
          'int',
          'ff',
        ]);

        if (action === 'clear') {
          room.events = [];
        } else if (action === 'undo') {
          for (let i = room.events.length - 1; i >= 0; i--) {
            if (room.events[i].spotterName === spotterName) {
              room.events.splice(i, 1);
              break;
            }
          }
        } else if (action === 'append' && body.event && typeof body.event === 'object') {
          const ev = body.event;
          const statType = String(ev.statType || '').trim();
          const athlete = String(ev.athlete || '')
            .trim()
            .slice(0, 44);
          if (allowedTypes.has(statType) && athlete) {
            const eventId = String(ev.id || `pb_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`).slice(0, 40);
            if (!room.events.some((x) => x.id === eventId)) {
              room.events.push({
                id: eventId,
                side: ev.side === 'away' ? 'away' : 'home',
                athlete,
                statType,
                yards: Math.max(-40, Math.min(109, Math.trunc(Number(ev.yards || 0)))),
                periodLabel: String(ev.periodLabel || '').slice(0, 14),
                spotterName,
                role,
                at: Date.now(),
              });
              if (room.events.length > 500) {
                room.events = room.events.slice(-500);
              }
            }
          }
        }

        room.updatedAt = Date.now();
        sendJson(res, 200, {
          ok: true,
          roomCode: code,
          updatedAt: room.updatedAt,
          matchupLabel: room.matchupLabel,
          spotters: [...room.spotters.values()],
          events: room.events.slice(-160),
          rosterTotals: summarizePressBoxEvents(room.events),
        });
      } catch (err) {
        sendJson(res, 400, {
          error: err instanceof Error ? err.message : 'Unable to update Press-Box Crew room.',
        });
      }
      return;
    }
  }

  // V6.0 Major #2: Multi-Season Athlete Career & Recruiting Portfolio Vault (?athlete=XXXXXX)
  if (pathname === '/api/athlete-vault') {
    pruneV6Stores();
    if (method === 'GET') {
      const code = String(parsedUrl.searchParams.get('code') || '')
        .trim()
        .toUpperCase();
      if (!/^[A-Z0-9]{4,12}$/.test(code)) {
        sendJson(res, 400, { error: 'Valid 4-12 character athlete profile code required.' });
        return;
      }
      const entry = athleteVaultProfiles.get(code);
      if (!entry) {
        sendJson(res, 404, { error: 'Athlete Career Vault code not found or expired.' });
        return;
      }
      sendJson(res, 200, {
        ok: true,
        code,
        updatedAt: entry.updatedAt,
        shareUrl: `https://sideline-family.cloud.run/?athlete=${code}`,
        profile: entry.profile,
      });
      return;
    }

    if (method === 'POST') {
      try {
        const body = await readJsonBody(req, 65536);
        const code = String(body.code || '')
          .trim()
          .toUpperCase();
        const writeToken = String(body.writeToken || '').trim();
        if (!/^[A-Z0-9]{4,12}$/.test(code) || writeToken.length < 8) {
          sendJson(res, 400, { error: 'Valid code and writeToken required.' });
          return;
        }
        const existing = athleteVaultProfiles.get(code);
        if (existing && existing.writeToken !== writeToken) {
          sendJson(res, 403, { error: 'Athlete code belongs to another family vault.' });
          return;
        }
        const raw = typeof body.profile === 'string' ? JSON.parse(body.profile) : body.profile;
        if (!raw || typeof raw !== 'object' || !String(raw.name || '').trim()) {
          sendJson(res, 400, { error: 'Valid athlete profile object with name required.' });
          return;
        }
        const profile = {
          name: String(raw.name || '').trim().slice(0, 56),
          jersey: String(raw.jersey || '').trim().slice(0, 8),
          position: String(raw.position || 'ATH').trim().slice(0, 24),
          gradYear: String(raw.gradYear || '').trim().slice(0, 12),
          schoolOrClub: String(raw.schoolOrClub || '').trim().slice(0, 64),
          heightWeight: String(raw.heightWeight || '').trim().slice(0, 32),
          gpaOrAcademic: String(raw.gpaOrAcademic || '').trim().slice(0, 32),
          highlightUrl: String(raw.highlightUrl || '').trim().slice(0, 220),
          combineBest40: String(raw.combineBest40 || '').trim().slice(0, 20),
          gamesLogged: Math.max(0, Math.trunc(Number(raw.gamesLogged || 0))),
          careerTouchdowns: Math.max(0, Math.trunc(Number(raw.careerTouchdowns || 0))),
          careerPoints: Math.max(0, Math.trunc(Number(raw.careerPoints || 0))),
          careerPlaysInvolved: Math.max(0, Math.trunc(Number(raw.careerPlaysInvolved || 0))),
          seasons: Array.isArray(raw.seasons)
            ? raw.seasons.slice(0, 10).map((s) => ({
                label: String(s?.label || '').slice(0, 36),
                games: Math.max(0, Math.trunc(Number(s?.games || 0))),
                tds: Math.max(0, Math.trunc(Number(s?.tds || 0))),
                pts: Math.max(0, Math.trunc(Number(s?.pts || 0))),
              }))
            : [],
          bioNote: String(raw.bioNote || '').trim().slice(0, 280),
        };
        const updatedAt = Date.now();
        athleteVaultProfiles.set(code, { writeToken, updatedAt, profile });
        sendJson(res, 200, {
          ok: true,
          code,
          updatedAt,
          shareUrl: `https://sideline-family.cloud.run/?athlete=${code}`,
          profile,
        });
      } catch (err) {
        sendJson(res, 400, {
          error: err instanceof Error ? err.message : 'Unable to publish Athlete Career Vault.',
        });
      }
      return;
    }
  }

  // V6.0 Major #5: Club / League Commissioner Portal (?league_hub=XXXXXX)
  if (pathname === '/api/league-commissioner') {
    pruneV6Stores();
    if (method === 'GET') {
      const code = String(parsedUrl.searchParams.get('code') || '')
        .trim()
        .toUpperCase();
      if (!/^[A-Z0-9]{4,12}$/.test(code)) {
        sendJson(res, 400, { error: 'Valid 4-12 character League Portal code required.' });
        return;
      }
      const hub = leagueCommissionerHubs.get(code);
      if (!hub) {
        sendJson(res, 200, {
          ok: true,
          code,
          exists: false,
          leagueName: '',
          divisionLabel: '',
          seasonYear: '2026-2027',
          games: [],
          standings: [],
          topPerformers: [],
        });
        return;
      }
      const computed = computeLeaguePortalStandings(hub.games);
      sendJson(res, 200, {
        ok: true,
        code,
        exists: true,
        updatedAt: hub.updatedAt,
        shareUrl: `https://sideline-family.cloud.run/?league_hub=${code}`,
        leagueName: hub.leagueName,
        divisionLabel: hub.divisionLabel,
        seasonYear: hub.seasonYear,
        games: hub.games.slice(-120),
        standings: computed.standings,
        topPerformers: computed.topPerformers,
      });
      return;
    }

    if (method === 'POST') {
      try {
        const body = await readJsonBody(req, 65536);
        const code = String(body.code || '')
          .trim()
          .toUpperCase();
        if (!/^[A-Z0-9]{4,12}$/.test(code)) {
          sendJson(res, 400, { error: 'Valid 4-12 character League code required.' });
          return;
        }
        const action = String(body.action || 'submit_game').trim();
        let hub = leagueCommissionerHubs.get(code);

        if (action === 'configure') {
          const token = String(body.commissionerToken || '').trim();
          if (token.length < 8) {
            sendJson(res, 400, { error: 'Valid commissionerToken required.' });
            return;
          }
          if (hub && hub.commissionerToken !== token) {
            sendJson(res, 403, { error: 'League code belongs to another Commissioner.' });
            return;
          }
          hub = {
            commissionerToken: token,
            updatedAt: Date.now(),
            leagueName: String(body.leagueName || hub?.leagueName || 'Youth Football League')
              .trim()
              .slice(0, 72),
            divisionLabel: String(body.divisionLabel || hub?.divisionLabel || '')
              .trim()
              .slice(0, 48),
            seasonYear: String(body.seasonYear || hub?.seasonYear || '2026-2027')
              .trim()
              .slice(0, 16),
            games: hub ? hub.games : [],
          };
          leagueCommissionerHubs.set(code, hub);
        } else if (action === 'clear') {
          const token = String(body.commissionerToken || '').trim();
          if (!hub || hub.commissionerToken !== token) {
            sendJson(res, 403, { error: 'Commissioner authorization required to clear results.' });
            return;
          }
          hub.games = [];
          hub.updatedAt = Date.now();
        } else if (action === 'submit_game') {
          if (!hub) {
            hub = {
              commissionerToken: String(body.commissionerToken || `cm_${Date.now()}`).slice(0, 36),
              updatedAt: Date.now(),
              leagueName: String(body.leagueName || 'Community Football League').trim().slice(0, 72),
              divisionLabel: String(body.divisionLabel || '').trim().slice(0, 48),
              seasonYear: '2026-2027',
              games: [],
            };
            leagueCommissionerHubs.set(code, hub);
          }
          const g = body.game || {};
          const awayName = String(g.awayName || '').trim().slice(0, 44);
          const homeName = String(g.homeName || '').trim().slice(0, 44);
          if (!awayName || !homeName) {
            sendJson(res, 400, { error: 'Both awayName and homeName required.' });
            return;
          }
          const gameId = String(g.id || `lg_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`).slice(0, 40);
          const existingIdx = hub.games.findIndex((x) => x.id === gameId);
          const record = {
            id: gameId,
            awayName,
            homeName,
            awayScore: Math.max(0, Math.min(200, Math.trunc(Number(g.awayScore || 0)))),
            homeScore: Math.max(0, Math.min(200, Math.trunc(Number(g.homeScore || 0)))),
            division: String(g.division || hub.divisionLabel || '').slice(0, 40),
            mvpPlayer: String(g.mvpPlayer || '').trim().slice(0, 44),
            mvpTeam: String(g.mvpTeam || '').trim().slice(0, 44),
            submittedBy: String(g.submittedBy || 'Scorekeeper').trim().slice(0, 28),
            playedAt: String(g.playedAt || new Date().toISOString().slice(0, 10)).slice(0, 24),
          };
          if (existingIdx >= 0) hub.games[existingIdx] = record;
          else hub.games.push(record);
          if (hub.games.length > 240) hub.games = hub.games.slice(-240);
          hub.updatedAt = Date.now();
        }

        const computed = computeLeaguePortalStandings(hub?.games || []);
        sendJson(res, 200, {
          ok: true,
          code,
          exists: Boolean(hub),
          updatedAt: hub?.updatedAt || Date.now(),
          shareUrl: `https://sideline-family.cloud.run/?league_hub=${code}`,
          leagueName: hub?.leagueName || '',
          divisionLabel: hub?.divisionLabel || '',
          seasonYear: hub?.seasonYear || '2026-2027',
          games: (hub?.games || []).slice(-120),
          standings: computed.standings,
          topPerformers: computed.topPerformers,
        });
      } catch (err) {
        sendJson(res, 400, {
          error: err instanceof Error ? err.message : 'Unable to update League Commissioner Portal.',
        });
      }
      return;
    }
  }

  // V6.0 Major #4: Dual-Wrist Pixel Watch 4 & Phone Referee Officiating Crew Sync (/api/ref-crew-sync)
  if (pathname === '/api/ref-crew-sync') {
    pruneV6Stores();
    if (method === 'GET') {
      const pin = String(parsedUrl.searchParams.get('pin') || '')
        .replace(/[^0-9]/g, '')
        .trim();
      if (!/^[0-9]{6}$/.test(pin)) {
        sendJson(res, 400, { error: 'Valid 6-digit numeric Ref Crew PIN required.' });
        return;
      }
      const room = refCrewRooms.get(pin);
      if (!room) {
        sendJson(res, 200, {
          ok: true,
          pin,
          seq: 0,
          officials: [],
          state: null,
          signal: null,
        });
        return;
      }
      sendJson(res, 200, {
        ok: true,
        pin,
        seq: room.seq,
        updatedAt: room.updatedAt,
        officials: [...room.officials.values()],
        state: room.state,
        signal: room.signal,
      });
      return;
    }

    if (method === 'POST') {
      try {
        const body = await readJsonBody(req, 16384);
        const pin = String(body.pin || '')
          .replace(/[^0-9]/g, '')
          .trim();
        if (!/^[0-9]{6}$/.test(pin)) {
          sendJson(res, 400, { error: 'Valid 6-digit numeric Ref Crew PIN required.' });
          return;
        }
        const role = String(body.role || 'Head Referee').trim().slice(0, 28);
        const device = String(body.device || 'Pixel Watch 4').trim().slice(0, 24);
        let room = refCrewRooms.get(pin);
        if (!room) {
          room = { seq: 0, updatedAt: Date.now(), officials: new Map(), state: null, signal: null };
          refCrewRooms.set(pin, room);
        }
        room.officials.set(`${role}::${device}`, { role, device, seenAt: Date.now() });
        if (body.state && typeof body.state === 'object') {
          const s = body.state;
          room.state = {
            period: clampIntServer(s.period, 1, 9, 1),
            clockSeconds: clampIntServer(s.clockSeconds, 0, 3600, 720),
            clockRunning: Boolean(s.clockRunning),
            playClockSeconds: clampIntServer(s.playClockSeconds, 0, 60, 40),
            playClockRunning: Boolean(s.playClockRunning),
            down: clampIntServer(s.down, 1, 4, 1),
            yardsToGo: clampIntServer(s.yardsToGo, 1, 99, 10),
            ballOn: clampIntServer(s.ballOn, 1, 99, 25),
            awayScore: clampIntServer(s.awayScore, 0, 250, 0),
            homeScore: clampIntServer(s.homeScore, 0, 250, 0),
            updatedBy: role,
          };
          room.seq += 1;
        }
        const sigType = String(body.signalType || '').trim();
        if (['whistle', 'flag', 'ready', 'two_min'].includes(sigType)) {
          room.signal = {
            seq: (room.signal?.seq || 0) + 1,
            type: sigType,
            sender: role,
            note: String(body.signalNote || '').trim().slice(0, 64),
            at: Date.now(),
          };
          room.seq += 1;
        }
        room.updatedAt = Date.now();
        sendJson(res, 200, {
          ok: true,
          pin,
          seq: room.seq,
          updatedAt: room.updatedAt,
          officials: [...room.officials.values()],
          state: room.state,
          signal: room.signal,
        });
      } catch (err) {
        sendJson(res, 400, {
          error: err instanceof Error ? err.message : 'Unable to update Ref Crew Sync.',
        });
      }
      return;
    }
  }

  // V7.0 Major #4: Silent Coach-to-Wrist Pixel Watch 4 Huddle Play-Caller (/api/wrist-playcall)
  if (pathname === '/api/wrist-playcall') {
    pruneV7Stores();
    if (method === 'GET') {
      const pin = String(parsedUrl.searchParams.get('pin') || '').trim().replace(/\D/g, '');
      if (pin.length !== 6) {
        sendJson(res, 400, { error: 'Provide a valid 6-digit Huddle Play-Call PIN.' });
        return;
      }
      const room = wristPlaycallRooms.get(pin);
      sendJson(res, 200, {
        ok: true,
        pin,
        room: room || { seq: 0, updatedAt: 0, currentCall: null, history: [] },
      });
      return;
    }
    if (method === 'POST') {
      try {
        const body = await readJsonBody(req);
        const pin = String(body.pin || '').trim().replace(/\D/g, '');
        if (pin.length !== 6) {
          sendJson(res, 400, { error: 'Provide a valid 6-digit Huddle Play-Call PIN.' });
          return;
        }
        let room = wristPlaycallRooms.get(pin);
        if (!room) {
          room = { seq: 0, updatedAt: Date.now(), currentCall: null, history: [] };
          wristPlaycallRooms.set(pin, room);
        }
        const code = String(body.code || '').trim().slice(0, 8) || '101';
        const word = String(body.word || '').trim().toUpperCase().slice(0, 24) || 'HUDDLE';
        const color = String(body.color || 'GOLD').trim().toUpperCase().slice(0, 12);
        const playName = String(body.playName || body.play || '').trim().slice(0, 80) || 'Base Concept';
        const formation = String(body.formation || '').trim().slice(0, 48);
        const coachName = String(body.coachName || 'Coach').trim().slice(0, 36);
        const notes = String(body.notes || '').trim().slice(0, 120);

        room.seq += 1;
        room.updatedAt = Date.now();
        const callObj = {
          seq: room.seq,
          code,
          word,
          color,
          playName,
          formation,
          coachName,
          notes,
          sentAt: room.updatedAt,
        };
        room.currentCall = callObj;
        room.history = [callObj, ...(room.history || [])].slice(0, 10);
        sendJson(res, 200, { ok: true, pin, room });
      } catch (err) {
        sendJson(res, 400, {
          error: err instanceof Error ? err.message : 'Unable to beam play-call to wrist.',
        });
      }
      return;
    }
  }

  // V7.0 Major #5: Live NFL Playoff Picture & NCAA Conference Standings Center (/api/live-standings)
  if (pathname === '/api/live-standings' && method === 'GET') {
    try {
      const league = String(parsedUrl.searchParams.get('league') || 'nfl').trim().toLowerCase();
      if (league === 'college-football' || league === 'ncaa' || league === 'cfb') {
        const hit = hubCache.get('ncaa_conf_standings_v7');
        if (hit && Date.now() < hit.expiresAt) {
          sendJson(res, 200, { ok: true, league: 'college-football', groups: hit.payload });
          return;
        }
        const json = await fetchJsonWithTimeout(
          'https://site.api.espn.com/apis/v2/sports/football/college-football/standings',
          9500
        );
        const groups = [];
        const extractConfEntries = (entries, confLabel) => {
          const teams = [];
          for (const e of entries || []) {
            const t = e?.team;
            if (!t) continue;
            const sm = {};
            for (const s of e?.stats || []) {
              if (s?.name) {
                sm[s.name] = s.displayValue ?? s.value ?? '';
                sm[`${s.name}_num`] = Number(s.value ?? 0);
              }
            }
            const wins = Math.round(Number(sm.wins_num || 0));
            const losses = Math.round(Number(sm.losses_num || 0));
            const pf = Math.round(Number(sm.pointsFor_num || 0));
            const pa = Math.round(Number(sm.pointsAgainst_num || 0));
            const diff = pf - pa;
            teams.push({
              conference: confLabel,
              teamId: String(t.id || ''),
              name: t.displayName || t.shortDisplayName || t.name || 'School',
              abbrev: t.abbreviation || '',
              logo: resolveEspnTeamLogo(t, 'college-football'),
              colorHex: normalizeHex(t.color, '#1E3A5F'),
              overallRecord: String(sm.overall || `${wins}-${losses}`),
              confRecord: String(sm['vs. Conf.'] || sm.conferenceRecord || sm.leagueWinPercent || '—'),
              wins,
              losses,
              pf,
              pa,
              diff: diff >= 0 ? `+${diff}` : String(diff),
              streak: String(sm.streak || ''),
            });
          }
          return teams;
        };
        for (const child of json?.children || []) {
          const cName = child?.shortName || child?.name || child?.abbreviation || 'Conference';
          let list = [];
          if (Array.isArray(child?.children) && child.children.length > 0) {
            for (const sub of child.children) {
              list.push(...extractConfEntries(sub?.standings?.entries, `${cName} (${sub?.shortName || sub?.name || 'Div'})`));
            }
          } else {
            list = extractConfEntries(child?.standings?.entries, cName);
          }
          if (list.length > 0) {
            groups.push({ groupName: cName, teams: list });
          }
        }
        hubCache.set('ncaa_conf_standings_v7', { expiresAt: Date.now() + 5 * 60 * 1000, payload: groups });
        sendJson(res, 200, { ok: true, league: 'college-football', groups });
        return;
      }

      const nflConfs = await fetchNflStandingsHub();
      const groups = (nflConfs || []).map((c) => ({
        groupName: c.conference,
        teams: c.teams || [],
      }));
      sendJson(res, 200, { ok: true, league: 'nfl', groups });
    } catch (err) {
      sendJson(res, 502, {
        error: err instanceof Error ? err.message : 'Live standings feed temporarily unavailable.',
      });
    }
    return;
  }

  // Live Sideline & Kickoff Stadium Weather, Wind Vector, Precipitation Risk & FG Range Physics
  if (pathname === '/api/sideline-weather' && method === 'GET') {
    try {
      const q = String(parsedUrl.searchParams.get('q') || '').trim();
      const kickoffIso = String(parsedUrl.searchParams.get('kickoffIso') || '').trim();
      const venueName = String(parsedUrl.searchParams.get('venue') || '').trim();
      const indoorDome = parsedUrl.searchParams.get('indoor') === '1';
      let lat = parseFloat(parsedUrl.searchParams.get('lat') || '');
      let lon = parseFloat(parsedUrl.searchParams.get('lon') || '');
      let locationLabel = venueName || '';

      if (q) {
        const isZip = /^[0-9]{5}$/.test(q);
        const geoUrl =
          `https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(q)}&count=3&language=en&format=json` +
          (isZip ? '&countryCode=US' : '');
        const geoJson = await fetchJsonWithTimeout(geoUrl, 6000);
        const hit =
          (Array.isArray(geoJson?.results) &&
            (geoJson.results.find((r) => r.country_code === 'US') || geoJson.results[0])) ||
          null;
        if (hit && typeof hit.latitude === 'number' && typeof hit.longitude === 'number') {
          lat = hit.latitude;
          lon = hit.longitude;
          const cityState = [hit.name, hit.admin1 || hit.country_code].filter(Boolean).join(', ');
          locationLabel = venueName ? `${venueName} (${cityState})` : cityState;
        } else if (!Number.isFinite(lat) || !Number.isFinite(lon)) {
          sendJson(res, 404, {
            error: `Location "${q}" not found. Enter a City, State or 5-digit ZIP code.`,
          });
          return;
        }
      }

      if (!Number.isFinite(lat) || !Number.isFinite(lon)) {
        // Default only when neither q nor GPS coordinates were supplied
        lat = 40.3356;
        lon = -75.9269;
        if (!locationLabel) locationLabel = 'Reading / Berks County, PA';
      } else if (!locationLabel) {
        locationLabel = `${lat.toFixed(3)}°, ${lon.toFixed(3)}°`;
      }

      const cacheKey = `${lat.toFixed(2)},${lon.toFixed(2)}:${locationLabel}:${kickoffIso}:${indoorDome ? '1' : '0'}`;
      const cached = weatherCache.get(cacheKey);
      if (cached && Date.now() < cached.expiresAt) {
        sendJson(res, 200, cached.payload);
        return;
      }

      const wxUrl =
        `https://api.open-meteo.com/v1/forecast?latitude=${lat.toFixed(4)}&longitude=${lon.toFixed(4)}` +
        `&current=temperature_2m,apparent_temperature,relative_humidity_2m,precipitation,weather_code,wind_speed_10m,wind_direction_10m,wind_gusts_10m` +
        `&hourly=temperature_2m,apparent_temperature,precipitation_probability,wind_speed_10m,wind_gusts_10m,weather_code` +
        `&forecast_days=7&timezone=auto&temperature_unit=fahrenheit&wind_speed_unit=mph`;
      const wxJson = await fetchJsonWithTimeout(wxUrl, 7000);
      const cur = wxJson?.current || {};
      if (cur.temperature_2m == null) {
        sendJson(res, 502, { error: 'Live meteorological reading unavailable for this coordinate.' });
        return;
      }
      const tempF = Math.round(Number(cur.temperature_2m));
      const feelsLikeF = Math.round(Number(cur.apparent_temperature ?? tempF));
      const humidity = Math.round(Number(cur.relative_humidity_2m ?? 0));
      const windMph = Math.round(Number(cur.wind_speed_10m ?? 0));
      const windGustMph = Math.round(Number(cur.wind_gusts_10m ?? windMph));
      const windDeg = Math.round(Number(cur.wind_direction_10m ?? 0));
      const weatherCode = Number(cur.weather_code ?? 0);
      const heat = classifyPiaaHeatAlert(feelsLikeF, weatherCode);

      // Parse hourly timeline & match exact kickoff window if kickoffIso was supplied
      const hTimes = Array.isArray(wxJson?.hourly?.time) ? wxJson.hourly.time : [];
      const hTemp = wxJson?.hourly?.temperature_2m || [];
      const hApp = wxJson?.hourly?.apparent_temperature || [];
      const hPop = wxJson?.hourly?.precipitation_probability || [];
      const hWind = wxJson?.hourly?.wind_speed_10m || [];
      const hGust = wxJson?.hourly?.wind_gusts_10m || [];
      const hCode = wxJson?.hourly?.weather_code || [];

      const nowMs = Date.now();
      const targetMs = kickoffIso ? Date.parse(kickoffIso) : NaN;
      let bestIdx = -1;
      let bestDiff = Infinity;
      let nowIdx = 0;
      let nowDiff = Infinity;

      for (let i = 0; i < hTimes.length; i += 1) {
        const tMs = Date.parse(hTimes[i]);
        if (!Number.isFinite(tMs)) continue;
        const dNow = Math.abs(tMs - nowMs);
        if (dNow < nowDiff) {
          nowDiff = dNow;
          nowIdx = i;
        }
        if (Number.isFinite(targetMs)) {
          const dTarget = Math.abs(tMs - targetMs);
          if (dTarget < bestDiff && dTarget <= 6 * 3600 * 1000) {
            bestDiff = dTarget;
            bestIdx = i;
          }
        }
      }

      const buildHourSlot = (idx) => {
        if (idx < 0 || idx >= hTimes.length || hTemp[idx] == null) return null;
        const code = Number(hCode[idx] ?? 0);
        return {
          timeIso: String(hTimes[idx]),
          tempF: Math.round(Number(hTemp[idx])),
          feelsLikeF: Math.round(Number(hApp[idx] ?? hTemp[idx])),
          precipProbPct: Math.round(Number(hPop[idx] ?? 0)),
          windMph: Math.round(Number(hWind[idx] ?? 0)),
          windGustMph: Math.round(Number(hGust[idx] ?? hWind[idx] ?? 0)),
          weatherCode: code,
          weatherText: describeWmoWeather(code),
        };
      };

      const kickoffForecast = bestIdx >= 0 ? buildHourSlot(bestIdx) : null;
      const startStrip = bestIdx >= 0 ? bestIdx : nowIdx;
      const hourlyWindow = [];
      for (let k = startStrip; k < Math.min(hTimes.length, startStrip + 6); k += 1) {
        const slot = buildHourSlot(k);
        if (slot) hourlyWindow.push(slot);
      }

      const evalRef = kickoffForecast || buildHourSlot(nowIdx) || {
        tempF,
        precipProbPct: 0,
        windMph,
        windGustMph,
        weatherCode,
      };
      const precipProbPct = Number(evalRef.precipProbPct || 0);
      const isWetCode = evalRef.weatherCode >= 51;
      let wetBallRisk = 'LOW';
      let fgRangeDeltaYds = 0;
      let kickingAdvisory = '';

      if (indoorDome) {
        wetBallRisk = 'DOME (NONE)';
        fgRangeDeltaYds = 0;
        kickingAdvisory = 'Indoor / Retractable Roof Stadium — On-field kicking & ball security unaffected by outside elements.';
      } else {
        if (precipProbPct >= 60 || evalRef.weatherCode >= 63) wetBallRisk = 'HIGH';
        else if (precipProbPct >= 30 || isWetCode) wetBallRisk = 'MODERATE';

        if (evalRef.tempF < 32) fgRangeDeltaYds -= 3;
        else if (evalRef.tempF < 45) fgRangeDeltaYds -= 2;
        else if (evalRef.tempF > 82) fgRangeDeltaYds += 1;

        if (evalRef.windGustMph >= 25 || evalRef.windMph >= 18) fgRangeDeltaYds -= 5;
        else if (evalRef.windGustMph >= 16 || evalRef.windMph >= 12) fgRangeDeltaYds -= 3;

        if (wetBallRisk === 'HIGH') fgRangeDeltaYds -= 2;

        const parts = [];
        if (fgRangeDeltaYds <= -4) {
          parts.push(`Heavy wind/cold reduces effective FG range by ~${Math.abs(fgRangeDeltaYds)} yds (4th-down GO threshold expands)`);
        } else if (fgRangeDeltaYds < 0) {
          parts.push(`Conditions trim FG range by ~${Math.abs(fgRangeDeltaYds)} yds`);
        } else {
          parts.push('Clean kicking air — standard FG range holds');
        }
        if (wetBallRisk === 'HIGH') {
          parts.push('high wet-ball slickness (favor ground game & two-hand ball security)');
        } else if (wetBallRisk === 'MODERATE') {
          parts.push('keep dry game balls rotated on sideline');
        }
        kickingAdvisory = parts.join(' • ');
      }

      const payload = {
        locationLabel,
        venueName,
        indoorDome,
        latitude: lat,
        longitude: lon,
        tempF,
        feelsLikeF,
        humidity,
        precipProbPct,
        windMph,
        windGustMph,
        windDeg,
        windCardinal: degToCardinal(windDeg),
        weatherCode,
        weatherText: describeWmoWeather(weatherCode),
        heatTier: heat.tier,
        heatBadge: heat.badge,
        wetBallRisk,
        fgRangeDeltaYds,
        kickingAdvisory,
        kickoffForecast,
        hourlyWindow,
        updatedAt: new Date().toISOString(),
      };
      weatherCache.set(cacheKey, { expiresAt: Date.now() + 5 * 60 * 1000, payload });
      sendJson(res, 200, payload);
    } catch (err) {
      sendJson(res, 502, {
        error: 'Weather feed temporarily unavailable',
        detail: err instanceof Error ? err.message : String(err),
      });
    }
    return;
  }

  if (method !== 'GET' && method !== 'HEAD') {
    sendJson(res, 405, { error: 'Method not allowed' });
    return;
  }

  // Flagship Go-To Football Hub API (NFL Standings, NCAA CFP/AP Top 25 Rankings & Photographic News Wire)
  if (pathname === '/api/football-hub') {
    try {
      const section = (parsedUrl.searchParams.get('section') || 'all').trim();
      const tasks = [];
      if (section === 'all' || section === 'standings') {
        tasks.push(fetchNflStandingsHub().catch(() => []));
      } else {
        tasks.push(Promise.resolve(null));
      }
      if (section === 'all' || section === 'rankings') {
        tasks.push(fetchCfbRankingsHub().catch(() => ({ pollName: 'AP Top 25', ranks: [] })));
      } else {
        tasks.push(Promise.resolve(null));
      }
      if (section === 'all' || section === 'news') {
        tasks.push(fetchFootballNewsHub().catch(() => []));
      } else {
        tasks.push(Promise.resolve(null));
      }
      const [nflStandings, cfbRankings, news] = await Promise.all(tasks);
      res.writeHead(200, {
        'Content-Type': 'application/json; charset=utf-8',
        'Cache-Control': 'public, max-age=90',
        'X-Content-Type-Options': 'nosniff',
      });
      res.end(
        JSON.stringify({
          ok: true,
          updatedAt: new Date().toISOString(),
          ...(nflStandings ? { nflStandings } : {}),
          ...(cfbRankings ? { cfbRankings } : {}),
          ...(news ? { news } : {}),
        })
      );
    } catch (err) {
      sendJson(res, 502, {
        error: 'Football Hub feed temporarily unavailable',
        detail: err instanceof Error ? err.message : String(err),
      });
    }
    return;
  }

  // Full Game Center Matchup Summary (Team Stat Comparison Bars, Top Performers w/ Headshots, Scoring Timeline)
  if (pathname === '/api/football-hub/game') {
    const league = (parsedUrl.searchParams.get('league') || 'nfl').trim();
    const eventId = (parsedUrl.searchParams.get('eventId') || '').trim();
    if (!['nfl', 'college-football'].includes(league) || !/^[0-9]{4,14}$/.test(eventId)) {
      sendJson(res, 400, { error: 'Valid league (nfl | college-football) and numeric eventId required.' });
      return;
    }
    try {
      const summary = await fetchGameCenterSummary(league, eventId);
      res.writeHead(200, {
        'Content-Type': 'application/json; charset=utf-8',
        'Cache-Control': 'no-store',
        'X-Content-Type-Options': 'nosniff',
      });
      res.end(JSON.stringify(summary));
    } catch (err) {
      sendJson(res, 502, {
        error: 'Game Center summary temporarily unavailable',
        detail: err instanceof Error ? err.message : String(err),
      });
    }
    return;
  }

  // Wave 8: Live Multi-Game Fantasy Slate Aggregator (PPR / Half-PPR / Standard FPTS across active games)
  if (pathname === '/api/football-hub/fantasy-slate') {
    try {
      const slate = await fetchFantasySlateLive();
      res.writeHead(200, {
        'Content-Type': 'application/json; charset=utf-8',
        'Cache-Control': 'no-store',
        'X-Content-Type-Options': 'nosniff',
      });
      res.end(JSON.stringify(slate));
    } catch (err) {
      sendJson(res, 502, {
        error: 'Fantasy slate feed temporarily unavailable',
        detail: err instanceof Error ? err.message : String(err),
      });
    }
    return;
  }

  // Wave 9: Full NFL & NCAA D1-D3 Team Season Schedule & "Where to Watch" TV Network Guide
  if (pathname === '/api/football-hub/team-schedule') {
    const league = (parsedUrl.searchParams.get('league') || 'nfl').trim();
    const teamId = (parsedUrl.searchParams.get('teamId') || '').trim();
    const abbrev = (parsedUrl.searchParams.get('abbrev') || '').trim();
    if (!['nfl', 'college-football'].includes(league) || (!teamId && !abbrev)) {
      sendJson(res, 400, { error: 'Valid league (nfl | college-football) and teamId or abbrev required.' });
      return;
    }
    try {
      let resolvedKey = /^[0-9]{1,8}$/.test(teamId) ? teamId : '';
      if (!resolvedKey && abbrev) {
        if (league === 'nfl') {
          resolvedKey = abbrev.toLowerCase().replace(/[^a-z0-9]/g, '');
        } else {
          try {
            const all = await loadAllProAndCollegeTeams();
            const hit = all.find(
              (t) =>
                t.league === 'college-football' &&
                String(t.abbreviation || '').toUpperCase() === abbrev.toUpperCase()
            );
            if (hit?.id) resolvedKey = String(hit.id);
          } catch {
            // fallback to abbrev slug
          }
          if (!resolvedKey) resolvedKey = abbrev.toLowerCase().replace(/[^a-z0-9]/g, '');
        }
      }
      const cacheKey = `team_sched_${league}_${resolvedKey}`;
      const hitCache = hubCache.get(cacheKey);
      if (hitCache && Date.now() < hitCache.expiresAt) {
        sendJson(res, 200, hitCache.payload);
        return;
      }

      const url = `https://site.api.espn.com/apis/site/v2/sports/football/${league}/teams/${encodeURIComponent(resolvedKey)}/schedule`;
      const json = await fetchJsonWithTimeout(url, 9000);
      const tm = json?.team || {};
      const myId = String(tm.id || resolvedKey);
      const myAbbr = String(tm.abbreviation || abbrev || '').toUpperCase();

      const extractScoreStr = (sc) => {
        if (sc == null) return '';
        if (typeof sc === 'object') {
          if (sc.displayValue != null) return String(sc.displayValue);
          if (sc.value != null) return String(Math.round(Number(sc.value)));
          return '';
        }
        return String(sc);
      };

      const games = (Array.isArray(json?.events) ? json.events : []).map((ev) => {
        const comp = ev?.competitions?.[0] || {};
        const comps = Array.isArray(comp.competitors) ? comp.competitors : [];
        const me =
          comps.find((c) => String(c?.team?.id || c?.id || '') === myId) ||
          comps.find((c) => String(c?.team?.abbreviation || '').toUpperCase() === myAbbr) ||
          comps[0] ||
          {};
        const opp = comps.find((c) => c !== me) || comps[1] || {};
        const oppTeam = opp.team || {};
        const isHome = me.homeAway === 'home';
        const stType = comp?.status?.type || ev?.status?.type || {};
        const state = String(stType.state || 'pre');
        const completed = Boolean(stType.completed) || state === 'post';
        const myScore = extractScoreStr(me.score);
        const oppScore = extractScoreStr(opp.score);
        let result = '';
        if (completed) {
          if (me.winner === true) result = 'W';
          else if (opp.winner === true) result = 'L';
          else if (myScore !== '' && oppScore !== '' && myScore === oppScore) result = 'T';
        }
        const tvNames = [];
        for (const b of comp.broadcasts || []) {
          for (const nm of b?.names || []) {
            if (nm && !tvNames.includes(nm)) tvNames.push(String(nm));
          }
          if (b?.media?.shortName && !tvNames.includes(b.media.shortName)) {
            tvNames.push(String(b.media.shortName));
          }
        }
        for (const gb of comp.geoBroadcasts || []) {
          const sn = gb?.media?.shortName;
          if (sn && !tvNames.includes(sn)) tvNames.push(String(sn));
        }
        const oppRankRaw = Number(opp?.curatedRank?.current || 99);
        return {
          eventId: String(ev.id || ''),
          dateIso: String(ev.date || comp.date || ''),
          weekText: String(ev?.week?.text || ev?.seasonType?.name || ''),
          seasonType: Number(ev?.seasonType?.type || json?.requestedSeason?.type || 2),
          isHome,
          atVs: isHome ? 'vs' : '@',
          opponentId: String(oppTeam.id || ''),
          opponentName: String(oppTeam.displayName || oppTeam.shortDisplayName || oppTeam.nickname || 'TBD'),
          opponentAbbrev: String(oppTeam.abbreviation || ''),
          opponentLogo: resolveEspnTeamLogo(oppTeam, league),
          opponentRank: oppRankRaw >= 1 && oppRankRaw <= 25 ? oppRankRaw : 0,
          venueName: String(comp?.venue?.fullName || ''),
          venueCity: String(comp?.venue?.address?.city || ''),
          venueState: String(comp?.venue?.address?.state || ''),
          venueIndoor: Boolean(comp?.venue?.indoor),
          broadcast: tvNames.slice(0, 3).join(' / '),
          state,
          completed,
          statusDetail: String(stType.shortDetail || stType.detail || ''),
          myScore,
          oppScore,
          result,
        };
      });

      const payload = {
        ok: true,
        league,
        teamId: String(tm.id || resolvedKey),
        teamName: String(tm.displayName || tm.name || myAbbr),
        teamAbbrev: myAbbr,
        teamLogo: resolveEspnTeamLogo(tm, league),
        teamColorHex: normalizeHex(tm.color, '#1B5E3A'),
        recordSummary: String(tm.recordSummary || ''),
        standingSummary: String(tm.standingSummary || ''),
        seasonLabel: String(json?.season?.displayName || json?.season?.year || ''),
        games,
      };
      hubCache.set(cacheKey, { expiresAt: Date.now() + 3 * 60 * 1000, payload });
      sendJson(res, 200, payload);
    } catch (err) {
      sendJson(res, 502, {
        error: 'Team season schedule temporarily unavailable',
        detail: err instanceof Error ? err.message : String(err),
      });
    }
    return;
  }

  // Wave 9: Live NFL & NCAA Athlete Season Stat Dossier + Game Log
  if (pathname === '/api/football-hub/athlete-dossier') {
    const league = (parsedUrl.searchParams.get('league') || 'nfl').trim();
    let athleteId = (parsedUrl.searchParams.get('athleteId') || '').trim().replace(/[^0-9]/g, '');
    const searchName = (parsedUrl.searchParams.get('name') || '').trim();
    const teamAbbrev = (parsedUrl.searchParams.get('teamAbbrev') || '').trim();
    if (!['nfl', 'college-football'].includes(league) || (!athleteId && !searchName)) {
      sendJson(res, 400, { error: 'Valid league and numeric athleteId (or player name) required.' });
      return;
    }
    try {
      // Resolve numeric athleteId from live team roster when tapped by name + teamAbbrev
      if (!athleteId && searchName && teamAbbrev) {
        let teamIdForLookup = '';
        try {
          const all = await loadAllProAndCollegeTeams();
          const tHit = all.find(
            (t) =>
              t.league === league &&
              String(t.abbreviation || '').toUpperCase() === teamAbbrev.toUpperCase()
          );
          if (tHit?.id) teamIdForLookup = String(tHit.id);
        } catch {
          // optional
        }
        if (teamIdForLookup) {
          try {
            const rost = await loadTeamRoster(league, teamIdForLookup);
            const cleanTarget = searchName.replace(/#\d+/g, '').trim().toLowerCase();
            const pHit = (rost?.players || []).find(
              (p) => String(p.name || '').trim().toLowerCase() === cleanTarget && /^[0-9]+$/.test(String(p.id || ''))
            );
            if (pHit) athleteId = String(pHit.id);
          } catch {
            // optional
          }
        }
      }

      if (!athleteId) {
        sendJson(res, 404, { error: 'Live ESPN athlete ID could not be resolved for this player.' });
        return;
      }

      const cacheKey = `ath_dossier_${league}_${athleteId}`;
      const hitCache = hubCache.get(cacheKey);
      if (hitCache && Date.now() < hitCache.expiresAt) {
        sendJson(res, 200, hitCache.payload);
        return;
      }

      const [bioRaw, ovRaw] = await Promise.all([
        fetchJsonWithTimeout(
          `https://site.web.api.espn.com/apis/common/v3/sports/football/${league}/athletes/${athleteId}`,
          8000
        ).catch(() => ({})),
        fetchJsonWithTimeout(
          `https://site.web.api.espn.com/apis/common/v3/sports/football/${league}/athletes/${athleteId}/overview`,
          8000
        ).catch(() => ({})),
      ]);

      const ath = bioRaw?.athlete || bioRaw || {};
      const tm = ath?.team || {};
      const inj0 = Array.isArray(ath?.injuries) && ath.injuries.length > 0 ? ath.injuries[0] : null;

      // 1. Real Season Stats (Overview statistics splits or bio statsSummary — zero fake numbers)
      const seasonStats = [];
      const ovStats = ovRaw?.statistics;
      if (ovStats && Array.isArray(ovStats.labels) && Array.isArray(ovStats.splits) && ovStats.splits.length > 0) {
        const split = ovStats.splits[0];
        const vals = Array.isArray(split?.stats) ? split.stats : [];
        for (let i = 0; i < Math.min(ovStats.labels.length, vals.length, 10); i += 1) {
          seasonStats.push({
            label: String(ovStats.labels[i] || ''),
            name: String(ovStats.names?.[i] || ovStats.labels[i] || ''),
            value: String(vals[i] ?? '0'),
          });
        }
      } else if (Array.isArray(ath?.statsSummary?.statistics)) {
        for (const st of ath.statsSummary.statistics.slice(0, 8)) {
          seasonStats.push({
            label: String(st.shortDisplayName || st.abbreviation || st.displayName || ''),
            name: String(st.displayName || ''),
            value: String(st.displayValue ?? ''),
          });
        }
      }

      // 2. Real Recent Game Log (up to last 6 games)
      const recentGames = [];
      const gl = ovRaw?.gameLog;
      const glStatBlock = Array.isArray(gl?.statistics) ? gl.statistics[0] : null;
      const glEventsMap = gl?.events && typeof gl.events === 'object' ? gl.events : {};
      if (glStatBlock && Array.isArray(glStatBlock.events)) {
        const labels = Array.isArray(glStatBlock.labels) ? glStatBlock.labels : [];
        for (const row of glStatBlock.events.slice(0, 6)) {
          const evId = String(row?.eventId || '');
          const meta = glEventsMap[evId] || {};
          const opp = meta?.opponent || {};
          const vals = Array.isArray(row?.stats) ? row.stats : [];
          const pairs = [];
          for (let i = 0; i < Math.min(labels.length, vals.length, 6); i += 1) {
            pairs.push(`${labels[i]} ${vals[i]}`);
          }
          recentGames.push({
            eventId: evId,
            gameDate: String(meta.gameDate || ''),
            atVs: String(meta.atVs || 'vs'),
            opponentAbbrev: String(opp.abbreviation || opp.displayName || ''),
            opponentLogo: String(opp.logo || ''),
            gameResult: String(meta.gameResult || ''),
            score: String(meta.score || ''),
            statLine: pairs.join('  •  '),
          });
        }
      }

      // 3. Next Scheduled Matchup
      const nxtEv =
        (Array.isArray(ovRaw?.nextEvent) && ovRaw.nextEvent[0]) ||
        (Array.isArray(ath?.nextEvent) && ath.nextEvent[0]) ||
        null;
      let nextGame = null;
      if (nxtEv) {
        const nComp = nxtEv?.competitions?.[0] || {};
        const bc =
          nComp?.broadcasts?.[0]?.names?.[0] ||
          nComp?.geoBroadcasts?.[0]?.media?.shortName ||
          '';
        nextGame = {
          eventId: String(nxtEv.id || ''),
          dateIso: String(nxtEv.date || ''),
          shortName: String(nxtEv.shortName || nxtEv.name || ''),
          broadcast: String(bc),
        };
      }

      const payload = {
        ok: true,
        league,
        athleteId: String(ath.id || athleteId),
        name: String(ath.displayName || ath.fullName || searchName || 'Athlete'),
        jersey: ath.jersey != null ? String(ath.jersey) : '',
        position: String(ath?.position?.abbreviation || ath?.position?.displayName || ''),
        teamId: String(tm.id || ''),
        teamName: String(tm.displayName || ''),
        teamAbbrev: String(tm.abbreviation || teamAbbrev || ''),
        teamColorHex: normalizeHex(tm.color, '#1B5E3A'),
        teamLogo: resolveEspnTeamLogo(tm, league),
        headshot: resolveEspnHeadshot(ath, league),
        displayHeight: String(ath.displayHeight || ''),
        displayWeight: String(ath.displayWeight || ''),
        experience: String(ath.displayExperience || ath?.experience?.displayValue || ''),
        college: String(ath?.college?.name || ath?.college?.shortName || ''),
        draft: String(ath.displayDraft || ''),
        injuryStatus: inj0 ? String(inj0.status || '') : '',
        injuryDetail: inj0
          ? String(inj0?.details?.type || inj0.shortComment || inj0.longComment || '').trim()
          : '',
        seasonCategoryTitle: String(ovStats?.displayName || ath?.statsSummary?.displayName || 'Current Season'),
        seasonStats,
        recentGames,
        nextGame,
      };
      hubCache.set(cacheKey, { expiresAt: Date.now() + 3 * 60 * 1000, payload });
      sendJson(res, 200, payload);
    } catch (err) {
      sendJson(res, 502, {
        error: 'Live athlete dossier temporarily unavailable',
        detail: err instanceof Error ? err.message : String(err),
      });
    }
    return;
  }

  // Wave 10: Live Pre-Kickoff Injury Wire & Transactions Feed (My Teams + League Wire)
  if (pathname === '/api/football-hub/team-wire') {
    try {
      const leagueParam = (parsedUrl.searchParams.get('league') || 'all').trim();
      const rawTeams = (parsedUrl.searchParams.get('teams') || '').trim();
      const cacheKey = `team_wire:${leagueParam}:${rawTeams.toUpperCase()}`;
      const hitCache = hubCache.get(cacheKey);
      if (hitCache && Date.now() < hitCache.expiresAt) {
        sendJson(res, 200, hitCache.payload);
        return;
      }

      const [allDirectory, nflTxJson, cfbTxJson] = await Promise.all([
        loadAllProAndCollegeTeams().catch(() => []),
        leagueParam === 'college-football'
          ? Promise.resolve({})
          : fetchJsonWithTimeout(
              'https://site.api.espn.com/apis/site/v2/sports/football/nfl/transactions?limit=45',
              8000
            ).catch(() => ({})),
        leagueParam === 'nfl'
          ? Promise.resolve({})
          : fetchJsonWithTimeout(
              'https://site.api.espn.com/apis/site/v2/sports/football/college-football/transactions?limit=30',
              8000
            ).catch(() => ({})),
      ]);

      // Parse requested favorite team keys (format: "nfl:PHI,college-football:PSU" or "PHI,KC")
      const requestedSpecs = rawTeams
        ? rawTeams
            .split(',')
            .map((s) => s.trim())
            .filter(Boolean)
            .slice(0, 8)
        : [];
      const resolvedTeams = [];
      for (const spec of requestedSpecs) {
        const parts = spec.includes(':') ? spec.split(':') : ['', spec];
        const lgHint = parts[0].toLowerCase();
        const code = (parts[1] || '').toUpperCase();
        if (!code) continue;
        const match = allDirectory.find(
          (t) =>
            (!lgHint || t.league === lgHint) &&
            (String(t.abbreviation || '').toUpperCase() === code || String(t.id) === code)
        );
        if (match && !resolvedTeams.some((x) => x.league === match.league && x.id === match.id)) {
          resolvedTeams.push(match);
        }
      }

      const favAbbrevSet = new Set(resolvedTeams.map((t) => String(t.abbreviation || '').toUpperCase()));

      // 1. Parse live ESPN Transactions feed
      const parseTxList = (txJson, lgTag) => {
        const items = Array.isArray(txJson?.transactions) ? txJson.transactions : [];
        const out = [];
        for (const tx of items) {
          const desc = String(tx?.description || tx?.text || '').trim();
          if (!desc) continue;
          const tm = tx?.team || {};
          const abbr = String(tm.abbreviation || '').toUpperCase();
          out.push({
            league: lgTag,
            dateIso: String(tx?.date || ''),
            teamAbbrev: abbr,
            teamName: String(tm.displayName || tm.shortDisplayName || abbr || lgTag.toUpperCase()),
            teamLogo: resolveEspnTeamLogo(tm, lgTag === 'NCAA' ? 'college-football' : 'nfl'),
            description: desc,
            isFavorite: favAbbrevSet.has(abbr),
          });
        }
        return out;
      };

      const transactions = [
        ...parseTxList(nflTxJson, 'NFL'),
        ...parseTxList(cfbTxJson, 'NCAA'),
      ].sort((a, b) => {
        if (a.isFavorite !== b.isFavorite) return a.isFavorite ? -1 : 1;
        return String(b.dateIso).localeCompare(String(a.dateIso));
      });

      // 2. Live Pre-Kickoff Team Injury Designations (from live ESPN team roster injuries or active scoreboard games)
      const injuries = [];
      const seenInj = new Set();

      if (resolvedTeams.length > 0) {
        const rosterResults = await Promise.all(
          resolvedTeams.slice(0, 6).map(async (tm) => {
            try {
              const rJson = await fetchJsonWithTimeout(
                `https://site.api.espn.com/apis/site/v2/sports/football/${tm.league}/teams/${tm.id}/roster?limit=250`,
                7500
              );
              return { tm, rJson };
            } catch {
              return { tm, rJson: null };
            }
          })
        );

        for (const { tm, rJson } of rosterResults) {
          if (!rJson) continue;
          const groups = Array.isArray(rJson.athletes) ? rJson.athletes : [];
          for (const grp of groups) {
            const list = Array.isArray(grp?.items) ? grp.items : [grp];
            for (const ath of list) {
              if (!ath || typeof ath !== 'object') continue;
              const inj0 = Array.isArray(ath.injuries) && ath.injuries.length > 0 ? ath.injuries[0] : null;
              const stType = String(ath?.status?.type || 'active').toLowerCase();
              const stName = String(ath?.status?.name || ath?.status?.abbreviation || '').trim();
              if (!inj0 && (stType === 'active' || !stName)) continue;

              const name = String(ath.displayName || ath.fullName || '').trim();
              if (!name) continue;
              const key = `${tm.league}:${ath.id || name}`;
              if (seenInj.has(key)) continue;
              seenInj.add(key);

              const rawStatus = inj0?.status || stName || 'Note';
              const detail = inj0
                ? String(
                    [inj0?.details?.type, inj0?.shortComment || inj0?.longComment]
                      .filter(Boolean)
                      .join(' — ')
                  )
                    .trim()
                    .slice(0, 140)
                : stName;

              injuries.push({
                athleteId: String(ath.id || ''),
                league: tm.league,
                teamAbbrev: String(tm.abbreviation || '').toUpperCase(),
                teamName: String(tm.displayName || tm.shortName || ''),
                teamLogo: tm.logo || '',
                isFavorite: true,
                name,
                jersey: ath.jersey != null ? String(ath.jersey) : '',
                position: String(ath?.position?.abbreviation || ''),
                headshot: resolveEspnHeadshot(ath, tm.league),
                status: normalizeInjuryTag(rawStatus),
                rawStatus: String(rawStatus),
                detail,
              });
            }
          }
        }
      }

      // Fallback / supplement from upcoming live NFL scoreboard game summaries when no starred teams had injuries
      if (injuries.length === 0 && leagueParam !== 'college-football') {
        try {
          const sb = await fetchJsonWithTimeout(
            'https://site.api.espn.com/apis/site/v2/sports/football/nfl/scoreboard?limit=16',
            7000
          );
          const evIds = (Array.isArray(sb?.events) ? sb.events : [])
            .filter((e) => e?.competitions?.[0]?.status?.type?.state !== 'post')
            .slice(0, 3)
            .map((e) => String(e.id));
          const sums = await Promise.all(
            evIds.map((eid) => fetchGameCenterSummary('nfl', eid).catch(() => null))
          );
          for (const s of sums) {
            for (const block of s?.injuries || []) {
              for (const it of (block.items || []).slice(0, 8)) {
                const key = `nfl:${it.athleteId || it.name}`;
                if (seenInj.has(key)) continue;
                seenInj.add(key);
                injuries.push({
                  athleteId: String(it.athleteId || ''),
                  league: 'nfl',
                  teamAbbrev: String(block.teamAbbrev || ''),
                  teamName: String(block.teamAbbrev || ''),
                  teamLogo: String(block.teamLogo || ''),
                  isFavorite: favAbbrevSet.has(String(block.teamAbbrev || '').toUpperCase()),
                  name: it.name,
                  jersey: it.jersey || '',
                  position: it.position || '',
                  headshot: it.headshot || '',
                  status: it.status || 'NOTE',
                  rawStatus: it.rawStatus || it.status || '',
                  detail: it.detail || '',
                });
              }
            }
          }
        } catch {
          // optional supplement
        }
      }

      const rankInj = (tag) => {
        if (tag === 'OUT') return 0;
        if (tag === 'DOUBT') return 1;
        if (tag === 'QUEST') return 2;
        if (tag === 'IR') return 3;
        return 4;
      };
      injuries.sort((a, b) => {
        if (a.isFavorite !== b.isFavorite) return a.isFavorite ? -1 : 1;
        return rankInj(a.status) - rankInj(b.status);
      });

      const payload = {
        ok: true,
        updatedAt: new Date().toISOString(),
        teamCount: resolvedTeams.length,
        injuries: injuries.slice(0, 60),
        transactions: transactions.slice(0, 45),
      };
      hubCache.set(cacheKey, { expiresAt: Date.now() + 2 * 60 * 1000, payload });
      sendJson(res, 200, payload);
    } catch (err) {
      sendJson(res, 502, {
        error: 'Live Injury & Transactions Wire temporarily unavailable',
        detail: err instanceof Error ? err.message : String(err),
      });
    }
    return;
  }

  // Wave 10: Live 2027 NFL Draft Order (1-32) & Playoff Clinching / Bubble Tracker (100% Real Standings)
  if (pathname === '/api/football-hub/draft-order') {
    try {
      const conferences = await fetchNflStandingsHub();
      const allTeams = [];
      for (const c of conferences || []) {
        for (const t of c?.teams || []) {
          allTeams.push(t);
        }
      }

      const classifyBubble = (tm, confTeams) => {
        const cl = String(tm.clincher || '').toLowerCase();
        if (cl === 'z' || cl === '*') return { code: 'CLINCHED_1', label: 'CLINCHED #1 SEED' };
        if (cl === 'y') return { code: 'CLINCHED_DIV', label: 'CLINCHED DIVISION' };
        if (cl === 'x') return { code: 'CLINCHED_WC', label: 'CLINCHED PLAYOFFS' };
        if (cl === 'e') return { code: 'ELIMINATED', label: 'ELIMINATED' };
        if (tm.seed >= 1 && tm.seed <= 4) return { code: 'DIV_LEADER', label: `DIV LEADER (#${tm.seed})` };
        if (tm.seed >= 5 && tm.seed <= 7) return { code: 'WILDCARD', label: `WILD CARD (#${tm.seed})` };
        const seed7 = confTeams.find((x) => x.seed === 7);
        if (seed7) {
          const gamesBack = ((seed7.wins - tm.wins) + (tm.losses - seed7.losses)) / 2;
          if (gamesBack <= 2.5) {
            return {
              code: 'BUBBLE',
              label: gamesBack <= 0 ? 'ON BUBBLE (TIEBREAKER)' : `IN THE HUNT (${gamesBack.toFixed(1)} GB)`,
            };
          }
        }
        return { code: 'OUTSIDE', label: 'OUTSIDE PICTURE' };
      };

      const confMap = new Map();
      for (const c of conferences || []) {
        confMap.set(c.conference, c.teams || []);
      }

      const enriched = allTeams.map((tm) => {
        const bubble = classifyBubble(tm, confMap.get(tm.conference) || []);
        return { ...tm, clinchCode: bubble.code, clinchLabel: bubble.label };
      });

      const nonPlayoff = enriched
        .filter((t) => !(t.seed >= 1 && t.seed <= 7))
        .sort((a, b) => {
          if (a.winPctNum !== b.winPctNum) return a.winPctNum - b.winPctNum;
          if (a.diffNum !== b.diffNum) return a.diffNum - b.diffNum;
          return a.pf - b.pf;
        });

      const playoffBound = enriched
        .filter((t) => t.seed >= 1 && t.seed <= 7)
        .sort((a, b) => {
          if (b.seed !== a.seed) return b.seed - a.seed;
          if (a.winPctNum !== b.winPctNum) return a.winPctNum - b.winPctNum;
          return a.diffNum - b.diffNum;
        });

      const draftOrder = [...nonPlayoff, ...playoffBound].map((tm, idx) => ({
        pick: idx + 1,
        isPlayoffSlot: tm.seed >= 1 && tm.seed <= 7,
        ...tm,
      }));

      sendJson(res, 200, {
        ok: true,
        updatedAt: new Date().toISOString(),
        count: draftOrder.length,
        draftOrder,
      });
    } catch (err) {
      sendJson(res, 502, {
        error: 'Live NFL Draft Order & Bubble feed temporarily unavailable',
        detail: err instanceof Error ? err.message : String(err),
      });
    }
    return;
  }

  // Live ESPN NFL & NCAA Scoreboard Auto-Sync feed (Wave 10: Multi-Week, Date & Postseason/Bowl Picker)
  if (pathname === '/api/live-scoreboard') {
    try {
      const leagueFilter = (parsedUrl.searchParams.get('league') || 'all').trim();
      const rawDates = (parsedUrl.searchParams.get('dates') || '').trim();
      const rawSeasonType = (parsedUrl.searchParams.get('seasontype') || '').trim();
      const rawWeek = (parsedUrl.searchParams.get('week') || '').trim();
      const rawMode = (parsedUrl.searchParams.get('mode') || '').trim();
      const rawGroups = (parsedUrl.searchParams.get('groups') || '').trim();

      const datesParam = /^[0-9]{8}(-[0-9]{8})?$/.test(rawDates) ? rawDates : '';
      const seasonTypeParam = /^[1-4]$/.test(rawSeasonType) ? rawSeasonType : '';
      const weekParam = /^[0-9]{1,2}$/.test(rawWeek) ? rawWeek : '';
      const groupsParam = /^[0-9]{1,3}$/.test(rawGroups) ? rawGroups : '';

      const buildExtraQs = (forLeague) => {
        const parts = [];
        if (rawMode === 'bowls' && forLeague === 'college-football') {
          parts.push('seasontype=3');
          parts.push(`groups=${groupsParam || '80'}`);
        } else {
          if (datesParam) parts.push(`dates=${datesParam}`);
          if (seasonTypeParam) parts.push(`seasontype=${seasonTypeParam}`);
          if (weekParam) parts.push(`week=${weekParam}`);
          if (groupsParam && forLeague === 'college-football') {
            parts.push(`groups=${groupsParam}`);
          }
        }
        return parts.length > 0 ? `&${parts.join('&')}` : '';
      };

      const tasks = [];
      if (leagueFilter !== 'college-football' && rawMode !== 'bowls') {
        tasks.push(
          fetchJsonWithTimeout(
            `https://site.api.espn.com/apis/site/v2/sports/football/nfl/scoreboard?limit=60${buildExtraQs('nfl')}`
          )
            .then((j) => parseEspnScoreboardEvents(j, 'nfl', 'pro_nfl'))
            .catch(() => [])
        );
      }
      if (leagueFilter !== 'nfl') {
        tasks.push(
          fetchJsonWithTimeout(
            `https://site.api.espn.com/apis/site/v2/sports/football/college-football/scoreboard?limit=150${buildExtraQs('college-football')}`
          )
            .then((j) => parseEspnScoreboardEvents(j, 'college-football', 'college'))
            .catch(() => [])
        );
      }
      const nested = await Promise.all(tasks);
      const games = nested.flat().sort((a, b) => {
        const rank = (s) => (s === 'in' ? 0 : s === 'pre' ? 1 : 2);
        const rDiff = rank(a.state) - rank(b.state);
        if (rDiff !== 0) return rDiff;
        if (a.isRedZone !== b.isRedZone) return a.isRedZone ? -1 : 1;
        return String(a.kickoffIso || '').localeCompare(String(b.kickoffIso || ''));
      });
      res.writeHead(200, {
        'Content-Type': 'application/json; charset=utf-8',
        'Cache-Control': 'no-store',
        'X-Content-Type-Options': 'nosniff',
      });
      res.end(
        JSON.stringify({
          count: games.length,
          query: {
            league: leagueFilter,
            dates: datesParam,
            seasontype: seasonTypeParam,
            week: weekParam,
            mode: rawMode,
          },
          games,
        })
      );
    } catch (err) {
      sendJson(res, 502, {
        error: 'Live ESPN scoreboard unavailable',
        detail: err instanceof Error ? err.message : String(err),
      });
    }
    return;
  }

  // Live Pro (NFL) & NCAA College (D1 FBS, D1 FCS, D2, D3) Teams Directory
  if (pathname === '/api/directory/teams') {
    try {
      const allTeams = await loadAllProAndCollegeTeams();
      const divisionFilter = (parsedUrl.searchParams.get('division') || 'all').trim();
      const filtered =
        divisionFilter === 'all'
          ? allTeams
          : allTeams.filter((t) => t.division === divisionFilter);
      sendJson(res, 200, { count: filtered.length, teams: filtered });
    } catch (err) {
      sendJson(res, 502, {
        error: 'Upstream team directory unavailable from server; use browser fallback.',
        detail: err instanceof Error ? err.message : String(err),
      });
    }
    return;
  }

  // Live Team Roster Puller (NFL + NCAA D1 FBS, D1 FCS, D2, D3)
  if (pathname === '/api/directory/roster') {
    const league = (parsedUrl.searchParams.get('league') || '').trim();
    const teamId = (parsedUrl.searchParams.get('teamId') || '').trim();
    if (!['nfl', 'college-football'].includes(league) || !/^[0-9]{1,8}$/.test(teamId)) {
      sendJson(res, 400, { error: 'Valid league (nfl | college-football) and numeric teamId required.' });
      return;
    }
    try {
      const payload = await loadTeamRoster(league, teamId);
      sendJson(res, 200, payload);
    } catch (err) {
      sendJson(res, 502, {
        error: 'Upstream roster unavailable from server; use browser fallback.',
        detail: err instanceof Error ? err.message : String(err),
      });
    }
    return;
  }

  if (pathname === '/firebase-applet-config.js') {
    res.writeHead(200, {
      'Content-Type': 'application/javascript; charset=utf-8',
      'Cache-Control': 'no-cache',
      'X-Content-Type-Options': 'nosniff',
    });
    res.end(firebaseConfigModuleJs);
    return;
  }

  if (pathname.startsWith('/src/')) {
    const srcFile = safeResolve(srcDir, pathname.slice('/src'.length));
    if (srcFile && fs.existsSync(srcFile) && fs.statSync(srcFile).isFile()) {
      sendFile(res, srcFile);
      return;
    }
    res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Not Found');
    return;
  }

  const candidate = safeResolve(publicDir, pathname === '/' ? '/index.html' : pathname);
  if (candidate && fs.existsSync(candidate) && fs.statSync(candidate).isFile()) {
    sendFile(res, candidate);
    return;
  }

  sendFile(res, path.join(publicDir, 'index.html'));
});

const port = Number(process.env.PORT) || 8080;
const host = process.env.K_SERVICE ? '0.0.0.0' : '127.0.0.1';

server.listen(port, host, () => {
  console.log(`Sideline Family Football server listening at http://localhost:${port}`);
});
