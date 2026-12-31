// Wave 7 (v4.3.0): Flagship "Go-To Football Hub" (Apple Sports + ESPN + Sleeper Suite)
// - Live NFL & NCAA Top-25 Scoreboard Hub + RedZone Multi-Game Feed + Favorite Teams Bar
// - Full Game Center Matchup Sheet (Team Stat Comparison Bars, Headshot Leaders, Scoring Timeline)
// - NFL AFC/NFC Playoff Standings & NCAA CFP / AP Top 25 Rankings
// - Ad-Free Photographic NFL & College Breaking News Wire
// - Official Athlete Headshot Portraits + Youth Varsity Camera Portrait Avatars
// - Sleeper-Style Live Top Performers & Fantasy-Point (FPTS) Stat Cards
// - Interactive Family "Bleacher Pick'em" Leaderboard on Live QR Cast (?cast=XXXXXX)

import {
  evaluateMyTeamsLiveAlerts,
  exportPlayoffBracketPosterPng,
  isMyTeamAlertsEnabled,
  isPinnedToQuadBox,
  randomizeUpsetSimulation,
  refreshFantasySlatePlayers,
  renderGameCenterFantasyBoxHtml,
  renderGameCenterInjuriesAndDepthHtml,
  renderMyFantasyTrackerHtml,
  renderPlayoffBracketSimulatorHtml,
  renderQuadBoxCommandWallHtml,
  resetBracketSimulation,
  setActivePlayoffLeague,
  setBracketSlotWinner,
  setFantasyScoringMode,
  toggleFantasyStarter,
  toggleMyTeamAlertsEnabled,
  togglePinQuadBox,
} from './wave8ProEcosystem.js';
import {
  openKickoffWeatherForecastModal,
  openLiveAthleteDossierModal,
  openTeamSeasonScheduleModal,
} from './wave9UtilitySuite.js';
import {
  openLiveInjuryAndTransactionsModal,
  renderDraftOrderAndClinchingHtml,
} from './wave10Season2027Suite.js';
import { renderGameMomentumSparklineSvg } from './wave13V5MajorSuite.js';
import {
  isDvrSpoilerShieldEnabled,
  isGameScoreRevealed,
  openLiveBoxScoreDrawerModal,
  openNcaaConferenceScoreboardModal,
  openNflClinchingTrackerModal,
  renderInlineRedZoneAndThrillerBannerHtml,
  toggleDvrSpoilerShield,
  toggleGameScoreRevealed,
} from './wave23LiveGamedayProSuite.js';

const FAV_TEAMS_KEY = 'sideline_fav_teams_v43';
const YOUTH_PORTRAITS_KEY = 'sideline_youth_portraits_v43';
const PICKEM_FAN_KEY = 'sideline_pickem_fan_v43';

let liveHubGames = [];
let nflStandingsData = [];
let cfbRankingsData = { pollName: 'College Football Top 25', ranks: [] };
let footballNewsData = [];

let activeHubSection = 'scores'; // 'scores' | 'quadbox' | 'fantasy' | 'playoffs' | 'standings' | 'news'
let activeScoreFilter = 'all'; // 'all' | 'favs' | 'redzone' | 'nfl' | 'top25' | 'ncaa'
let activeStandingsFilter = 'AFC'; // 'AFC' | 'NFC' | 'DRAFT' | 'TOP25'
let scoreSearchQuery = '';
let fantasySearchQuery = '';
let scoreboardSlateState = {
  preset: 'live', // 'live' | 'date' | 'bowls' | 'nfl_reg' | 'nfl_post'
  dateOffsetDays: 0,
  nflWeek: 17,
  nflPostWeek: 1,
};
let scoreboardLoading = false;
let hubRefreshTimer = null;
let lastHubFetchAt = 0;

function esc(str) {
  return String(str ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

export function loadFavoriteTeamKeys() {
  try {
    const raw = localStorage.getItem(FAV_TEAMS_KEY);
    const arr = raw ? JSON.parse(raw) : [];
    return Array.isArray(arr) ? arr.map(String) : [];
  } catch {
    return [];
  }
}

export function isFavoriteTeam(league, abbrevOrId) {
  if (!abbrevOrId) return false;
  const favs = loadFavoriteTeamKeys();
  const key = `${league}:${String(abbrevOrId).toUpperCase()}`;
  return favs.includes(key);
}

export function toggleFavoriteTeam(league, abbrevOrId) {
  if (!abbrevOrId) return false;
  const key = `${league}:${String(abbrevOrId).toUpperCase()}`;
  const favs = loadFavoriteTeamKeys();
  const idx = favs.indexOf(key);
  let added = false;
  if (idx >= 0) {
    favs.splice(idx, 1);
  } else {
    favs.unshift(key);
    added = true;
  }
  try {
    localStorage.setItem(FAV_TEAMS_KEY, JSON.stringify(favs.slice(0, 24)));
  } catch {
    // ignore quota
  }
  return added;
}

// --- Youth / Family Athlete Portrait Storage + Lookup ---
export function getYouthPortraitDataUrl(playerTagOrName) {
  if (!playerTagOrName) return '';
  try {
    const map = JSON.parse(localStorage.getItem(YOUTH_PORTRAITS_KEY) || '{}');
    const clean = String(playerTagOrName).trim().toLowerCase();
    if (map[clean]) return map[clean];
    const baseName = clean.replace(/\s*#\d+.*$/, '').trim();
    return map[baseName] || '';
  } catch {
    return '';
  }
}

export function saveYouthPortraitDataUrl(playerTag, dataUrl) {
  if (!playerTag || !dataUrl) return;
  try {
    const map = JSON.parse(localStorage.getItem(YOUTH_PORTRAITS_KEY) || '{}');
    const clean = String(playerTag).trim().toLowerCase();
    const baseName = clean.replace(/\s*#\d+.*$/, '').trim();
    map[clean] = dataUrl;
    if (baseName) map[baseName] = dataUrl;
    localStorage.setItem(YOUTH_PORTRAITS_KEY, JSON.stringify(map));
  } catch {
    // ignore storage quota
  }
}

export function promptYouthPortraitPicker(playerTag, onSaved) {
  const inp = document.createElement('input');
  inp.type = 'file';
  inp.accept = 'image/*';
  inp.addEventListener('change', () => {
    const file = inp.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      const img = new Image();
      img.onload = () => {
        const canvas = document.createElement('canvas');
        const size = 168;
        canvas.width = size;
        canvas.height = size;
        const ctx = canvas.getContext('2d');
        const minSide = Math.min(img.width, img.height);
        const sx = (img.width - minSide) / 2;
        const sy = (img.height - minSide) * 0.25;
        ctx.drawImage(img, sx, Math.max(0, sy), minSide, minSide, 0, 0, size, size);
        const compressed = canvas.toDataURL('image/jpeg', 0.82);
        saveYouthPortraitDataUrl(playerTag, compressed);
        if (typeof onSaved === 'function') onSaved(compressed);
      };
      img.src = String(reader.result || '');
    };
    reader.readAsDataURL(file);
  });
  inp.click();
}

export function resolvePlayerHeadshot(playerTag, activeRosters = {}) {
  if (!playerTag) return '';
  const localYouth = getYouthPortraitDataUrl(playerTag);
  if (localYouth) return localYouth;

  const targetLower = String(playerTag).trim().toLowerCase();
  for (const side of ['away', 'home']) {
    const players = activeRosters?.[side]?.players || [];
    for (const p of players) {
      if (!p?.headshot) continue;
      const tagA = p.jersey ? `${p.name} #${p.jersey}`.toLowerCase() : p.name.toLowerCase();
      const tagB = p.jersey ? `#${p.jersey} ${p.name}`.toLowerCase() : '';
      if (
        targetLower === tagA ||
        (tagB && targetLower === tagB) ||
        targetLower === p.name.toLowerCase() ||
        targetLower.includes(p.name.toLowerCase())
      ) {
        return p.headshot;
      }
    }
  }
  return '';
}

export function buildHeadshotAvatarHtml(name, headshotUrl, accentHex = '#FCC934', sizePx = 34, fallbackBadge = '') {
  const initials =
    fallbackBadge ||
    String(name || 'ATH')
      .replace(/#\d+/g, '')
      .trim()
      .split(/\s+/)
      .map((w) => w[0] || '')
      .join('')
      .slice(0, 2)
      .toUpperCase() ||
    'AT';
  const safeAccent = /^#[0-9A-Fa-f]{6}$/.test(accentHex) ? accentHex : '#FCC934';
  if (headshotUrl) {
    return `<span class="pro-headshot-ring" style="width:${sizePx}px;height:${sizePx}px;--hs-accent:${esc(safeAccent)};">
      <img src="${esc(headshotUrl)}" alt="${esc(name)}" class="pro-headshot-img" loading="lazy" onerror="this.style.display='none';this.nextElementSibling.style.display='flex';" />
      <span class="pro-headshot-fallback" style="display:none;">${esc(initials)}</span>
    </span>`;
  }
  return `<span class="pro-headshot-ring" style="width:${sizePx}px;height:${sizePx}px;--hs-accent:${esc(safeAccent)};">
    <span class="pro-headshot-fallback">${esc(initials)}</span>
  </span>`;
}

// --- Sleeper-Style Live Top Performers & Fantasy-Point (FPTS) Calculator ---
export function computeLiveTopPerformers(game, activeRosters = {}) {
  const map = new Map();
  const plays = Array.isArray(game?.plays) ? game.plays : [];

  for (const pl of plays) {
    const tag = String(pl?.player || '').trim();
    if (!tag) continue;
    if (!map.has(tag)) {
      map.set(tag, {
        tag,
        side: pl.side === 'home' ? 'home' : 'away',
        teamName: pl.teamName || (pl.side === 'home' ? game.homeName : game.awayName),
        tds: 0,
        fgs: 0,
        conversions: 0,
        bigPlays: 0,
        yards: 0,
        pointsScored: 0,
        fpts: 0,
      });
    }
    const rec = map.get(tag);
    const pts = Number(pl.points || 0);
    const lbl = String(pl.label || '').toLowerCase();
    rec.pointsScored += pts;

    if (pts >= 6 || lbl.includes('touchdown')) {
      rec.tds += 1;
      rec.fpts += 6;
    } else if (pts === 3 || pts === 4 || lbl.includes('field goal')) {
      rec.fgs += 1;
      rec.fpts += pts;
    } else if (pts === 1 || pts === 2) {
      rec.conversions += 1;
      rec.fpts += pts;
    } else {
      rec.bigPlays += 1;
      if (lbl.includes('interception') || lbl.includes('fumble') || lbl.includes('sack')) {
        rec.fpts += 2.0;
      } else if (lbl.includes('1st down') || lbl.includes('flag pull') || lbl.includes('tackle')) {
        rec.fpts += 1.2;
      } else {
        rec.fpts += 0.8;
      }
    }

    const ydMatch = String(pl.label || '').match(/([+-]?\d+)\s*yd/i);
    if (ydMatch) {
      const yds = parseInt(ydMatch[1], 10) || 0;
      rec.yards += yds;
      if (yds > 0) rec.fpts += yds * 0.1;
    }
  }

  const snapsObj = game?.playerSnaps && typeof game.playerSnaps === 'object' ? game.playerSnaps : {};
  for (const [tag, count] of Object.entries(snapsObj)) {
    const snaps = Number(count || 0);
    if (snaps <= 0) continue;
    if (!map.has(tag)) {
      map.set(tag, {
        tag,
        side: 'home',
        teamName: game?.homeName || 'Team',
        tds: 0,
        fgs: 0,
        conversions: 0,
        bigPlays: 0,
        yards: 0,
        pointsScored: 0,
        fpts: 0,
      });
    }
    const rec = map.get(tag);
    rec.snaps = snaps;
    rec.fpts += snaps * 0.25;
  }

  const out = [...map.values()].map((r) => {
    const snaps = Number(r.snaps || snapsObj[r.tag] || 0);
    const accent = r.side === 'home' ? game.homeColor : game.awayColor;
    const headshot = resolvePlayerHeadshot(r.tag, activeRosters);
    const jerseyMatch = r.tag.match(/#(\d+)/);
    const parts = [];
    if (r.tds > 0) parts.push(`${r.tds} TD`);
    if (r.yards > 0) parts.push(`${r.yards} YDS`);
    if (r.fgs > 0) parts.push(`${r.fgs} FG`);
    if (r.bigPlays > 0) parts.push(`${r.bigPlays} HL`);
    if (snaps > 0) parts.push(`${snaps} SNAPS`);
    if (parts.length === 0) parts.push(`${r.pointsScored} PTS`);
    return {
      ...r,
      snaps,
      accent,
      headshot,
      jerseyBadge: jerseyMatch ? `#${jerseyMatch[1]}` : '',
      statLine: parts.slice(0, 3).join(' • '),
      fptsRounded: Math.round(r.fpts * 10) / 10,
    };
  });

  out.sort((a, b) => b.fptsRounded - a.fptsRounded || b.pointsScored - a.pointsScored);
  return out.slice(0, 6);
}

export function renderTopPerformersStripHtml(game, activeRosters = {}) {
  const stars = computeLiveTopPerformers(game, activeRosters);
  if (stars.length === 0) return '';
  return `
    <div class="performers-strip-wrap">
      <div class="performers-strip-hdr">
        <span class="pro-command-kicker" style="margin:0;">TOP PERFORMERS • LIVE IMPACT</span>
      </div>
      <div class="performers-cards-scroll">
        ${stars
          .map(
            (s, idx) => `
          <div class="performer-mini-card ${idx === 0 ? 'is-mvp' : ''}">
            ${buildHeadshotAvatarHtml(s.tag, s.headshot, s.accent, 38, s.jerseyBadge)}
            <div class="performer-mini-copy">
              <div class="performer-mini-top">
                ${idx === 0 ? '<span class="performer-mvp-pill">MVP</span>' : ''}
                <span class="performer-mini-name">${esc(s.tag)}</span>
              </div>
              <span class="performer-mini-stats">${esc(s.statLine)}</span>
            </div>
            <div class="performer-fpts-box">
              <span class="performer-fpts-num">${s.fptsRounded.toFixed(1)}</span>
              <span class="performer-fpts-lbl">FPTS</span>
            </div>
          </div>`
          )
          .join('')}
      </div>
    </div>
  `;
}

function formatYyyyMmDdOffset(offsetDays = 0) {
  const d = new Date();
  d.setDate(d.getDate() + Number(offsetDays || 0));
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}${m}${day}`;
}

function formatReadableDateOffset(offsetDays = 0) {
  const d = new Date();
  d.setDate(d.getDate() + Number(offsetDays || 0));
  return d.toLocaleDateString([], { weekday: 'short', month: 'short', day: 'numeric' });
}

function buildScoreboardQuerySpec() {
  const st = scoreboardSlateState;
  if (st.preset === 'date') {
    const dt = formatYyyyMmDdOffset(st.dateOffsetDays);
    return {
      serverQs: `league=all&dates=${dt}`,
      nflExtra: `&dates=${dt}`,
      cfbExtra: `&dates=${dt}`,
      includeNfl: true,
      includeCfb: true,
    };
  }
  if (st.preset === 'bowls') {
    return {
      serverQs: 'league=college-football&mode=bowls',
      nflExtra: '',
      cfbExtra: '&seasontype=3&groups=80',
      includeNfl: false,
      includeCfb: true,
    };
  }
  if (st.preset === 'nfl_reg') {
    const wk = Math.max(1, Math.min(18, Number(st.nflWeek || 17)));
    return {
      serverQs: `league=nfl&seasontype=2&week=${wk}`,
      nflExtra: `&seasontype=2&week=${wk}`,
      cfbExtra: '',
      includeNfl: true,
      includeCfb: false,
    };
  }
  if (st.preset === 'nfl_post') {
    const wk = Math.max(1, Math.min(5, Number(st.nflPostWeek || 1)));
    return {
      serverQs: `league=nfl&seasontype=3&week=${wk}`,
      nflExtra: `&seasontype=3&week=${wk}`,
      cfbExtra: '',
      includeNfl: true,
      includeCfb: false,
    };
  }
  return {
    serverQs: 'league=all',
    nflExtra: '',
    cfbExtra: '',
    includeNfl: true,
    includeCfb: true,
  };
}

// --- Live Data Fetchers (Cloud Run Primary + Direct Browser ESPN Fallback) ---
async function fetchLiveGamesDual() {
  const spec = buildScoreboardQuerySpec();
  try {
    const r = await fetch(`/api/live-scoreboard?${spec.serverQs}`);
    if (r.ok) {
      const j = await r.json();
      if (Array.isArray(j.games)) return j.games;
    }
  } catch {
    // fallback below
  }

  const [nfl, cfb] = await Promise.all([
    spec.includeNfl
      ? fetch(`https://site.api.espn.com/apis/site/v2/sports/football/nfl/scoreboard?limit=60${spec.nflExtra}`)
          .then((r) => r.json())
          .catch(() => ({ events: [] }))
      : Promise.resolve({ events: [] }),
    spec.includeCfb
      ? fetch(`https://site.api.espn.com/apis/site/v2/sports/football/college-football/scoreboard?limit=150${spec.cfbExtra}`)
          .then((r) => r.json())
          .catch(() => ({ events: [] }))
      : Promise.resolve({ events: [] }),
  ]);

  const mapEv = (ev, league, ruleLevelId) => {
    const comp = ev?.competitions?.[0];
    const cs = comp?.competitors || [];
    if (!ev?.id || cs.length < 2) return null;
    const away = cs.find((c) => c.homeAway === 'away') || cs[0];
    const home = cs.find((c) => c.homeAway === 'home') || cs[1];
    const at = away?.team || {};
    const ht = home?.team || {};
    const st = ev.status || comp.status || {};
    const state = st?.type?.state || 'pre';
    const sit = comp?.situation || null;
    const awayRankRaw = Number(away?.curatedRank?.current || 99);
    const homeRankRaw = Number(home?.curatedRank?.current || 99);
    return {
      eventId: String(ev.id),
      league,
      ruleLevelId,
      shortTitle: ev.shortName || `${at.abbreviation} @ ${ht.abbreviation}`,
      eventHeadline: String(comp?.notes?.[0]?.headline || ev?.notes?.[0]?.headline || '').trim(),
      state,
      statusDetail: st?.type?.shortDetail || st?.type?.detail || '',
      isRedZone: Boolean(sit?.isRedZone),
      broadcast: comp?.broadcasts?.[0]?.names?.[0] || '',
      oddsDetails: comp?.odds?.[0]?.details || '',
      possessionText: sit?.possessionText || '',
      awayTeamId: String(at.id || ''),
      awayName: at.shortDisplayName || at.name || 'Away',
      awayAbbrev: at.abbreviation || 'AWY',
      awayColorHex: at.color ? `#${at.color}` : '#C44D21',
      awayLogo: at.logo || at.logos?.[0]?.href || '',
      awayRecord: away?.records?.[0]?.summary || '',
      awayRank: awayRankRaw >= 1 && awayRankRaw <= 25 ? awayRankRaw : 0,
      awayScore: parseInt(away?.score || '0', 10) || 0,
      homeTeamId: String(ht.id || ''),
      homeName: ht.shortDisplayName || ht.name || 'Home',
      homeAbbrev: ht.abbreviation || 'HOM',
      homeColorHex: ht.color ? `#${ht.color}` : '#1B5E3A',
      homeLogo: ht.logo || ht.logos?.[0]?.href || '',
      homeRecord: home?.records?.[0]?.summary || '',
      homeRank: homeRankRaw >= 1 && homeRankRaw <= 25 ? homeRankRaw : 0,
      homeScore: parseInt(home?.score || '0', 10) || 0,
      possessionSide: String(sit?.possession || '') === String(ht.id || '') ? 'home' : 'away',
      down: sit?.down || 1,
      yardsToGo: sit?.distance || 10,
      lastPlayText: sit?.lastPlay?.text || '',
      leaders: [],
    };
  };

  return [
    ...(nfl.events || []).map((e) => mapEv(e, 'nfl', 'pro_nfl')),
    ...(cfb.events || []).map((e) => mapEv(e, 'college-football', 'college')),
  ].filter(Boolean);
}

async function fetchFootballHubExtrasDual() {
  try {
    const r = await fetch('/api/football-hub?section=all');
    if (r.ok) {
      return await r.json();
    }
  } catch {
    // fallback below
  }
  return { nflStandings: [], cfbRankings: { pollName: 'AP Top 25', ranks: [] }, news: [] };
}

export async function refreshLiveFootballHubData(callbacks = {}) {
  const [games, extras] = await Promise.all([
    fetchLiveGamesDual().catch(() => []),
    Date.now() - lastHubFetchAt > 90000
      ? fetchFootballHubExtrasDual().catch(() => null)
      : Promise.resolve(null),
  ]);

  if (Array.isArray(games)) {
    liveHubGames = games;
    evaluateMyTeamsLiveAlerts(liveHubGames, loadFavoriteTeamKeys());
  }
  if (extras) {
    lastHubFetchAt = Date.now();
    if (Array.isArray(extras.nflStandings)) nflStandingsData = extras.nflStandings;
    if (extras.cfbRankings?.ranks) cfbRankingsData = extras.cfbRankings;
    if (Array.isArray(extras.news)) footballNewsData = extras.news;
  }
  if (activeHubSection === 'fantasy') {
    await refreshFantasySlatePlayers(false);
  }

  renderRedZoneScoreboardTicker(callbacks);
  renderLiveFootballHubView(callbacks);
  updateLiveNavBadge();
}

function updateLiveNavBadge() {
  const badge = document.getElementById('live-hub-count-badge');
  if (!badge) return;
  const inPlay = liveHubGames.filter((g) => g.state === 'in').length;
  const rz = liveHubGames.filter((g) => g.isRedZone).length;
  if (rz > 0) {
    badge.textContent = `${rz} RZ`;
    badge.classList.remove('hidden');
    badge.style.background = '#FF3B4E';
    badge.style.color = '#FFF';
  } else if (inPlay > 0) {
    badge.textContent = String(inPlay);
    badge.classList.remove('hidden');
    badge.style.background = '';
    badge.style.color = '';
  } else {
    badge.classList.add('hidden');
  }
}

// --- Collapsible RedZone & Favorite Teams Ticker on Main Scoreboard ---
export function renderRedZoneScoreboardTicker(callbacks = {}) {
  const host = document.getElementById('live-redzone-ticker-strip');
  if (!host) return;
  if (!liveHubGames || liveHubGames.length === 0) {
    host.classList.add('hidden');
    return;
  }

  const favs = loadFavoriteTeamKeys();
  const featured = liveHubGames
    .filter((g) => {
      const isFav =
        favs.includes(`${g.league}:${String(g.awayAbbrev).toUpperCase()}`) ||
        favs.includes(`${g.league}:${String(g.homeAbbrev).toUpperCase()}`);
      return isFav || g.isRedZone || g.state === 'in' || g.league === 'nfl' || g.awayRank > 0 || g.homeRank > 0;
    })
    .sort((a, b) => {
      const aFav =
        isFavoriteTeam(a.league, a.awayAbbrev) || isFavoriteTeam(a.league, a.homeAbbrev) ? 0 : 1;
      const bFav =
        isFavoriteTeam(b.league, b.awayAbbrev) || isFavoriteTeam(b.league, b.homeAbbrev) ? 0 : 1;
      if (aFav !== bFav) return aFav - bFav;
      if (a.isRedZone !== b.isRedZone) return a.isRedZone ? -1 : 1;
      const rank = (s) => (s === 'in' ? 0 : s === 'pre' ? 1 : 2);
      return rank(a.state) - rank(b.state);
    })
    .slice(0, 14);

  if (featured.length === 0) {
    host.classList.add('hidden');
    return;
  }

  host.classList.remove('hidden');
  host.innerHTML = `
    <button type="button" class="rz-ticker-hub-pill" id="btn-ticker-jump-live">
      <span class="rz-live-dot"></span>
      <span>LIVE HUB</span>
    </button>
    <div class="rz-ticker-scroll">
      ${featured
        .map((g) => {
          const fav = isFavoriteTeam(g.league, g.awayAbbrev) || isFavoriteTeam(g.league, g.homeAbbrev);
          return `
            <button type="button" class="rz-ticker-chip ${g.isRedZone ? 'is-redzone' : ''} ${fav ? 'is-fav' : ''}" data-ticker-ev="${esc(g.eventId)}" data-ticker-lg="${esc(g.league)}">
              ${g.isRedZone ? '<span class="rz-mini-tag">RZ</span>' : fav ? '<span class="rz-fav-star">★</span>' : ''}
              ${g.awayLogo ? `<img src="${esc(g.awayLogo)}" alt="" class="rz-chip-logo" loading="lazy" />` : ''}
              <strong>${esc(g.awayAbbrev)}</strong>
              <span class="rz-chip-score">${
                g.state === 'pre' ? 'vs' : isGameScoreRevealed(g.eventId) ? `${g.awayScore}-${g.homeScore}` : '••-••'
              }</span>
              ${g.homeLogo ? `<img src="${esc(g.homeLogo)}" alt="" class="rz-chip-logo" loading="lazy" />` : ''}
              <strong>${esc(g.homeAbbrev)}</strong>
              <span class="rz-chip-status">${esc(g.statusDetail || g.league.toUpperCase())}</span>
            </button>
          `;
        })
        .join('')}
    </div>
  `;

  host.querySelector('#btn-ticker-jump-live')?.addEventListener('click', () => {
    if (typeof callbacks.onSwitchView === 'function') callbacks.onSwitchView('live');
  });

  host.querySelectorAll('[data-ticker-ev]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const evId = btn.getAttribute('data-ticker-ev');
      const lg = btn.getAttribute('data-ticker-lg');
      const match = liveHubGames.find((x) => x.eventId === evId && x.league === lg);
      if (match) openGameCenterModal(match, callbacks);
    });
  });
}

// --- Full View 5: GAMEDAY LIVE HUB (Scores | Standings & Top 25 | News Wire) ---
export function renderLiveFootballHubView(callbacks = {}) {
  const container = document.getElementById('live-hub-content');
  if (!container) return;

  // Sync top section tabs & Alerts toggle label
  document.querySelectorAll('[data-live-hub-sec]').forEach((btn) => {
    btn.classList.toggle('active', btn.getAttribute('data-live-hub-sec') === activeHubSection);
  });
  const alertBtn = document.getElementById('btn-live-hub-alerts');
  if (alertBtn) {
    const on = isMyTeamAlertsEnabled();
    alertBtn.textContent = on ? 'Alerts: ON' : 'Alerts: OFF';
    alertBtn.classList.toggle('photo-glass-btn--gold', on);
  }

  if (activeHubSection === 'quadbox') {
    container.innerHTML = renderQuadBoxCommandWallHtml(liveHubGames, loadFavoriteTeamKeys());
    container.querySelectorAll('[data-quad-pin-ev]').forEach((btn) => {
      btn.addEventListener('click', (e) => {
        e.stopPropagation();
        togglePinQuadBox(
          btn.getAttribute('data-quad-pin-lg') || 'nfl',
          btn.getAttribute('data-quad-pin-ev') || ''
        );
        renderLiveFootballHubView(callbacks);
      });
    });
    container.querySelectorAll('[data-gc-ev]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const evId = btn.getAttribute('data-gc-ev');
        const lg = btn.getAttribute('data-gc-lg');
        const match = liveHubGames.find((x) => x.eventId === evId && x.league === lg);
        if (match) openGameCenterModal(match, callbacks);
      });
    });
    container.querySelectorAll('[data-mirror-ev]').forEach((btn) => {
      btn.addEventListener('click', (e) => {
        e.stopPropagation();
        const evId = btn.getAttribute('data-mirror-ev');
        const lg = btn.getAttribute('data-mirror-lg');
        const match = liveHubGames.find((x) => x.eventId === evId && x.league === lg);
        if (match && typeof callbacks.onMirrorLiveGame === 'function') {
          callbacks.onMirrorLiveGame(match);
        }
      });
    });
    return;
  }

  if (activeHubSection === 'fantasy') {
    container.innerHTML = renderMyFantasyTrackerHtml(fantasySearchQuery);
    refreshFantasySlatePlayers(false).then(() => {
      if (activeHubSection === 'fantasy' && !document.activeElement?.id?.includes('fantasy-pool-search')) {
        // Re-render once slate loads if initially empty
      }
    });
    container.querySelectorAll('[data-fpts-mode]').forEach((btn) => {
      btn.addEventListener('click', () => {
        setFantasyScoringMode(btn.getAttribute('data-fpts-mode') || 'ppr');
        renderLiveFootballHubView(callbacks);
      });
    });
    container.querySelectorAll('[data-fpts-toggle]').forEach((btn) => {
      btn.addEventListener('click', () => {
        try {
          const obj = JSON.parse(btn.getAttribute('data-fpts-toggle') || '{}');
          toggleFantasyStarter(obj);
          renderLiveFootballHubView(callbacks);
        } catch {
          // ignore
        }
      });
    });
    container.querySelectorAll('[data-fpts-remove-name]').forEach((btn) => {
      btn.addEventListener('click', () => {
        toggleFantasyStarter({
          name: btn.getAttribute('data-fpts-remove-name') || '',
          teamAbbrev: btn.getAttribute('data-fpts-remove-team') || '',
        });
        renderLiveFootballHubView(callbacks);
      });
    });
    container.querySelectorAll('[data-ath-dossier]').forEach((el) => {
      el.addEventListener('click', () => {
        try {
          const info = JSON.parse(el.getAttribute('data-ath-dossier') || '{}');
          openLiveAthleteDossierModal(info, callbacks.openModal);
        } catch {
          // ignore
        }
      });
    });
    const fInp = container.querySelector('#input-fantasy-pool-search');
    if (fInp) {
      fInp.addEventListener('input', () => {
        fantasySearchQuery = fInp.value;
        renderLiveFootballHubView(callbacks);
        const nxt = document.getElementById('input-fantasy-pool-search');
        if (nxt) {
          nxt.focus();
          nxt.setSelectionRange(fantasySearchQuery.length, fantasySearchQuery.length);
        }
      });
    }
    return;
  }

  if (activeHubSection === 'playoffs') {
    container.innerHTML = renderPlayoffBracketSimulatorHtml(nflStandingsData, cfbRankingsData);
    container.querySelectorAll('[data-brk-lg]').forEach((btn) => {
      btn.addEventListener('click', () => {
        setActivePlayoffLeague(btn.getAttribute('data-brk-lg') || 'NFL');
        renderLiveFootballHubView(callbacks);
      });
    });
    container.querySelectorAll('[data-brk-slot]').forEach((btn) => {
      btn.addEventListener('click', () => {
        setBracketSlotWinner(
          btn.getAttribute('data-brk-slot') || '',
          btn.getAttribute('data-brk-team') || ''
        );
        renderLiveFootballHubView(callbacks);
      });
    });
    container.querySelector('#btn-brk-autosim')?.addEventListener('click', () => {
      randomizeUpsetSimulation(nflStandingsData, cfbRankingsData);
      renderLiveFootballHubView(callbacks);
    });
    container.querySelector('#btn-brk-reset')?.addEventListener('click', () => {
      resetBracketSimulation();
      renderLiveFootballHubView(callbacks);
    });
    container.querySelector('#btn-brk-export-png')?.addEventListener('click', () => {
      exportPlayoffBracketPosterPng(nflStandingsData, cfbRankingsData);
    });
    return;
  }

  if (activeHubSection === 'standings') {
    container.innerHTML = renderStandingsAndRankingsHtml();
    wireStandingsEvents(container, callbacks);
    return;
  }

  if (activeHubSection === 'news') {
    container.innerHTML = renderPhotographicNewsWireHtml();
    return;
  }

  // Default: SCORES (Apple Sports / RedZone Multi-Game Board)
  const favs = loadFavoriteTeamKeys();
  const filtered = liveHubGames.filter((g) => {
    const isFav =
      favs.includes(`${g.league}:${String(g.awayAbbrev).toUpperCase()}`) ||
      favs.includes(`${g.league}:${String(g.homeAbbrev).toUpperCase()}`);
    if (activeScoreFilter === 'favs' && !isFav) return false;
    if (activeScoreFilter === 'redzone' && !g.isRedZone && g.state !== 'in') return false;
    if (activeScoreFilter === 'nfl' && g.league !== 'nfl') return false;
    if (activeScoreFilter === 'top25' && !(g.awayRank > 0 || g.homeRank > 0)) return false;
    if (activeScoreFilter === 'ncaa' && g.league !== 'college-football') return false;
    if (scoreSearchQuery) {
      const hay = `${g.awayName} ${g.homeName} ${g.awayAbbrev} ${g.homeAbbrev}`.toLowerCase();
      if (!hay.includes(scoreSearchQuery.toLowerCase())) return false;
    }
    return true;
  });

  const filters = [
    ['all', `All (${liveHubGames.length})`],
    ['favs', `My Teams (${favs.length})`],
    ['redzone', 'Live & RedZone'],
    ['nfl', 'NFL'],
    ['top25', 'NCAA Top 25'],
    ['ncaa', 'All NCAA'],
  ];

  const nflPostLabels = [
    [1, 'Wild Card'],
    [2, 'Divisional'],
    [3, 'Conf Champ'],
    [5, 'Super Bowl'],
  ];

  const dateBadgeLabel =
    scoreboardSlateState.preset === 'date'
      ? formatReadableDateOffset(scoreboardSlateState.dateOffsetDays)
      : 'Today';

  container.innerHTML = `
    ${renderInlineRedZoneAndThrillerBannerHtml(liveHubGames)}
    <div class="panel-card" style="padding:10px 12px;margin-bottom:10px;display:flex;flex-wrap:wrap;align-items:center;justify-content:space-between;gap:8px;">
      <div style="display:flex;flex-wrap:wrap;align-items:center;gap:6px;">
        <button type="button" class="live-filter-chip ${scoreboardSlateState.preset === 'live' ? 'active' : ''}" data-slate-preset="live">Live / Current</button>
        <button type="button" class="live-filter-chip" data-slate-day-delta="-1" title="Previous Day">&larr; -1d</button>
        <button type="button" class="live-filter-chip ${scoreboardSlateState.preset === 'date' ? 'active' : ''}" data-slate-preset="date">${esc(dateBadgeLabel)}</button>
        <button type="button" class="live-filter-chip" data-slate-day-delta="1" title="Next Day">+1d &rarr;</button>
        <button type="button" class="live-filter-chip ${scoreboardSlateState.preset === 'bowls' ? 'active' : ''}" data-slate-preset="bowls">College Bowls &amp; CFP</button>
        <select id="sel-slate-nfl-week" class="text-input" style="width:auto;padding:4px 8px;height:32px;font-size:0.78rem;">
          <option value="">NFL Reg Week...</option>
          ${Array.from({ length: 18 }, (_, i) => i + 1)
            .map(
              (w) =>
                `<option value="${w}" ${scoreboardSlateState.preset === 'nfl_reg' && scoreboardSlateState.nflWeek === w ? 'selected' : ''}>NFL Week ${w}</option>`
            )
            .join('')}
        </select>
        <select id="sel-slate-nfl-post" class="text-input" style="width:auto;padding:4px 8px;height:32px;font-size:0.78rem;">
          <option value="">NFL Playoffs...</option>
          ${nflPostLabels
            .map(
              ([wk, lbl]) =>
                `<option value="${wk}" ${scoreboardSlateState.preset === 'nfl_post' && scoreboardSlateState.nflPostWeek === wk ? 'selected' : ''}>NFL ${esc(lbl)}</option>`
            )
            .join('')}
        </select>
      </div>
      <button type="button" id="btn-open-injury-tx-wire" class="photo-glass-btn photo-glass-btn--gold">
        Injury &amp; Transactions Wire
      </button>
    </div>

    <div class="live-hub-filter-bar">
      <div class="live-hub-chips">
        ${filters
          .map(
            ([key, label]) => `
          <button type="button" class="live-filter-chip ${activeScoreFilter === key ? 'active' : ''}" data-score-filter="${key}">
            ${esc(label)}
          </button>`
          )
          .join('')}
      </div>
      <input
        id="input-live-hub-search"
        type="search"
        class="live-hub-search"
        placeholder="Search NFL or College team..."
        value="${esc(scoreSearchQuery)}"
      />
    </div>

    ${
      scoreboardLoading
        ? `<div class="panel-card"><div class="empty-state">Loading selected ESPN slate...</div></div>`
        : filtered.length === 0
          ? `<div class="panel-card"><div class="empty-state">No matchups scheduled on this slate/filter. Try <strong>Live / Current</strong>, <strong>College Bowls &amp; CFP</strong>, or another week.</div></div>`
          : (() => {
              const capped = filtered.slice(0, 75);
              const isFavGame = (g) =>
                favs.includes(`${g.league}:${String(g.awayAbbrev).toUpperCase()}`) ||
                favs.includes(`${g.league}:${String(g.homeAbbrev).toUpperCase()}`);
              const favGames = activeScoreFilter === 'all' ? capped.filter(isFavGame) : [];
              const nflGames = capped.filter((g) => g.league === 'nfl');
              const ncaaGames = capped.filter((g) => g.league !== 'nfl');

              const buildOrgBlock = (title, sub, accent, badge, list) =>
                list.length === 0
                  ? ''
                  : `<section class="org-section-card" style="--org-accent:${accent};margin-bottom:14px;">
                      <div class="org-section-head">
                        <div>
                          <h3 class="org-section-title">${title}</h3>
                          <p class="org-section-sub">${sub}</p>
                        </div>
                        <span class="org-section-badge">${badge}</span>
                      </div>
                      <div class="live-scorecards-grid">
                        ${list.map((g) => renderAppleSportsGameCardHtml(g)).join('')}
                      </div>
                    </section>`;

              if (activeScoreFilter === 'nfl' || activeScoreFilter === 'ncaa' || activeScoreFilter === 'top25' || activeScoreFilter === 'favs') {
                const singleTitle =
                  activeScoreFilter === 'nfl'
                    ? 'NFL — National Football League'
                    : activeScoreFilter === 'favs'
                      ? '★ My Favorite Organizations'
                      : 'NCAA — College Football';
                const singleAccent = activeScoreFilter === 'nfl' ? '#C084FC' : activeScoreFilter === 'favs' ? '#FCC934' : '#60A5FA';
                return buildOrgBlock(singleTitle, 'Live & scheduled gameday matchups', singleAccent, `${capped.length} Games`, capped);
              }

              return (
                buildOrgBlock('★ My Favorite Organizations', 'Pinned NFL & NCAA teams', '#FCC934', `${favGames.length} Pinned`, favGames) +
                buildOrgBlock('NFL — National Football League', '32 NFL Franchises • Live Scores & RedZone', '#C084FC', `${nflGames.length} NFL`, nflGames) +
                buildOrgBlock('NCAA — College Football', 'FBS, FCS & Collegiate Matchups', '#60A5FA', `${ncaaGames.length} NCAA`, ncaaGames)
              );
            })()
    }
  `;

  const reloadSlate = async () => {
    scoreboardLoading = true;
    renderLiveFootballHubView(callbacks);
    try {
      const nextGames = await fetchLiveGamesDual();
      if (Array.isArray(nextGames)) liveHubGames = nextGames;
    } finally {
      scoreboardLoading = false;
      renderLiveFootballHubView(callbacks);
    }
  };

  container.querySelectorAll('[data-slate-preset]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const p = btn.getAttribute('data-slate-preset') || 'live';
      scoreboardSlateState.preset = p;
      if (p === 'live') scoreboardSlateState.dateOffsetDays = 0;
      if (p === 'bowls') activeScoreFilter = 'all';
      reloadSlate();
    });
  });

  container.querySelectorAll('[data-slate-day-delta]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const delta = Number(btn.getAttribute('data-slate-day-delta') || 0);
      if (scoreboardSlateState.preset !== 'date') {
        scoreboardSlateState.preset = 'date';
        scoreboardSlateState.dateOffsetDays = delta;
      } else {
        scoreboardSlateState.dateOffsetDays += delta;
      }
      reloadSlate();
    });
  });

  container.querySelector('#sel-slate-nfl-week')?.addEventListener('change', (e) => {
    const wk = Number(e.target.value || 0);
    if (wk >= 1 && wk <= 18) {
      scoreboardSlateState.preset = 'nfl_reg';
      scoreboardSlateState.nflWeek = wk;
      activeScoreFilter = 'all';
      reloadSlate();
    }
  });

  container.querySelector('#sel-slate-nfl-post')?.addEventListener('change', (e) => {
    const wk = Number(e.target.value || 0);
    if (wk >= 1 && wk <= 5) {
      scoreboardSlateState.preset = 'nfl_post';
      scoreboardSlateState.nflPostWeek = wk;
      activeScoreFilter = 'all';
      reloadSlate();
    }
  });

  container.querySelector('#btn-open-injury-tx-wire')?.addEventListener('click', () => {
    openLiveInjuryAndTransactionsModal(loadFavoriteTeamKeys(), callbacks.openModal, (athInfo) => {
      openLiveAthleteDossierModal(athInfo, callbacks.openModal);
    });
  });

  container.querySelectorAll('[data-score-filter]').forEach((btn) => {
    btn.addEventListener('click', () => {
      activeScoreFilter = btn.getAttribute('data-score-filter') || 'all';
      renderLiveFootballHubView(callbacks);
    });
  });

  const searchInp = container.querySelector('#input-live-hub-search');
  if (searchInp) {
    searchInp.addEventListener('input', () => {
      scoreSearchQuery = searchInp.value;
      renderLiveFootballHubView(callbacks);
      const nextInp = document.getElementById('input-live-hub-search');
      if (nextInp) {
        nextInp.focus();
        nextInp.setSelectionRange(scoreSearchQuery.length, scoreSearchQuery.length);
      }
    });
  }

  container.querySelectorAll('[data-gc-ev]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const evId = btn.getAttribute('data-gc-ev');
      const lg = btn.getAttribute('data-gc-lg');
      const match = liveHubGames.find((x) => x.eventId === evId && x.league === lg);
      if (match) openGameCenterModal(match, callbacks);
    });
  });

  container.querySelectorAll('[data-mirror-ev]').forEach((btn) => {
    btn.addEventListener('click', (e) => {
      e.stopPropagation();
      const evId = btn.getAttribute('data-mirror-ev');
      const lg = btn.getAttribute('data-mirror-lg');
      const match = liveHubGames.find((x) => x.eventId === evId && x.league === lg);
      if (match && typeof callbacks.onMirrorLiveGame === 'function') {
        callbacks.onMirrorLiveGame(match);
      }
    });
  });

  container.querySelectorAll('[data-quad-card-ev]').forEach((btn) => {
    btn.addEventListener('click', (e) => {
      e.stopPropagation();
      togglePinQuadBox(
        btn.getAttribute('data-quad-card-lg') || 'nfl',
        btn.getAttribute('data-quad-card-ev') || ''
      );
      renderLiveFootballHubView(callbacks);
    });
  });

  container.querySelectorAll('[data-fav-toggle]').forEach((btn) => {
    btn.addEventListener('click', (e) => {
      e.stopPropagation();
      const lg = btn.getAttribute('data-fav-lg');
      const abbr = btn.getAttribute('data-fav-toggle');
      toggleFavoriteTeam(lg, abbr);
      renderRedZoneScoreboardTicker(callbacks);
      renderLiveFootballHubView(callbacks);
    });
  });

  container.querySelectorAll('[data-team-sched]').forEach((btn) => {
    btn.addEventListener('click', (e) => {
      e.stopPropagation();
      try {
        const info = JSON.parse(btn.getAttribute('data-team-sched') || '{}');
        openTeamSeasonScheduleModal(info, callbacks.openModal);
      } catch {
        // ignore
      }
    });
  });

  container.querySelector('#btn-inline-dvr-shield')?.addEventListener('click', () => {
    toggleDvrSpoilerShield();
    renderRedZoneScoreboardTicker(callbacks);
    renderLiveFootballHubView(callbacks);
  });

  container.querySelector('#btn-inline-ncaa-confs')?.addEventListener('click', () => {
    openNcaaConferenceScoreboardModal(callbacks.openModal, {
      onLoadMatchup: (match) => {
        if (typeof callbacks.onMirrorLiveGame === 'function') callbacks.onMirrorLiveGame(match);
      },
      onDvrChanged: () => {
        renderRedZoneScoreboardTicker(callbacks);
        renderLiveFootballHubView(callbacks);
      },
    });
  });

  container.querySelector('#btn-inline-nfl-clinch')?.addEventListener('click', () => {
    openNflClinchingTrackerModal(callbacks.openModal);
  });

  container.querySelectorAll('[data-hot-box-ev]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const evId = btn.getAttribute('data-hot-box-ev');
      const lg = btn.getAttribute('data-hot-box-lg');
      const match = liveHubGames.find((x) => x.eventId === evId && x.league === lg);
      if (match) {
        openLiveBoxScoreDrawerModal(match, liveHubGames, callbacks.openModal, {
          onLoadMatchup: (m) => {
            if (typeof callbacks.onMirrorLiveGame === 'function') callbacks.onMirrorLiveGame(m);
          },
          onDvrChanged: () => {
            renderRedZoneScoreboardTicker(callbacks);
            renderLiveFootballHubView(callbacks);
          },
        });
      }
    });
  });

  container.querySelectorAll('[data-dvr-rev-ev]').forEach((btn) => {
    btn.addEventListener('click', (e) => {
      e.stopPropagation();
      toggleGameScoreRevealed(btn.getAttribute('data-dvr-rev-ev'));
      renderRedZoneScoreboardTicker(callbacks);
      renderLiveFootballHubView(callbacks);
    });
  });

  container.querySelectorAll('[data-wx-ev]').forEach((btn) => {
    btn.addEventListener('click', (e) => {
      e.stopPropagation();
      const evId = btn.getAttribute('data-wx-ev');
      const lg = btn.getAttribute('data-wx-lg');
      const match = liveHubGames.find((x) => x.eventId === evId && x.league === lg);
      if (match) {
        const q = [match.venueCity, match.venueState].filter(Boolean).join(', ') || match.venue || match.homeName;
        openKickoffWeatherForecastModal(
          {
            query: q,
            venueName: match.venue || '',
            kickoffIso: match.kickoffIso || '',
            indoorDome: Boolean(match.venueIndoor),
            matchupLabel: `${match.awayAbbrev} @ ${match.homeAbbrev}`,
          },
          callbacks.openModal
        );
      }
    });
  });
}

function renderAppleSportsGameCardHtml(g) {
  const awayFav = isFavoriteTeam(g.league, g.awayAbbrev);
  const homeFav = isFavoriteTeam(g.league, g.homeAbbrev);
  const quadPinned = isPinnedToQuadBox(g.league, g.eventId);
  const isLive = g.state === 'in';
  const dvrOn = isDvrSpoilerShieldEnabled();
  const scoreRevealed = isGameScoreRevealed(g.eventId);
  const topLeader = scoreRevealed ? g.leaders?.[0] || null : null;
  const situationLine =
    isLive && g.down && scoreRevealed
      ? `${g.down}${g.down === 1 ? 'st' : g.down === 2 ? 'nd' : g.down === 3 ? 'rd' : 'th'} & ${g.yardsToGo}${g.possessionText ? ` • ${g.possessionText}` : ''}`
      : g.oddsDetails || g.venue || '';

  return `
    <article class="apple-game-card ${g.isRedZone ? 'is-redzone' : ''} ${isLive ? 'is-live' : ''}" style="--away-c:${esc(g.awayColorHex)};--home-c:${esc(g.homeColorHex)};">
      ${
        g.eventHeadline
          ? `<div style="font-size:0.68rem;font-weight:800;letter-spacing:0.06em;text-transform:uppercase;color:#fcc934;margin-bottom:4px;">${esc(g.eventHeadline)}</div>`
          : ''
      }
      <div class="apple-game-top">
        <div style="display:flex;align-items:center;gap:6px;">
          <span class="apple-league-pill">${g.league === 'nfl' ? 'NFL' : 'NCAA'}</span>
          ${g.isRedZone ? '<span class="apple-rz-badge">RED ZONE</span>' : isLive ? '<span class="apple-live-badge">LIVE</span>' : ''}
          <span class="apple-status-txt">${esc(g.statusDetail || '')}</span>
        </div>
        <div style="display:flex;align-items:center;gap:5px;">
          ${g.broadcast ? `<span class="apple-tv-pill">${esc(g.broadcast)}</span>` : ''}
          <button type="button" class="quad-pin-chip" data-wx-ev="${esc(g.eventId)}" data-wx-lg="${esc(g.league)}" title="Stadium Kickoff Weather &amp; Wind">Wx</button>
          <button type="button" class="quad-pin-chip ${quadPinned ? 'is-on' : ''}" data-quad-card-ev="${esc(g.eventId)}" data-quad-card-lg="${esc(g.league)}" title="Pin to Quad-Box 4-Up Wall">4-Up</button>
        </div>
      </div>

      <div class="apple-teams-stack" data-gc-ev="${esc(g.eventId)}" data-gc-lg="${esc(g.league)}" style="cursor:pointer;">
        <div class="apple-team-row">
          <div class="apple-team-id">
            <button type="button" class="apple-fav-btn ${awayFav ? 'is-on' : ''}" data-fav-lg="${esc(g.league)}" data-fav-toggle="${esc(g.awayAbbrev)}" title="Pin ${esc(g.awayName)}">★</button>
            ${g.awayLogo ? `<img src="${esc(g.awayLogo)}" alt="" class="apple-team-logo" loading="lazy" />` : ''}
            ${g.awayRank > 0 ? `<span class="apple-rank-num">#${g.awayRank}</span>` : ''}
            <span class="apple-team-name">${esc(g.awayName)}</span>
            ${g.awayRecord ? `<span class="apple-team-rec">${esc(g.awayRecord)}</span>` : ''}
            <button type="button" class="quad-pin-chip" style="padding:1px 6px;font-size:0.62rem;" data-team-sched='${esc(
              JSON.stringify({
                league: g.league,
                teamId: g.awayTeamId,
                abbrev: g.awayAbbrev,
                teamName: g.awayName,
              })
            )}' title="${esc(g.awayName)} Full Season Schedule &amp; TV">Sched</button>
            ${isLive && scoreRevealed && g.possessionSide === 'away' ? '<span class="apple-poss-dot" title="Possession"></span>' : ''}
          </div>
          <span class="apple-team-score">${g.state === 'pre' ? '—' : scoreRevealed ? g.awayScore : '••'}</span>
        </div>

        <div class="apple-team-row">
          <div class="apple-team-id">
            <button type="button" class="apple-fav-btn ${homeFav ? 'is-on' : ''}" data-fav-lg="${esc(g.league)}" data-fav-toggle="${esc(g.homeAbbrev)}" title="Pin ${esc(g.homeName)}">★</button>
            ${g.homeLogo ? `<img src="${esc(g.homeLogo)}" alt="" class="apple-team-logo" loading="lazy" />` : ''}
            ${g.homeRank > 0 ? `<span class="apple-rank-num">#${g.homeRank}</span>` : ''}
            <span class="apple-team-name">${esc(g.homeName)}</span>
            ${g.homeRecord ? `<span class="apple-team-rec">${esc(g.homeRecord)}</span>` : ''}
            <button type="button" class="quad-pin-chip" style="padding:1px 6px;font-size:0.62rem;" data-team-sched='${esc(
              JSON.stringify({
                league: g.league,
                teamId: g.homeTeamId,
                abbrev: g.homeAbbrev,
                teamName: g.homeName,
              })
            )}' title="${esc(g.homeName)} Full Season Schedule &amp; TV">Sched</button>
            ${isLive && scoreRevealed && g.possessionSide === 'home' ? '<span class="apple-poss-dot" title="Possession"></span>' : ''}
          </div>
          <span class="apple-team-score">${g.state === 'pre' ? '—' : scoreRevealed ? g.homeScore : '••'}</span>
        </div>
      </div>

      ${situationLine ? `<div class="apple-situation-bar">${esc(situationLine)}</div>` : ''}

      ${
        topLeader
          ? `<div class="apple-leader-strip">
              ${buildHeadshotAvatarHtml(topLeader.name, topLeader.headshot, '#FCC934', 28, topLeader.jersey ? `#${topLeader.jersey}` : '')}
              <div class="apple-leader-copy">
                <strong>${esc(topLeader.name)}</strong>
                <span>${esc(topLeader.displayValue)}</span>
              </div>
            </div>`
          : ''
      }

      <div class="apple-card-actions">
        ${
          dvrOn && g.state !== 'pre'
            ? `<button type="button" class="photo-glass-btn" data-dvr-rev-ev="${esc(g.eventId)}">${
                scoreRevealed ? 'Hide Score' : 'Reveal Score'
              }</button>`
            : ''
        }
        <button type="button" class="photo-glass-btn" data-gc-ev="${esc(g.eventId)}" data-gc-lg="${esc(g.league)}">Game Center</button>
        <button type="button" class="photo-glass-btn photo-glass-btn--gold" data-mirror-ev="${esc(g.eventId)}" data-mirror-lg="${esc(g.league)}">Load to Scorekeeper</button>
      </div>
    </article>
  `;
}

// --- Standings (NFL AFC / NFC Playoff Picture / 2027 Draft Order & Bubble) & NCAA Top 25 Rankings ---
function renderStandingsAndRankingsHtml() {
  const tabs = [
    ['AFC', 'NFL • AFC'],
    ['NFC', 'NFL • NFC'],
    ['DRAFT', '2027 Draft & Bubble'],
    ['TOP25', cfbRankingsData?.shortPollName || 'NCAA Top 25'],
  ];

  let bodyHtml = '';
  if (activeStandingsFilter === 'DRAFT') {
    bodyHtml = renderDraftOrderAndClinchingHtml(nflStandingsData, loadFavoriteTeamKeys());
  } else if (activeStandingsFilter === 'TOP25') {
    const ranks = cfbRankingsData?.ranks || [];
    bodyHtml =
      ranks.length === 0
        ? `<div class="empty-state">Top 25 rankings loading from live feed...</div>`
        : `<div class="standings-list">
            ${ranks
              .map((r) => {
                const fav = isFavoriteTeam('college-football', r.abbrev);
                const trendTxt =
                  r.trend > 0 ? `▲${r.trend}` : r.trend < 0 ? `▼${Math.abs(r.trend)}` : '—';
                const trendCol =
                  r.trend > 0 ? '#50E39A' : r.trend < 0 ? '#FF5C6C' : 'rgba(255,255,255,0.45)';
                return `
                  <div class="standings-row ${r.rank <= 12 ? 'is-playoff-cut' : ''}">
                    <span class="standings-seed">#${r.rank}</span>
                    <button type="button" class="apple-fav-btn ${fav ? 'is-on' : ''}" data-st-fav-lg="college-football" data-st-fav="${esc(r.abbrev)}">★</button>
                    ${r.logo ? `<img src="${esc(r.logo)}" alt="" class="apple-team-logo" loading="lazy" />` : ''}
                    <div class="standings-team-col" style="cursor:pointer;" data-st-sched='${esc(
                      JSON.stringify({
                        league: 'college-football',
                        teamId: r.teamId || '',
                        abbrev: r.abbrev,
                        teamName: r.name,
                      })
                    )}' title="View Full Season Schedule &amp; TV Networks">
                      <strong>${esc(r.name)}</strong>
                      <span>${esc(r.record)}${r.points ? ` • ${r.points} Poll Pts` : ''} • Tap for Schedule &amp; TV</span>
                    </div>
                    <span class="standings-trend" style="color:${trendCol};">${trendTxt}</span>
                  </div>
                `;
              })
              .join('')}
          </div>`;
  } else {
    const confBlock =
      nflStandingsData.find(
        (c) => String(c.conference).toUpperCase() === activeStandingsFilter
      ) || nflStandingsData[0];
    const teams = confBlock?.teams || [];
    bodyHtml =
      teams.length === 0
        ? `<div class="empty-state">NFL conference standings loading...</div>`
        : `<div class="standings-list">
            ${teams
              .map((t, idx) => {
                const seed = t.seed > 0 ? t.seed : idx + 1;
                const inPlayoffs = seed <= 7;
                const fav = isFavoriteTeam('nfl', t.abbrev);
                const clTag =
                  t.clincher === 'z' || t.clincher === '*'
                    ? 'CLINCHED #1 SEED'
                    : t.clincher === 'y'
                      ? 'CLINCHED DIVISION'
                      : t.clincher === 'x'
                        ? 'CLINCHED PLAYOFFS'
                        : t.clincher === 'e'
                          ? 'ELIMINATED'
                          : inPlayoffs
                            ? 'PLAYOFF PICTURE'
                            : 'IN THE HUNT';
                return `
                  <div class="standings-row ${inPlayoffs ? 'is-playoff-cut' : ''}">
                    <span class="standings-seed">${seed}</span>
                    <button type="button" class="apple-fav-btn ${fav ? 'is-on' : ''}" data-st-fav-lg="nfl" data-st-fav="${esc(t.abbrev)}">★</button>
                    ${t.logo ? `<img src="${esc(t.logo)}" alt="" class="apple-team-logo" loading="lazy" />` : ''}
                    <div class="standings-team-col" style="cursor:pointer;" data-st-sched='${esc(
                      JSON.stringify({
                        league: 'nfl',
                        teamId: t.teamId || '',
                        abbrev: t.abbrev,
                        teamName: t.name,
                      })
                    )}' title="View Full Season Schedule &amp; TV Networks">
                      <strong>${esc(t.name)}</strong>
                      <span>${clTag}${t.streak ? ` • ${esc(t.streak)}` : ''} • Schedule &amp; TV</span>
                    </div>
                    <div class="standings-nums">
                      <strong>${esc(t.record)}</strong>
                      <span>DIFF ${esc(t.diff)}</span>
                    </div>
                  </div>
                `;
              })
              .join('')}
          </div>`;
  }

  return `
    <div class="panel-card">
      <div class="telemetry-tabs-bar" style="margin-bottom:12px;">
        ${tabs
          .map(
            ([k, lbl]) => `
          <button type="button" class="telemetry-tab-btn ${activeStandingsFilter === k ? 'active' : ''}" data-standings-tab="${k}">
            ${esc(lbl)}
          </button>`
          )
          .join('')}
      </div>
      ${bodyHtml}
    </div>
  `;
}

function wireStandingsEvents(container, callbacks) {
  container.querySelectorAll('[data-standings-tab]').forEach((btn) => {
    btn.addEventListener('click', () => {
      activeStandingsFilter = btn.getAttribute('data-standings-tab') || 'AFC';
      renderLiveFootballHubView(callbacks);
    });
  });
  container.querySelectorAll('[data-st-fav], [data-fav-ab]').forEach((btn) => {
    btn.addEventListener('click', () => {
      toggleFavoriteTeam(
        btn.getAttribute('data-st-fav-lg') || btn.getAttribute('data-fav-lg') || 'nfl',
        btn.getAttribute('data-st-fav') || btn.getAttribute('data-fav-ab') || ''
      );
      renderRedZoneScoreboardTicker(callbacks);
      renderLiveFootballHubView(callbacks);
    });
  });
  container.querySelectorAll('[data-st-sched], [data-open-sched-ab]').forEach((el) => {
    el.addEventListener('click', () => {
      try {
        if (el.hasAttribute('data-st-sched')) {
          openTeamSeasonScheduleModal(
            JSON.parse(el.getAttribute('data-st-sched') || '{}'),
            callbacks.openModal
          );
        } else {
          openTeamSeasonScheduleModal(
            {
              league: el.getAttribute('data-open-sched-lg') || 'nfl',
              teamId: el.getAttribute('data-open-sched-id') || '',
              abbrev: el.getAttribute('data-open-sched-ab') || '',
              teamName: el.getAttribute('data-open-sched-nm') || '',
            },
            callbacks.openModal
          );
        }
      } catch {
        // ignore
      }
    });
  });
}

// --- Photographic Ad-Free NFL & College Breaking News Wire ---
function renderPhotographicNewsWireHtml() {
  if (!footballNewsData || footballNewsData.length === 0) {
    return `<div class="panel-card"><div class="empty-state">Loading live NFL &amp; NCAA headlines...</div></div>`;
  }
  return `
    <div class="photo-news-grid">
      ${footballNewsData
        .map((n) => {
          const bgStyle = n.imageUrl
            ? `background-image:linear-gradient(180deg, rgba(6,10,16,0.16) 0%, rgba(6,10,16,0.58) 54%, rgba(5,9,14,0.95) 100%), url('${esc(n.imageUrl)}');`
            : `background-image:linear-gradient(180deg, rgba(6,10,16,0.25) 0%, rgba(5,9,14,0.94) 100%), url('/images/stadium-hero.jpg');`;
          return `
            <a class="photo-news-card" href="${esc(n.articleUrl || '#')}" target="_blank" rel="noopener noreferrer" style="${bgStyle}">
              <span class="apple-league-pill">${esc(n.league)}</span>
              <h3 class="photo-news-headline">${esc(n.headline)}</h3>
              ${n.description ? `<p class="photo-news-desc">${esc(n.description)}</p>` : ''}
            </a>
          `;
        })
        .join('')}
    </div>
  `;
}

// --- Full Apple Sports / ESPN-Killer Game Center Modal ---
export async function openGameCenterModal(gameItem, callbacks = {}) {
  if (typeof callbacks.openModal !== 'function') return;
  const body = callbacks.openModal(
    `${gameItem.awayName} vs ${gameItem.homeName}`,
    `${gameItem.league === 'nfl' ? 'NFL' : 'NCAA'} Game Center • ${gameItem.statusDetail || 'Matchup'}`
  );
  if (!body) return;

  body.innerHTML = `
    <div class="photo-hero-card photo-hero-card--stadium" style="min-height:132px;">
      <div class="photo-hero-inner" style="width:100%;justify-content:space-between;align-items:center;">
        <div style="display:flex;align-items:center;gap:10px;cursor:pointer;" id="gc-away-sched-trigger" title="View ${esc(
          gameItem.awayName
        )} Season Schedule &amp; TV">
          ${gameItem.awayLogo ? `<img src="${esc(gameItem.awayLogo)}" alt="" width="44" height="44" style="object-fit:contain;" />` : ''}
          <div>
            <div class="photo-hero-kicker">${esc(gameItem.awayRecord || 'AWAY')} • SCHED ▸</div>
            <div style="font-family:var(--font-display);font-size:2rem;font-weight:800;color:#fff;">${esc(gameItem.awayAbbrev)} ${gameItem.awayScore}</div>
          </div>
        </div>
        <div style="text-align:center;">
          <span class="apple-rz-badge" style="${gameItem.isRedZone ? '' : 'background:rgba(252,201,52,0.2);color:#fcc934;'}">${esc(gameItem.isRedZone ? 'RED ZONE' : gameItem.statusDetail || 'GAMEDAY')}</span>
        </div>
        <div style="display:flex;align-items:center;gap:10px;cursor:pointer;" id="gc-home-sched-trigger" title="View ${esc(
          gameItem.homeName
        )} Season Schedule &amp; TV">
          <div style="text-align:right;">
            <div class="photo-hero-kicker">◂ SCHED • ${esc(gameItem.homeRecord || 'HOME')}</div>
            <div style="font-family:var(--font-display);font-size:2rem;font-weight:800;color:#fff;">${gameItem.homeScore} ${esc(gameItem.homeAbbrev)}</div>
          </div>
          ${gameItem.homeLogo ? `<img src="${esc(gameItem.homeLogo)}" alt="" width="44" height="44" style="object-fit:contain;" />` : ''}
        </div>
      </div>
    </div>

    <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;margin:8px 0;">
      <div class="telemetry-tabs-bar" id="gc-subtabs" style="width:auto;min-width:290px;">
        <button type="button" class="telemetry-tab-btn active" data-gc-pane="overview">Overview</button>
        <button type="button" class="telemetry-tab-btn" data-gc-pane="injuries">Injuries &amp; 3-Deep</button>
        <button type="button" class="telemetry-tab-btn" data-gc-pane="fantasy">Fantasy FPTS</button>
      </div>
      <div style="display:flex;gap:6px;flex-wrap:wrap;">
        <button type="button" id="btn-gc-weather" class="photo-glass-btn">Kickoff Weather</button>
        <button type="button" id="btn-gc-mirror-now" class="photo-glass-btn photo-glass-btn--gold">Mirror Live Drive on Turf</button>
      </div>
    </div>
    <div id="gc-live-details"><div class="panel-caption">Loading box score, injuries, 3-deep lineups &amp; fantasy leaders...</div></div>
  `;

  body.querySelector('#gc-away-sched-trigger')?.addEventListener('click', () => {
    openTeamSeasonScheduleModal(
      {
        league: gameItem.league,
        teamId: gameItem.awayTeamId,
        abbrev: gameItem.awayAbbrev,
        teamName: gameItem.awayName,
      },
      callbacks.openModal
    );
  });
  body.querySelector('#gc-home-sched-trigger')?.addEventListener('click', () => {
    openTeamSeasonScheduleModal(
      {
        league: gameItem.league,
        teamId: gameItem.homeTeamId,
        abbrev: gameItem.homeAbbrev,
        teamName: gameItem.homeName,
      },
      callbacks.openModal
    );
  });
  body.querySelector('#btn-gc-weather')?.addEventListener('click', () => {
    const q =
      [gameItem.venueCity, gameItem.venueState].filter(Boolean).join(', ') ||
      gameItem.venue ||
      gameItem.homeName;
    openKickoffWeatherForecastModal(
      {
        query: q,
        venueName: gameItem.venue || '',
        kickoffIso: gameItem.kickoffIso || '',
        indoorDome: Boolean(gameItem.venueIndoor),
        matchupLabel: `${gameItem.awayAbbrev} @ ${gameItem.homeAbbrev}`,
      },
      callbacks.openModal
    );
  });
  body.querySelector('#btn-gc-mirror-now')?.addEventListener('click', () => {
    if (typeof callbacks.onMirrorLiveGame === 'function') {
      callbacks.onMirrorLiveGame(gameItem);
    }
  });

  const wireDossierClicks = (rootEl) => {
    rootEl.querySelectorAll('[data-ath-dossier]').forEach((el) => {
      el.addEventListener('click', () => {
        try {
          openLiveAthleteDossierModal(
            JSON.parse(el.getAttribute('data-ath-dossier') || '{}'),
            callbacks.openModal
          );
        } catch {
          // ignore
        }
      });
    });
  };

  try {
    const r = await fetch(
      `/api/football-hub/game?league=${encodeURIComponent(gameItem.league)}&eventId=${encodeURIComponent(gameItem.eventId)}`
    );
    if (!r.ok) throw new Error('Summary unavailable');
    const sum = await r.json();
    const detailsEl = body.querySelector('#gc-live-details');
    if (!detailsEl) return;

    const awayWp = Math.max(1, Math.min(99, 100 - Number(sum.winProbHomePct || 50)));
    const homeWp = Math.round((100 - awayWp) * 10) / 10;

    let activeGcPane = 'overview';
    const renderGcPane = () => {
      body.querySelectorAll('[data-gc-pane]').forEach((b) => {
        b.classList.toggle('active', b.getAttribute('data-gc-pane') === activeGcPane);
      });
      if (activeGcPane === 'injuries') {
        detailsEl.innerHTML = renderGameCenterInjuriesAndDepthHtml(sum, gameItem);
        wireDossierClicks(detailsEl);
        return;
      }
      if (activeGcPane === 'fantasy') {
        detailsEl.innerHTML = renderGameCenterFantasyBoxHtml(sum, gameItem);
        wireDossierClicks(detailsEl);
        detailsEl.querySelectorAll('[data-gc-fpts-pin]').forEach((pinBtn) => {
          pinBtn.addEventListener('click', () => {
            try {
              toggleFantasyStarter(JSON.parse(pinBtn.getAttribute('data-gc-fpts-pin') || '{}'));
              renderGcPane();
            } catch {
              // ignore
            }
          });
        });
        return;
      }

      detailsEl.innerHTML = `
        <div class="gc-section-box">
          <div style="display:flex;justify-content:space-between;font-size:0.76rem;font-weight:800;margin-bottom:5px;">
            <span>${esc(gameItem.awayAbbrev)} WIN PROB ${awayWp.toFixed(1)}%</span>
            <span>${homeWp.toFixed(1)}% ${esc(gameItem.homeAbbrev)}</span>
          </div>
          <div style="display:flex;height:9px;border-radius:99px;overflow:hidden;background:rgba(255,255,255,0.1);">
            <div style="width:${awayWp}%;background:${esc(gameItem.awayColorHex || '#C44D21')};"></div>
            <div style="width:${homeWp}%;background:${esc(gameItem.homeColorHex || '#1B5E3A')};"></div>
          </div>
        </div>

        ${
          Array.isArray(sum.leaders) && sum.leaders.length > 0
            ? `<div class="gc-section-box">
                <div class="pro-command-kicker">HEADSHOT STAT LEADERS (TAP PLAYER FOR SEASON DOSSIER)</div>
                <div class="gc-leaders-grid">
                  ${sum.leaders
                    .slice(0, 6)
                    .map(
                      (l) => `
                    <div class="performer-mini-card" style="cursor:pointer;" data-ath-dossier='${esc(
                      JSON.stringify({
                        athleteId: l.athleteId || '',
                        name: l.name,
                        teamAbbrev: l.teamAbbrev,
                        league: l.league || gameItem.league,
                      })
                    )}' title="View Live Season Stats &amp; Game Log">
                      ${buildHeadshotAvatarHtml(l.name, l.headshot, '#FCC934', 38, l.jersey ? `#${l.jersey}` : '')}
                      <div class="performer-mini-copy">
                        <div class="performer-mini-top">
                          <span class="performer-mvp-pill">${esc(l.teamAbbrev)}</span>
                          <span class="performer-mini-name">${esc(l.name)}</span>
                        </div>
                        <span class="performer-mini-stats">${esc(l.statLine)}</span>
                      </div>
                    </div>`
                    )
                    .join('')}
                </div>
              </div>`
            : ''
        }

        ${
          Array.isArray(sum.teamStats) && sum.teamStats.length > 0
            ? `<div class="gc-section-box">
                <div class="pro-command-kicker">TEAM STAT COMPARISON</div>
                <div style="display:flex;flex-direction:column;gap:8px;">
                  ${sum.teamStats
                    .map((st) => {
                      const aNum = parseFloat(String(st.awayValue).replace(/[^0-9.]/g, '')) || 0;
                      const hNum = parseFloat(String(st.homeValue).replace(/[^0-9.]/g, '')) || 0;
                      const tot = aNum + hNum || 1;
                      const aPct = Math.max(12, Math.min(88, Math.round((aNum / tot) * 100)));
                      return `
                        <div>
                          <div style="display:flex;justify-content:space-between;font-size:0.78rem;font-weight:700;margin-bottom:3px;">
                            <span style="font-family:var(--font-mono);">${esc(st.awayValue)}</span>
                            <span style="opacity:0.72;text-transform:uppercase;font-size:0.7rem;letter-spacing:0.08em;">${esc(st.label)}</span>
                            <span style="font-family:var(--font-mono);">${esc(st.homeValue)}</span>
                          </div>
                          <div style="display:flex;height:6px;border-radius:99px;overflow:hidden;background:rgba(255,255,255,0.08);gap:2px;">
                            <div style="width:${aPct}%;background:${esc(gameItem.awayColorHex || '#C44D21')};border-radius:99px;"></div>
                            <div style="flex:1;background:${esc(gameItem.homeColorHex || '#1B5E3A')};border-radius:99px;"></div>
                          </div>
                        </div>`;
                    })
                    .join('')}
                </div>
              </div>`
            : ''
        }

        ${renderGameMomentumSparklineSvg(gameItem, sum.scoringPlays)}

        ${
          Array.isArray(sum.scoringPlays) && sum.scoringPlays.length > 0
            ? `<div class="gc-section-box">
                <div class="pro-command-kicker">SCORING SUMMARY (${sum.scoringPlays.length})</div>
                <div style="display:flex;flex-direction:column;gap:6px;">
                  ${sum.scoringPlays
                    .map(
                      (sp) => `
                    <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;padding:8px 10px;border-radius:12px;background:rgba(255,255,255,0.04);">
                      <div style="display:flex;align-items:center;gap:8px;">
                        ${sp.teamLogo ? `<img src="${esc(sp.teamLogo)}" alt="" width="22" height="22" />` : ''}
                        <div>
                          <div style="font-size:0.7rem;font-weight:800;color:#fcc934;">Q${sp.period} • ${esc(sp.clock)} • ${esc(sp.type)}</div>
                          <div style="font-size:0.8rem;">${esc(sp.text)}</div>
                        </div>
                      </div>
                      <strong style="font-family:var(--font-display);font-size:1.05rem;white-space:nowrap;">${sp.awayScore}–${sp.homeScore}</strong>
                    </div>`
                    )
                    .join('')}
                </div>
              </div>`
            : ''
        }
      `;
    };

    body.querySelectorAll('[data-gc-pane]').forEach((b) => {
      b.addEventListener('click', () => {
        activeGcPane = b.getAttribute('data-gc-pane') || 'overview';
        renderGcPane();
      });
    });

    renderGcPane();
  } catch {
    const detailsEl = body.querySelector('#gc-live-details');
    if (detailsEl && gameItem.lastPlayText) {
      detailsEl.innerHTML = `<div class="gc-section-box"><div class="pro-command-kicker">LATEST SNAP</div><div>${esc(gameItem.lastPlayText)}</div></div>`;
    }
  }
}

// --- Interactive Family "Bleacher Pick'em" Modal & Live Leaderboard ---
export function gradeFamilyPickemEntries(picks = [], game = {}) {
  const totalPts = Number(game.awayScore || 0) + Number(game.homeScore || 0);
  const leaderSide =
    game.awayScore > game.homeScore
      ? 'away'
      : game.homeScore > game.awayScore
        ? 'home'
        : '';
  const topStar = computeLiveTopPerformers(game)?.[0]?.tag || '';

  return [...picks]
    .map((p) => {
      let score = 0;
      if (leaderSide && p.winnerSide === leaderSide) score += 1;
      if (totalPts > 0 && Number.isFinite(Number(p.totalLine))) {
        const hitOver = totalPts > Number(p.totalLine);
        if ((p.totalChoice === 'over' && hitOver) || (p.totalChoice === 'under' && !hitOver)) {
          score += 1;
        }
      }
      if (
        p.mvpPick &&
        topStar &&
        topStar.toLowerCase().includes(String(p.mvpPick).toLowerCase())
      ) {
        score += 1;
      }
      return { ...p, points: score };
    })
    .sort((a, b) => b.points - a.points || a.updatedAt - b.updatedAt);
}

export async function openFamilyBleacherPickemModal(roomCode, game, openModalFn, candidatePlayers = []) {
  if (!roomCode) return;
  const body = openModalFn(
    'Family Bleacher Pick-em',
    `Room ${roomCode} • Bragging-Rights Predictions (No Gambling)`
  );
  if (!body) return;

  let currentPicks = [];
  try {
    const r = await fetch(`/api/bleacher-cast?room=${encodeURIComponent(roomCode)}`);
    if (r.ok) {
      const d = await r.json();
      if (Array.isArray(d.picks)) currentPicks = d.picks;
    }
  } catch {
    // ignore
  }

  const savedFan = localStorage.getItem(PICKEM_FAN_KEY) || '';
  const curTotal = Number(game.awayScore || 0) + Number(game.homeScore || 0);
  const smartLine = curTotal > 24 ? Math.floor(curTotal + 13) + 0.5 : 34.5;
  let selWinner = 'away';
  let selTotal = 'over';
  let selMvp = candidatePlayers[0] || game.awayName;

  const renderModal = () => {
    const graded = gradeFamilyPickemEntries(currentPicks, game);
    body.innerHTML = `
      <div class="photo-hero-card photo-hero-card--pylon" style="min-height:112px;">
        <div class="photo-hero-inner">
          <div>
            <span class="photo-hero-kicker">BLEACHER CAST • ROOM ${esc(roomCode)}</span>
            <h3 class="photo-hero-title">Family Gameday Pick'em</h3>
          </div>
        </div>
      </div>

      <div class="gc-section-box">
        <div class="pro-command-kicker">LOCK IN YOUR 3 PICKS</div>
        <input id="inp-pickem-fan" type="text" maxlength="22" placeholder="Your Name (e.g. Grandpa Joe, Mom)" value="${esc(savedFan)}" style="width:100%;margin-bottom:10px;" />

        <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-bottom:10px;">
          <button type="button" class="photo-glass-btn ${selWinner === 'away' ? 'photo-glass-btn--gold' : ''}" data-pk-win="away">
            Winner: ${esc(game.awayName)}
          </button>
          <button type="button" class="photo-glass-btn ${selWinner === 'home' ? 'photo-glass-btn--gold' : ''}" data-pk-win="home">
            Winner: ${esc(game.homeName)}
          </button>
        </div>

        <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-bottom:10px;">
          <button type="button" class="photo-glass-btn ${selTotal === 'over' ? 'photo-glass-btn--gold' : ''}" data-pk-tot="over">
            Over ${smartLine} Pts
          </button>
          <button type="button" class="photo-glass-btn ${selTotal === 'under' ? 'photo-glass-btn--gold' : ''}" data-pk-tot="under">
            Under ${smartLine} Pts
          </button>
        </div>

        <input id="inp-pickem-mvp" type="text" maxlength="34" placeholder="MVP Pick (e.g. #12 Leo)" value="${esc(selMvp)}" style="width:100%;margin-bottom:10px;" />

        <button type="button" id="btn-submit-pickem" class="primary-btn" style="width:100%;">Lock In Family Picks</button>
      </div>

      <div class="gc-section-box">
        <div class="pro-command-kicker">FAMILY CROWN LEADERBOARD (${graded.length})</div>
        ${
          graded.length === 0
            ? `<div class="panel-caption">Be the first in the bleachers to lock in picks!</div>`
            : `<div style="display:flex;flex-direction:column;gap:6px;">
                ${graded
                  .map(
                    (p, idx) => `
                  <div class="standings-row ${idx === 0 ? 'is-playoff-cut' : ''}">
                    <span class="standings-seed">${idx === 0 ? '#1' : `#${idx + 1}`}</span>
                    <div class="standings-team-col">
                      <strong>${esc(p.fanName)}</strong>
                      <span>${esc(p.winnerSide === 'home' ? game.homeName : game.awayName)} • ${esc(String(p.totalChoice).toUpperCase())} ${p.totalLine}${p.mvpPick ? ` • MVP ${esc(p.mvpPick)}` : ''}</span>
                    </div>
                    <strong style="font-family:var(--font-display);font-size:1.15rem;color:#fcc934;">${p.points}/3 PTS</strong>
                  </div>`
                  )
                  .join('')}
              </div>`
        }
      </div>
    `;

    body.querySelectorAll('[data-pk-win]').forEach((b) => {
      b.addEventListener('click', () => {
        selWinner = b.getAttribute('data-pk-win');
        renderModal();
      });
    });
    body.querySelectorAll('[data-pk-tot]').forEach((b) => {
      b.addEventListener('click', () => {
        selTotal = b.getAttribute('data-pk-tot');
        renderModal();
      });
    });
    body.querySelector('#btn-submit-pickem')?.addEventListener('click', async () => {
      const fanName = body.querySelector('#inp-pickem-fan')?.value?.trim() || '';
      selMvp = body.querySelector('#inp-pickem-mvp')?.value?.trim() || '';
      if (!fanName) return;
      try {
        localStorage.setItem(PICKEM_FAN_KEY, fanName);
      } catch {
        // ignore
      }
      const resp = await fetch('/api/bleacher-cast/pick', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          roomCode,
          fanName,
          winnerSide: selWinner,
          totalChoice: selTotal,
          totalLine: smartLine,
          mvpPick: selMvp,
        }),
      });
      if (resp.ok) {
        const d = await resp.json();
        if (Array.isArray(d.picks)) currentPicks = d.picks;
        renderModal();
      }
    });
  };

  renderModal();
}

export function initWave7LiveHub(callbacks = {}) {
  document.querySelectorAll('[data-live-hub-sec]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      activeHubSection = btn.getAttribute('data-live-hub-sec') || 'scores';
      renderLiveFootballHubView(callbacks);
      if (activeHubSection === 'fantasy') {
        await refreshFantasySlatePlayers(true);
        if (activeHubSection === 'fantasy') renderLiveFootballHubView(callbacks);
      } else if (
        (activeHubSection === 'playoffs' || activeHubSection === 'standings') &&
        (!nflStandingsData.length || !cfbRankingsData?.ranks?.length)
      ) {
        lastHubFetchAt = 0;
        await refreshLiveFootballHubData(callbacks);
      }
    });
  });

  document.getElementById('btn-live-hub-alerts')?.addEventListener('click', () => {
    toggleMyTeamAlertsEnabled();
    renderLiveFootballHubView(callbacks);
  });

  document.getElementById('btn-live-hub-refresh')?.addEventListener('click', () => {
    lastHubFetchAt = 0;
    refreshLiveFootballHubData(callbacks);
  });

  refreshLiveFootballHubData(callbacks);
  if (hubRefreshTimer) clearInterval(hubRefreshTimer);
  hubRefreshTimer = setInterval(() => refreshLiveFootballHubData(callbacks), 35000);
}

