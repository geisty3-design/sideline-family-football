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

function parseAthletesFromRosterJson(data) {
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

function extractPlayersFromGameSummary(summaryJson, targetTeamId) {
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

  let players = rosterJson ? parseAthletesFromRosterJson(rosterJson) : [];
  let sourceNote = 'Official Active Roster';
  let teamMeta = rosterJson?.team || null;

  // Stage 2: Fallback to ?enable=roster if Stage 1 was empty
  if (players.length === 0) {
    try {
      const teamWithRoster = await fetchJsonWithTimeout(
        `https://site.api.espn.com/apis/site/v2/sports/football/${league}/teams/${teamId}?enable=roster`
      );
      teamMeta = teamMeta || teamWithRoster?.team || null;
      players = parseAthletesFromRosterJson(teamWithRoster);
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
          for (const pl of extractPlayersFromGameSummary(sumJson, teamId)) {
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

    const sit = comp.situation || null;
    let possessionSide = 'away';
    let down = 1;
    let yardsToGo = 10;
    let ballOn100 = 25;
    let awayTimeouts = 3;
    let homeTimeouts = 3;
    let lastPlayId = '';
    let lastPlayText = '';

    if (sit) {
      if (String(sit.possession || '') === homeId) possessionSide = 'home';
      else if (String(sit.possession || '') === awayId) possessionSide = 'away';
      down = sit.down >= 1 && sit.down <= 4 ? sit.down : 1;
      yardsToGo = sit.distance >= 1 && sit.distance <= 99 ? sit.distance : 10;
      awayTimeouts = Math.max(0, Math.min(3, Number(sit.awayTimeouts ?? 3)));
      homeTimeouts = Math.max(0, Math.min(3, Number(sit.homeTimeouts ?? 3)));
      ballOn100 = resolveBallOn100FromPossText(
        sit.possessionText,
        awayAbbr,
        homeAbbr,
        Number(sit.yardLine || 25),
        possessionSide
      );
      lastPlayId = String(sit.lastPlay?.id || '');
      lastPlayText = String(sit.lastPlay?.text || '').trim();
    }

    out.push({
      eventId: String(ev.id),
      league,
      ruleLevelId,
      shortTitle: ev.shortName || `${awayAbbr} @ ${homeAbbr}`,
      state,
      statusDetail,
      isHalftime,
      awayTeamId: awayId,
      awayName: awayTeam.shortDisplayName || awayTeam.name || awayTeam.displayName || 'Away',
      awayAbbrev: awayAbbr,
      awayColorHex: normalizeHex(awayTeam.color, '#C44D21'),
      awayScore: parseInt(awayObj.score || '0', 10) || 0,
      awayLinescores: Array.isArray(awayObj.linescores)
        ? awayObj.linescores.map((ls) => Math.round(Number(ls?.value || 0)))
        : [],
      homeTeamId: homeId,
      homeName: homeTeam.shortDisplayName || homeTeam.name || homeTeam.displayName || 'Home',
      homeAbbrev: homeAbbr,
      homeColorHex: normalizeHex(homeTeam.color, '#1B5E3A'),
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
    });
  }
  return out;
}

const bleacherCastRooms = new Map(); // roomCode -> { writeToken, updatedAt, gameState, reactions }
const weatherCache = new Map(); // key -> { expiresAt, payload }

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

const server = http.createServer(async (req, res) => {
  const method = req.method || 'GET';
  const parsedUrl = new URL(req.url || '/', 'http://localhost');
  const pathname = decodeURIComponent(parsedUrl.pathname);

  if (
    pathname.startsWith('/api/bleacher-cast') ||
    pathname.startsWith('/api/watch-sync') ||
    pathname.startsWith('/api/crew-sync') ||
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
    sendJson(res, 200, { status: 'ok', version: '4.1.0', timestamp: new Date().toISOString() });
    return;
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
      const emojiMap = { clap: '👏', fire: '🔥', football: '🏈', cheer: '📣' };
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

  // Live Sideline Weather, Wind Vector & PIAA / NFHS Heat-Index Advisory
  if (pathname === '/api/sideline-weather' && method === 'GET') {
    try {
      const q = String(parsedUrl.searchParams.get('q') || '').trim();
      let lat = parseFloat(parsedUrl.searchParams.get('lat') || '');
      let lon = parseFloat(parsedUrl.searchParams.get('lon') || '');
      let locationLabel = 'Reading / Berks County, PA';

      if (q) {
        const geoUrl = `https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(q)}&count=1&language=en&format=json`;
        const geoJson = await fetchJsonWithTimeout(geoUrl, 6000);
        const hit = geoJson?.results?.[0];
        if (hit && typeof hit.latitude === 'number' && typeof hit.longitude === 'number') {
          lat = hit.latitude;
          lon = hit.longitude;
          locationLabel = [hit.name, hit.admin1 || hit.country_code].filter(Boolean).join(', ');
        } else {
          locationLabel = q;
        }
      }

      if (!Number.isFinite(lat) || !Number.isFinite(lon)) {
        lat = 40.3356;
        lon = -75.9269;
      } else if (!q) {
        locationLabel = `${lat.toFixed(2)}°, ${lon.toFixed(2)}°`;
      }

      const cacheKey = `${lat.toFixed(2)},${lon.toFixed(2)}:${locationLabel}`;
      const cached = weatherCache.get(cacheKey);
      if (cached && Date.now() < cached.expiresAt) {
        sendJson(res, 200, cached.payload);
        return;
      }

      const wxUrl =
        `https://api.open-meteo.com/v1/forecast?latitude=${lat.toFixed(4)}&longitude=${lon.toFixed(4)}` +
        `&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,wind_direction_10m,wind_gusts_10m` +
        `&temperature_unit=fahrenheit&wind_speed_unit=mph`;
      const wxJson = await fetchJsonWithTimeout(wxUrl, 7000);
      const cur = wxJson?.current || {};
      const tempF = Math.round(Number(cur.temperature_2m ?? 68));
      const feelsLikeF = Math.round(Number(cur.apparent_temperature ?? tempF));
      const humidity = Math.round(Number(cur.relative_humidity_2m ?? 50));
      const windMph = Math.round(Number(cur.wind_speed_10m ?? 0));
      const windGustMph = Math.round(Number(cur.wind_gusts_10m ?? windMph));
      const windDeg = Math.round(Number(cur.wind_direction_10m ?? 0));
      const weatherCode = Number(cur.weather_code ?? 0);
      const heat = classifyPiaaHeatAlert(feelsLikeF, weatherCode);

      const payload = {
        locationLabel,
        latitude: lat,
        longitude: lon,
        tempF,
        feelsLikeF,
        humidity,
        windMph,
        windGustMph,
        windDeg,
        windCardinal: degToCardinal(windDeg),
        weatherCode,
        weatherText: describeWmoWeather(weatherCode),
        heatTier: heat.tier,
        heatBadge: heat.badge,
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

  // Live ESPN NFL & NCAA Scoreboard Auto-Sync feed
  if (pathname === '/api/live-scoreboard') {
    try {
      const leagueFilter = (parsedUrl.searchParams.get('league') || 'all').trim();
      const tasks = [];
      if (leagueFilter !== 'college-football') {
        tasks.push(
          fetchJsonWithTimeout(
            'https://site.api.espn.com/apis/site/v2/sports/football/nfl/scoreboard?limit=50'
          )
            .then((j) => parseEspnScoreboardEvents(j, 'nfl', 'pro_nfl'))
            .catch(() => [])
        );
      }
      if (leagueFilter !== 'nfl') {
        tasks.push(
          fetchJsonWithTimeout(
            'https://site.api.espn.com/apis/site/v2/sports/football/college-football/scoreboard?limit=120'
          )
            .then((j) => parseEspnScoreboardEvents(j, 'college-football', 'college'))
            .catch(() => [])
        );
      }
      const nested = await Promise.all(tasks);
      const games = nested.flat().sort((a, b) => {
        const rank = (s) => (s === 'in' ? 0 : s === 'pre' ? 1 : 2);
        return rank(a.state) - rank(b.state);
      });
      res.writeHead(200, {
        'Content-Type': 'application/json; charset=utf-8',
        'Cache-Control': 'no-store',
        'X-Content-Type-Options': 'nosniff',
      });
      res.end(JSON.stringify({ count: games.length, games }));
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
