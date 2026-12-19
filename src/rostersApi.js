import { isDivision2Team } from './d2Schools.js';

let clientDirectoryCache = null;
const clientRosterCache = new Map();

function normalizeHex(raw, fallback = '#1B5E3A') {
  const cleaned = String(raw || '').replace(/^#/, '').trim();
  return /^[0-9a-fA-F]{6}$/.test(cleaned) ? `#${cleaned.toUpperCase()}` : fallback;
}

function extractTeamsArray(espnJson) {
  const rawList = espnJson?.sports?.[0]?.leagues?.[0]?.teams;
  if (!Array.isArray(rawList)) return [];
  return rawList.map((entry) => entry?.team || entry).filter((t) => t && t.id);
}

function inferUnitFromPosition(pos) {
  const p = String(pos || '').toUpperCase();
  if (['QB', 'RB', 'FB', 'WR', 'TE', 'OL', 'OT', 'OG', 'C', 'G', 'T'].includes(p)) return 'Offense';
  if (['DL', 'DE', 'DT', 'NT', 'EDGE', 'LB', 'ILB', 'OLB', 'MLB', 'DB', 'CB', 'S', 'FS', 'SS', 'SAF'].includes(p))
    return 'Defense';
  if (['K', 'PK', 'P', 'LS', 'KR', 'PR'].includes(p)) return 'Special Teams';
  return 'Roster';
}

function resolveHeadshotUrl(item, league = 'nfl', id = '') {
  const direct =
    typeof item?.headshot === 'string'
      ? item.headshot
      : item?.headshot?.href || '';
  if (direct) return String(direct);
  if (/^[0-9]+$/.test(String(id || ''))) {
    const sportPath = league === 'college-football' ? 'college-football' : 'nfl';
    return `https://a.espncdn.com/i/headshots/${sportPath}/players/full/${id}.png`;
  }
  return '';
}

function parseBrowserRosterJson(data, league = 'nfl') {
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
    const g = String(unitHint || '').toLowerCase();
    const unit = g.includes('off')
      ? 'Offense'
      : g.includes('def')
        ? 'Defense'
        : g.includes('spec')
          ? 'Special Teams'
          : inferUnitFromPosition(pos);
    const year = item.experience?.abbreviation || item.experience?.displayValue || '';

    players.push({
      id,
      name,
      jersey,
      position: String(pos).toUpperCase().slice(0, 10),
      unit,
      year: String(year),
      headshot: resolveHeadshotUrl(item, league, id),
    });
  };

  for (const entry of rawAthletes) {
    if (Array.isArray(entry?.items)) {
      for (const item of entry.items) pushPlayer(item, entry.position || entry.displayName || '');
    } else {
      pushPlayer(entry);
    }
  }
  return players;
}

export async function fetchTeamsDirectory() {
  if (clientDirectoryCache) return clientDirectoryCache;

  // Primary path: cached Cloud Run backend endpoint
  try {
    const resp = await fetch('/api/directory/teams');
    if (resp.ok) {
      const data = await resp.json();
      if (Array.isArray(data.teams) && data.teams.length > 0) {
        clientDirectoryCache = data.teams;
        return clientDirectoryCache;
      }
    }
  } catch {
    // Fall back to direct browser fetch
  }

  // Fallback path: direct browser CORS fetch from ESPN public endpoints
  const [nflRes, fbsRes, fcsRes, allCfbRes] = await Promise.all([
    fetch('https://site.api.espn.com/apis/site/v2/sports/football/nfl/teams?limit=100').then((r) => r.json()),
    fetch('https://site.api.espn.com/apis/site/v2/sports/football/college-football/teams?groups=80&limit=300').then((r) =>
      r.json()
    ),
    fetch('https://site.api.espn.com/apis/site/v2/sports/football/college-football/teams?groups=81&limit=300').then((r) =>
      r.json()
    ),
    fetch('https://site.api.espn.com/apis/site/v2/sports/football/college-football/teams?limit=1000').then((r) =>
      r.json()
    ),
  ]);

  const fbsIds = new Set(extractTeamsArray(fbsRes).map((t) => String(t.id)));
  const fcsIds = new Set(extractTeamsArray(fcsRes).map((t) => String(t.id)));
  const directory = [];

  for (const t of extractTeamsArray(nflRes)) {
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

  for (const t of extractTeamsArray(allCfbRes)) {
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
  clientDirectoryCache = directory;
  return directory;
}

export async function fetchTeamRoster(team) {
  const key = `${team.league}:${team.id}`;
  if (clientRosterCache.has(key)) {
    return clientRosterCache.get(key);
  }

  // Primary path: Cloud Run backend multi-stage roster resolver (includes D2/D3 boxscore fallback)
  try {
    const resp = await fetch(
      `/api/directory/roster?league=${encodeURIComponent(team.league)}&teamId=${encodeURIComponent(team.id)}`
    );
    if (resp.ok) {
      const payload = await resp.json();
      if (Array.isArray(payload.players)) {
        clientRosterCache.set(key, payload);
        return payload;
      }
    }
  } catch {
    // Fall back to direct browser fetch
  }

  const resp = await fetch(
    `https://site.api.espn.com/apis/site/v2/sports/football/${team.league}/teams/${team.id}/roster?limit=500`
  );
  if (!resp.ok) {
    throw new Error(`Unable to fetch roster (${resp.status})`);
  }
  const data = await resp.json();
  const payload = {
    league: team.league,
    teamId: team.id,
    teamName: team.displayName,
    players: parseBrowserRosterJson(data, team.league),
    sourceNote: 'Official Active Roster',
  };
  clientRosterCache.set(key, payload);
  return payload;
}

// Parse pasted school website roster lines (e.g. SIDEARM Sports / NCAA D2 & D3 athletics tables)
export function parsePastedCollegeRoster(rawText) {
  const lines = String(rawText || '')
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter(Boolean);

  const POS_TOKENS = new Set([
    'QB', 'RB', 'FB', 'WR', 'TE', 'OL', 'OT', 'OG', 'C', 'LS',
    'DL', 'DE', 'DT', 'NT', 'EDGE', 'LB', 'ILB', 'OLB', 'MLB',
    'DB', 'CB', 'S', 'FS', 'SS', 'SAF', 'K', 'PK', 'P', 'ATH',
  ]);

  const parsed = [];
  const seen = new Set();

  for (const line of lines) {
    // Match optional leading "#12" or "12", name tokens, and optional position
    const cleaned = line.replace(/\t+/g, '  ');
    const numMatch = cleaned.match(/^#?(\d{1,2})\b\s*(.+)$/);
    let jersey = '';
    let rest = cleaned;
    if (numMatch) {
      jersey = numMatch[1];
      rest = numMatch[2].trim();
    }

    const parts = rest
      .split(/\s{2,}|\s+[-|•/]\s+|\s+/)
      .map((p) => p.trim())
      .filter(Boolean);

    if (parts.length === 0) continue;

    let pos = 'ATH';
    const nameTokens = [];
    for (const token of parts) {
      const upper = token.replace(/[^A-Za-z]/g, '').toUpperCase();
      if (POS_TOKENS.has(upper) && nameTokens.length >= 1) {
        pos = upper;
        break;
      }
      // Stop before height/class tokens like 6-2, 6'2", Fr., So., Jr., Sr., Gr.
      if (/^\d[-']\d{1,2}"?$/.test(token) || /^(FR|SO|JR|SR|GR|RS)[.]?$/i.test(token)) {
        if (nameTokens.length >= 2) break;
      }
      if (!/^\d{2,3}$/.test(token)) {
        nameTokens.push(token);
      }
      if (nameTokens.length >= 3) break;
    }

    const name = nameTokens.join(' ').replace(/[,;]+$/, '').trim();
    if (name.length < 2 || /^(no|number|name|pos|position|ht|wt|yr|class|hometown)$/i.test(name)) {
      continue;
    }

    const key = `${jersey}_${name.toLowerCase()}`;
    if (seen.has(key)) continue;
    seen.add(key);

    parsed.push({
      id: `pasted_${parsed.length}_${jersey}`,
      name: name.slice(0, 50),
      jersey: jersey.slice(0, 6),
      position: pos,
      unit: inferUnitFromPosition(pos),
      year: '',
    });
  }

  return parsed;
}
