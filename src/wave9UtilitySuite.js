// Wave 9 Practical Sideline & Pro Gameday Utility Suite (v4.5.0)
// 100% Real Live Feeds (ESPN / Open-Meteo) or User-Entered Records — Zero Artificial Fallback Numbers.

const SCOUT_NOTES_KEY = 'sideline_opponent_scout_v1';
const INJURY_LOG_KEY = 'sideline_youth_injury_log_v1';
const EMERGENCY_CARDS_KEY = 'sideline_emergency_contacts_v1';
const GEAR_VAULT_KEY = 'sideline_team_gear_vault_v1';
const LAST_WEATHER_QUERY_KEY = 'sideline_last_wx_query_v1';

const CDC_SYMPTOM_ITEMS = [
  'Headache / Head Pressure',
  'Dizziness or Balance Trouble',
  'Nausea',
  'Sensitivity to Light / Noise',
  'Confusion / Slowed Recall',
  'Lower-Body / Joint Sprain',
];

function esc(val) {
  return String(val ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function readLocalJson(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return fallback;
    const parsed = JSON.parse(raw);
    return parsed ?? fallback;
  } catch {
    return fallback;
  }
}

function writeLocalJson(key, value) {
  try {
    localStorage.setItem(key, JSON.stringify(value));
  } catch {
    // ignore storage quota errors
  }
}

function formatDateTimeShort(iso) {
  if (!iso) return 'TBD';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return String(iso);
  return d.toLocaleString([], {
    weekday: 'short',
    month: 'short',
    day: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  });
}

function formatHourShort(iso) {
  if (!iso) return '';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return String(iso).slice(11, 16);
  return d.toLocaleTimeString([], { hour: 'numeric' });
}

function downloadBlobFile(content, mimeType, filename) {
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1500);
}

// ============================================================================
// 1. FULL TEAM SEASON SCHEDULE & "WHERE TO WATCH" TV GUIDE + SINGLE-GAME .ICS
// ============================================================================

export function exportSingleMatchupIcs(teamName, gameRow) {
  if (!gameRow?.dateIso) return false;
  const start = new Date(gameRow.dateIso);
  if (Number.isNaN(start.getTime())) return false;
  const end = new Date(start.getTime() + 3 * 3600 * 1000);
  const toIcsUtc = (dt) => dt.toISOString().replace(/[-:]/g, '').replace(/\.\d{3}Z$/, 'Z');
  const escIcs = (s) =>
    String(s || '')
      .replace(/\\/g, '\\\\')
      .replace(/;/g, '\\;')
      .replace(/,/g, '\\,')
      .replace(/\r?\n/g, '\\n');

  const summary = `${teamName} ${gameRow.atVs || 'vs'} ${gameRow.opponentName || gameRow.opponentAbbrev}${
    gameRow.broadcast ? ` (${gameRow.broadcast})` : ''
  }`;
  const loc = [gameRow.venueName, gameRow.venueCity, gameRow.venueState].filter(Boolean).join(', ');
  const desc = [
    gameRow.weekText ? `Week: ${gameRow.weekText}` : '',
    gameRow.broadcast ? `TV / Stream: ${gameRow.broadcast}` : '',
    loc ? `Stadium: ${loc}` : '',
    'Added manually via Sideline Family Football',
  ]
    .filter(Boolean)
    .join('\n');

  const uid = `sideline-single-${gameRow.eventId || start.getTime()}@sidelinefamily.com`;
  const lines = [
    'BEGIN:VCALENDAR',
    'VERSION:2.0',
    'PRODID:-//Sideline Family Football//Single Game Manual Export//EN',
    'CALSCALE:GREGORIAN',
    'METHOD:PUBLISH',
    'BEGIN:VEVENT',
    `UID:${uid}`,
    `DTSTAMP:${toIcsUtc(new Date())}`,
    `DTSTART:${toIcsUtc(start)}`,
    `DTEND:${toIcsUtc(end)}`,
    `SUMMARY:${escIcs(summary)}`,
    loc ? `LOCATION:${escIcs(loc)}` : '',
    `DESCRIPTION:${escIcs(desc)}`,
    'BEGIN:VALARM',
    'TRIGGER:-PT30M',
    'ACTION:DISPLAY',
    `DESCRIPTION:${escIcs(summary)} Kickoff in 30 minutes`,
    'END:VALARM',
    'END:VEVENT',
    'END:VCALENDAR',
  ].filter(Boolean);

  const safeSlug = `${teamName}-${gameRow.opponentAbbrev || 'game'}`
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-|-$/g, '');
  downloadBlobFile(lines.join('\r\n'), 'text/calendar;charset=utf-8', `${safeSlug || 'football-game'}.ics`);
  return true;
}

async function fetchTeamScheduleWithFallback(league, teamId, abbrev) {
  const qs = new URLSearchParams({ league: league || 'nfl' });
  if (teamId) qs.set('teamId', String(teamId));
  if (abbrev) qs.set('abbrev', String(abbrev));
  try {
    const r = await fetch(`/api/football-hub/team-schedule?${qs.toString()}`);
    if (r.ok) return await r.json();
  } catch {
    // direct browser ESPN fallback below
  }
  const key = teamId || String(abbrev || '').toLowerCase();
  if (!key) throw new Error('Missing team identifier');
  const r2 = await fetch(
    `https://site.api.espn.com/apis/site/v2/sports/football/${encodeURIComponent(league || 'nfl')}/teams/${encodeURIComponent(key)}/schedule`
  );
  if (!r2.ok) throw new Error('Schedule feed unavailable');
  const json = await r2.json();
  const tm = json?.team || {};
  const myId = String(tm.id || key);
  const myAbbr = String(tm.abbreviation || abbrev || '').toUpperCase();
  const extractScore = (sc) =>
    sc == null ? '' : typeof sc === 'object' ? String(sc.displayValue ?? sc.value ?? '') : String(sc);

  const games = (json?.events || []).map((ev) => {
    const comp = ev?.competitions?.[0] || {};
    const comps = comp.competitors || [];
    const me =
      comps.find((c) => String(c?.team?.id || '') === myId) ||
      comps.find((c) => String(c?.team?.abbreviation || '').toUpperCase() === myAbbr) ||
      comps[0] ||
      {};
    const opp = comps.find((c) => c !== me) || comps[1] || {};
    const oppTeam = opp.team || {};
    const stType = comp?.status?.type || ev?.status?.type || {};
    const state = String(stType.state || 'pre');
    const completed = Boolean(stType.completed) || state === 'post';
    const myScore = extractScore(me.score);
    const oppScore = extractScore(opp.score);
    let result = '';
    if (completed) {
      if (me.winner === true) result = 'W';
      else if (opp.winner === true) result = 'L';
    }
    const bc =
      comp?.broadcasts?.[0]?.names?.[0] ||
      comp?.geoBroadcasts?.[0]?.media?.shortName ||
      '';
    return {
      eventId: String(ev.id || ''),
      dateIso: String(ev.date || ''),
      weekText: String(ev?.week?.text || ev?.seasonType?.name || ''),
      isHome: me.homeAway === 'home',
      atVs: me.homeAway === 'home' ? 'vs' : '@',
      opponentId: String(oppTeam.id || ''),
      opponentName: String(oppTeam.displayName || oppTeam.shortDisplayName || 'TBD'),
      opponentAbbrev: String(oppTeam.abbreviation || ''),
      opponentLogo: String(oppTeam?.logos?.[0]?.href || oppTeam?.logo || ''),
      opponentRank: Number(opp?.curatedRank?.current || 99) <= 25 ? Number(opp.curatedRank.current) : 0,
      venueName: String(comp?.venue?.fullName || ''),
      venueCity: String(comp?.venue?.address?.city || ''),
      venueState: String(comp?.venue?.address?.state || ''),
      venueIndoor: Boolean(comp?.venue?.indoor),
      broadcast: String(bc),
      state,
      completed,
      statusDetail: String(stType.shortDetail || ''),
      myScore,
      oppScore,
      result,
    };
  });

  return {
    ok: true,
    league,
    teamId: myId,
    teamName: String(tm.displayName || myAbbr),
    teamAbbrev: myAbbr,
    teamLogo: String(tm?.logos?.[0]?.href || tm?.logo || ''),
    recordSummary: String(tm.recordSummary || ''),
    standingSummary: String(tm.standingSummary || ''),
    seasonLabel: String(json?.season?.displayName || ''),
    games,
  };
}

export async function openTeamSeasonScheduleModal(opts = {}, openModal) {
  if (typeof openModal !== 'function') return;
  const league = opts.league || 'nfl';
  const titleLabel = opts.teamName || opts.abbrev || 'Team Schedule';
  const body = openModal(
    `${titleLabel} — Season Schedule & TV Guide`,
    `${league === 'nfl' ? 'NFL' : 'NCAA Football'} • Full Results, Kickoffs & Broadcast Networks`
  );
  if (!body) return;

  body.innerHTML = `<div class="panel-caption">Loading live ${esc(titleLabel)} season schedule &amp; TV broadcast listings...</div>`;

  try {
    const data = await fetchTeamScheduleWithFallback(league, opts.teamId || '', opts.abbrev || '');
    const games = Array.isArray(data.games) ? data.games : [];

    body.innerHTML = `
      <div class="photo-hero-card photo-hero-card--stadium" style="min-height:112px;">
        <div class="photo-hero-inner" style="width:100%;justify-content:space-between;align-items:center;">
          <div style="display:flex;align-items:center;gap:12px;">
            ${data.teamLogo ? `<img src="${esc(data.teamLogo)}" alt="" width="46" height="46" style="object-fit:contain;" />` : ''}
            <div>
              <span class="photo-hero-kicker">${esc(
                [data.recordSummary, data.standingSummary, data.seasonLabel].filter(Boolean).join(' • ') ||
                  (league === 'nfl' ? 'NFL FRANCHISE' : 'NCAA PROGRAM')
              )}</span>
              <h3 class="photo-hero-title" style="font-size:1.35rem;">${esc(data.teamName)}</h3>
            </div>
          </div>
          <span class="apple-league-pill">${games.length} GAMES</span>
        </div>
      </div>

      ${
        games.length === 0
          ? `<div class="empty-state">No published schedule rows returned by ESPN for this program yet.</div>`
          : `<div style="display:flex;flex-direction:column;gap:8px;">
              ${games
                .map((g, idx) => {
                  const resColor =
                    g.result === 'W' ? '#50E39A' : g.result === 'L' ? '#FF5C6C' : '#FCC934';
                  const scoreBadge = g.completed
                    ? `<strong style="font-family:var(--font-mono);color:${resColor};font-size:0.92rem;">${esc(
                        g.result ? `${g.result} ` : ''
                      )}${esc(g.myScore)}-${esc(g.oppScore)}</strong>`
                    : g.state === 'in'
                      ? `<span class="apple-rz-badge">LIVE ${esc(g.myScore)}-${esc(g.oppScore)}</span>`
                      : `<span style="font-size:0.78rem;font-weight:700;color:#fcc934;">${esc(
                          formatDateTimeShort(g.dateIso)
                        )}</span>`;
                  const locTxt = [g.venueName, g.venueCity, g.venueState].filter(Boolean).join(' • ');
                  return `
                    <div class="standings-row" style="flex-wrap:wrap;gap:8px;justify-content:space-between;">
                      <div style="display:flex;align-items:center;gap:9px;min-width:210px;flex:1;">
                        <span class="standings-seed" style="min-width:52px;font-size:0.72rem;">${esc(
                          g.weekText || `G${idx + 1}`
                        )}</span>
                        ${
                          g.opponentLogo
                            ? `<img src="${esc(g.opponentLogo)}" alt="" class="apple-team-logo" loading="lazy" />`
                            : ''
                        }
                        <div class="standings-team-col">
                          <strong>${esc(g.atVs)} ${g.opponentRank > 0 ? `#${g.opponentRank} ` : ''}${esc(
                            g.opponentName
                          )}</strong>
                          <span>${esc(locTxt || g.statusDetail || '')}${
                            g.venueIndoor ? ' • DOME' : ''
                          }</span>
                        </div>
                      </div>

                      <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;">
                        ${g.broadcast ? `<span class="apple-tv-pill">${esc(g.broadcast)}</span>` : ''}
                        ${scoreBadge}
                        ${
                          !g.completed
                            ? `<button type="button" class="photo-glass-btn" style="padding:4px 9px;font-size:0.72rem;" data-sched-wx="${idx}" title="Kickoff Weather Forecast">Weather</button>
                               <button type="button" class="photo-glass-btn photo-glass-btn--gold" style="padding:4px 9px;font-size:0.72rem;" data-sched-ics="${idx}" title="Export only this single game to Calendar (.ics)">+ .ics</button>`
                            : ''
                        }
                      </div>
                    </div>
                  `;
                })
                .join('')}
            </div>`
      }
    `;

    body.querySelectorAll('[data-sched-ics]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const g = games[Number(btn.getAttribute('data-sched-ics'))];
        if (g) exportSingleMatchupIcs(data.teamName || titleLabel, g);
      });
    });

    body.querySelectorAll('[data-sched-wx]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const g = games[Number(btn.getAttribute('data-sched-wx'))];
        if (!g) return;
        const q = [g.venueCity, g.venueState].filter(Boolean).join(', ') || g.venueName;
        openKickoffWeatherForecastModal(
          {
            query: q,
            venueName: g.venueName,
            kickoffIso: g.dateIso,
            indoorDome: g.venueIndoor,
            matchupLabel: `${data.teamAbbrev || titleLabel} ${g.atVs} ${g.opponentAbbrev || g.opponentName}`,
          },
          openModal
        );
      });
    });
  } catch (err) {
    body.innerHTML = `<div class="empty-state">Unable to load live team schedule right now (${esc(
      err instanceof Error ? err.message : 'Network error'
    )}).</div>`;
  }
}

// ============================================================================
// 2. LIVE NFL & NCAA ATHLETE SEASON STAT DOSSIER + GAME LOG
// ============================================================================

export async function openLiveAthleteDossierModal(opts = {}, openModal) {
  if (typeof openModal !== 'function') return;
  const league = opts.league || 'nfl';
  const cleanId = String(opts.athleteId || '').replace(/[^0-9]/g, '');
  const playerName = String(opts.name || 'Athlete').trim();
  const teamAbbrev = String(opts.teamAbbrev || '').trim();

  const body = openModal(
    playerName,
    `${league === 'nfl' ? 'NFL' : 'NCAA'} Live Season Stat Dossier & Game Log`
  );
  if (!body) return;

  body.innerHTML = `<div class="panel-caption">Loading live ESPN season stats &amp; game log for ${esc(playerName)}...</div>`;

  try {
    const qs = new URLSearchParams({ league });
    if (cleanId) qs.set('athleteId', cleanId);
    if (playerName) qs.set('name', playerName);
    if (teamAbbrev) qs.set('teamAbbrev', teamAbbrev);

    const r = await fetch(`/api/football-hub/athlete-dossier?${qs.toString()}`);
    if (!r.ok) {
      const errJson = await r.json().catch(() => ({}));
      throw new Error(errJson.error || 'Athlete profile unavailable');
    }
    const d = await r.json();
    const bioMeta = [
      d.jersey ? `#${d.jersey}` : '',
      d.position,
      d.teamName || d.teamAbbrev,
      d.displayHeight,
      d.displayWeight,
      d.experience,
    ]
      .filter(Boolean)
      .join(' • ');

    const subBio = [d.college ? `College: ${d.college}` : '', d.draft ? `Draft: ${d.draft}` : '']
      .filter(Boolean)
      .join('  |  ');

    body.innerHTML = `
      <div class="photo-hero-card photo-hero-card--helmet" style="min-height:126px;">
        <div class="photo-hero-inner" style="width:100%;justify-content:space-between;align-items:center;gap:12px;">
          <div style="display:flex;align-items:center;gap:12px;">
            ${
              d.headshot
                ? `<img src="${esc(d.headshot)}" alt="${esc(d.name)}" width="62" height="62" style="border-radius:50%;object-fit:cover;background:rgba(0,0,0,0.45);border:2px solid #fcc934;" />`
                : ''
            }
            <div>
              <span class="photo-hero-kicker">${esc(bioMeta || 'VERIFIED ROSTER PROFILE')}</span>
              <h3 class="photo-hero-title" style="font-size:1.45rem;">${esc(d.name)}</h3>
              ${subBio ? `<div style="font-size:0.76rem;opacity:0.84;margin-top:2px;">${esc(subBio)}</div>` : ''}
            </div>
          </div>
          ${
            d.teamAbbrev
              ? `<button type="button" id="btn-dossier-team-sched" class="photo-glass-btn">${esc(
                  d.teamAbbrev
                )} Schedule</button>`
              : ''
          }
        </div>
      </div>

      ${
        d.injuryStatus
          ? `<div class="viewer-notice" style="border-color:#ff5c6c;">
              <div>
                <strong style="color:#ff8b97;">INJURY REPORT — ${esc(d.injuryStatus.toUpperCase())}:</strong>
                <span>${esc(d.injuryDetail || 'Listed on official team injury report.')}</span>
              </div>
            </div>`
          : ''
      }

      ${
        d.nextGame
          ? `<div class="gc-section-box" style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
              <div>
                <div class="pro-command-kicker">NEXT SCHEDULED MATCHUP</div>
                <strong>${esc(d.nextGame.shortName)}</strong>
                <span style="font-size:0.8rem;opacity:0.8;margin-left:8px;">${esc(
                  formatDateTimeShort(d.nextGame.dateIso)
                )}</span>
              </div>
              ${d.nextGame.broadcast ? `<span class="apple-tv-pill">${esc(d.nextGame.broadcast)}</span>` : ''}
            </div>`
          : ''
      }

      <div class="gc-section-box">
        <div class="pro-command-kicker">${esc(d.seasonCategoryTitle || 'CURRENT SEASON TOTALS')}</div>
        ${
          Array.isArray(d.seasonStats) && d.seasonStats.length > 0
            ? `<div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(88px,1fr));gap:8px;margin-top:8px;">
                ${d.seasonStats
                  .map(
                    (st) => `
                  <div style="background:rgba(255,255,255,0.05);border:1px solid rgba(255,255,255,0.1);border-radius:12px;padding:8px 10px;text-align:center;">
                    <div style="font-size:0.68rem;font-weight:800;letter-spacing:0.08em;color:#fcc934;">${esc(
                      st.label
                    )}</div>
                    <div style="font-family:var(--font-display);font-size:1.35rem;font-weight:800;color:#fff;margin-top:2px;">${esc(
                      st.value
                    )}</div>
                  </div>`
                  )
                  .join('')}
              </div>`
            : `<div class="panel-caption" style="margin-top:6px;">No recorded on-field season statistics published by ESPN for this athlete yet.</div>`
        }
      </div>

      <div class="gc-section-box">
        <div class="pro-command-kicker">RECENT GAME-BY-GAME LOG</div>
        ${
          Array.isArray(d.recentGames) && d.recentGames.length > 0
            ? `<div style="display:flex;flex-direction:column;gap:6px;margin-top:8px;">
                ${d.recentGames
                  .map(
                    (g) => `
                  <div class="standings-row" style="justify-content:space-between;flex-wrap:wrap;gap:6px;">
                    <div style="display:flex;align-items:center;gap:8px;">
                      ${
                        g.opponentLogo
                          ? `<img src="${esc(g.opponentLogo)}" alt="" width="22" height="22" style="object-fit:contain;" />`
                          : ''
                      }
                      <strong>${esc(g.atVs)} ${esc(g.opponentAbbrev)}</strong>
                      ${
                        g.gameResult || g.score
                          ? `<span style="font-family:var(--font-mono);font-size:0.78rem;color:${
                              g.gameResult === 'W' ? '#50E39A' : g.gameResult === 'L' ? '#FF5C6C' : '#ccc'
                            };">${esc([g.gameResult, g.score].filter(Boolean).join(' '))}</span>`
                          : ''
                      }
                    </div>
                    <span style="font-family:var(--font-mono);font-size:0.78rem;opacity:0.9;">${esc(
                      g.statLine || 'Played'
                    )}</span>
                  </div>`
                  )
                  .join('')}
              </div>`
            : `<div class="panel-caption" style="margin-top:6px;">No recent game-log splits published for this athlete yet.</div>`
        }
      </div>
    `;

    body.querySelector('#btn-dossier-team-sched')?.addEventListener('click', () => {
      openTeamSeasonScheduleModal(
        {
          league,
          teamId: d.teamId,
          abbrev: d.teamAbbrev,
          teamName: d.teamName || d.teamAbbrev,
        },
        openModal
      );
    });
  } catch (err) {
    body.innerHTML = `<div class="empty-state">${esc(
      err instanceof Error ? err.message : 'Unable to fetch live ESPN athlete profile.'
    )}</div>`;
  }
}

// ============================================================================
// 3. OFFICIAL .CSV SPREADSHEET EXPORTER (SINGLE GAME & FULL SEASON)
// ============================================================================

function csvCell(val) {
  const s = String(val ?? '');
  if (/[",\r\n]/.test(s)) {
    return `"${s.replace(/"/g, '""')}"`;
  }
  return s;
}

function aggregateAthletesFromGames(gamesList) {
  const map = new Map();
  const ensure = (tag, side, teamName) => {
    const key = `${teamName}::${tag}`;
    if (!map.has(key)) {
      map.set(key, {
        athlete: tag,
        team: teamName,
        side,
        gamesLogged: new Set(),
        snaps: 0,
        points: 0,
        tds: 0,
        passPlays: 0,
        passYds: 0,
        rushPlays: 0,
        rushYds: 0,
        conversions: 0,
        fieldGoals: 0,
        defensivePlays: 0,
        turnoversForced: 0,
        penalties: 0,
      });
    }
    return map.get(key);
  };

  for (let gIdx = 0; gIdx < gamesList.length; gIdx += 1) {
    const g = gamesList[gIdx];
    if (!g) continue;
    const gKey = String(g.id || g.title || gIdx);
    const awayTeam = g.awayName || 'Away';
    const homeTeam = g.homeName || 'Home';

    const snapsObj = g.playerSnaps && typeof g.playerSnaps === 'object' ? g.playerSnaps : {};
    for (const [pTag, sn] of Object.entries(snapsObj)) {
      const count = Number(sn || 0);
      if (!pTag || count <= 0) continue;
      const rec = ensure(pTag, 'roster', homeTeam);
      rec.snaps += count;
      rec.gamesLogged.add(gKey);
    }

    for (const pl of Array.isArray(g.plays) ? g.plays : []) {
      const tag = String(pl?.player || '').trim();
      if (!tag) continue;
      const side = pl.side === 'home' ? 'home' : 'away';
      const tName = pl.teamName || (side === 'home' ? homeTeam : awayTeam);
      const rec = ensure(tag, side, tName);
      rec.gamesLogged.add(gKey);

      const pts = Number(pl.points || 0);
      const yds = Number(pl.yardsDelta || 0);
      const lbl = `${pl.label || ''} ${pl.note || ''}`.toLowerCase();

      rec.points += pts;
      if (pts >= 6 || lbl.includes('touchdown')) rec.tds += 1;
      if (pts === 1 || pts === 2) {
        if (!lbl.includes('safety')) rec.conversions += 1;
      }
      if (pts === 3 || pts === 4 || lbl.includes('field goal')) rec.fieldGoals += 1;

      if (lbl.includes('pass') || lbl.includes('slant') || lbl.includes('reception') || lbl.includes('complete')) {
        rec.passPlays += 1;
        rec.passYds += yds;
      } else if (yds !== 0 && !lbl.includes('penalty') && !lbl.includes('punt')) {
        rec.rushPlays += 1;
        rec.rushYds += yds;
      }

      if (lbl.includes('sack') || lbl.includes('tackle') || lbl.includes('flag pull') || lbl.includes('stop')) {
        rec.defensivePlays += 1;
      }
      if (lbl.includes('interception') || lbl.includes('fumble') || lbl.includes('pick six')) {
        rec.turnoversForced += 1;
      }
      if (pl.isPenalty || lbl.includes('penalty') || lbl.includes('holding') || lbl.includes('offside')) {
        rec.penalties += 1;
      }
    }
  }

  return [...map.values()].sort((a, b) => b.points - a.points || b.snaps - a.snaps || a.athlete.localeCompare(b.athlete));
}

export function exportSingleGameCsv(game) {
  const rows = [];
  rows.push(['SIDELINE FAMILY OFFICIAL GAME STAT SHEET (.CSV)']);
  rows.push(['Matchup', `${game.awayName} vs ${game.homeName}`, 'Division', game.levelId || '']);
  rows.push(['Away Team', game.awayName, 'Away Score', game.awayScore]);
  rows.push(['Home Team', game.homeName, 'Home Score', game.homeScore]);
  rows.push([]);

  rows.push([
    'Athlete',
    'Team',
    'Points',
    'TDs',
    'PAT / 2PT',
    'Field Goals',
    'Rush / Gain Plays',
    'Rush / Gain Yds',
    'Pass / Rec Plays',
    'Pass / Rec Yds',
    'Def Stops / Sacks',
    'Turnovers',
    'Penalties',
    'Logged Snaps',
  ]);

  const athletes = aggregateAthletesFromGames([game]);
  for (const a of athletes) {
    rows.push([
      a.athlete,
      a.team,
      a.points,
      a.tds,
      a.conversions,
      a.fieldGoals,
      a.rushPlays,
      a.rushYds,
      a.passPlays,
      a.passYds,
      a.defensivePlays,
      a.turnoversForced,
      a.penalties,
      a.snaps,
    ]);
  }

  rows.push([]);
  rows.push(['PLAY-BY-PLAY LOG']);
  rows.push(['Quarter/Period', 'Clock', 'Team', 'Athlete', 'Play Type', 'Points', 'Yards', 'Notes']);
  for (const pl of Array.isArray(game.plays) ? game.plays : []) {
    rows.push([
      pl.period || '',
      pl.clock || '',
      pl.teamName || (pl.side === 'home' ? game.homeName : game.awayName),
      pl.player || '',
      pl.label || '',
      pl.points ?? 0,
      pl.yardsDelta ?? 0,
      pl.note || '',
    ]);
  }

  const csv = '\uFEFF' + rows.map((r) => r.map(csvCell).join(',')).join('\r\n');
  const slug = `${game.awayName}-vs-${game.homeName}`.toLowerCase().replace(/[^a-z0-9]+/g, '-');
  downloadBlobFile(csv, 'text/csv;charset=utf-8', `sideline-boxscore-${slug || 'game'}.csv`);
}

export function exportFullSeasonCsv(savedGames = [], currentGame = null) {
  const games = Array.isArray(savedGames) && savedGames.length > 0 ? savedGames : currentGame ? [currentGame] : [];
  const rows = [];
  rows.push(['SIDELINE FAMILY CUMULATIVE SEASON STATS & GAME LOG (.CSV)']);
  rows.push(['Total Games Included', games.length, 'Exported At', new Date().toLocaleString()]);
  rows.push([]);

  rows.push(['GAME RESULTS ARCHIVE']);
  rows.push(['Game Title', 'Division', 'Away Team', 'Away Score', 'Home Team', 'Home Score', 'Status']);
  for (const g of games) {
    rows.push([
      g.title || `${g.awayName} vs ${g.homeName}`,
      g.levelId || '',
      g.awayName || '',
      g.awayScore ?? 0,
      g.homeName || '',
      g.homeScore ?? 0,
      g.status || '',
    ]);
  }

  rows.push([]);
  rows.push(['CUMULATIVE ATHLETE SEASON TOTALS']);
  rows.push([
    'Athlete',
    'Team',
    'Games Logged',
    'Points',
    'TDs',
    'PAT / 2PT',
    'Field Goals',
    'Rush / Gain Plays',
    'Rush / Gain Yds',
    'Pass / Rec Plays',
    'Pass / Rec Yds',
    'Def Stops / Sacks',
    'Turnovers',
    'Penalties',
    'Total Snaps',
  ]);

  const athletes = aggregateAthletesFromGames(games);
  for (const a of athletes) {
    rows.push([
      a.athlete,
      a.team,
      a.gamesLogged.size,
      a.points,
      a.tds,
      a.conversions,
      a.fieldGoals,
      a.rushPlays,
      a.rushYds,
      a.passPlays,
      a.passYds,
      a.defensivePlays,
      a.turnoversForced,
      a.penalties,
      a.snaps,
    ]);
  }

  const csv = '\uFEFF' + rows.map((r) => r.map(csvCell).join(',')).join('\r\n');
  downloadBlobFile(csv, 'text/csv;charset=utf-8', 'sideline-full-season-stats.csv');
}

export function openCsvStatExporterModal(game, savedGames = [], openModal) {
  if (typeof openModal !== 'function') return;
  const body = openModal(
    'Official .CSV Stat Sheet Exporter',
    'Google Sheets • Excel • MaxPreps • League Portal Compatible'
  );
  if (!body) return;

  const currentAthletes = aggregateAthletesFromGames([game]);
  body.innerHTML = `
    <div class="gc-section-box">
      <div class="pro-command-kicker">1-TAP SPREADSHEET EXPORTS (100% LOGGED DATA ONLY)</div>
      <p class="panel-caption" style="margin:6px 0 12px;">
        Exports clean UTF-8 CSV spreadsheets containing only real plays, scores, yardage, and BAYFL snaps you have recorded.
      </p>
      <div style="display:flex;gap:10px;flex-wrap:wrap;">
        <button type="button" id="btn-csv-current-game" class="primary-btn">
          Export Current Game (.CSV) — ${esc(game.awayName)} vs ${esc(game.homeName)} (${Array.isArray(game.plays) ? game.plays.length : 0} plays)
        </button>
        <button type="button" id="btn-csv-full-season" class="secondary-btn">
          Export Full Saved Season (.CSV) (${savedGames.length} archived games)
        </button>
      </div>
    </div>

    <div class="gc-section-box">
      <div class="pro-command-kicker">CURRENT GAME ATHLETE PREVIEW (${currentAthletes.length})</div>
      ${
        currentAthletes.length === 0
          ? `<div class="panel-caption" style="margin-top:6px;">No individual athlete plays or snaps logged in the current game yet.</div>`
          : `<div style="display:flex;flex-direction:column;gap:6px;margin-top:8px;">
              ${currentAthletes
                .slice(0, 12)
                .map(
                  (a) => `
                <div class="standings-row" style="justify-content:space-between;">
                  <div>
                    <strong>${esc(a.athlete)}</strong>
                    <span style="opacity:0.75;font-size:0.76rem;margin-left:6px;">${esc(a.team)}</span>
                  </div>
                  <span style="font-family:var(--font-mono);font-size:0.8rem;color:#fcc934;">
                    ${a.points} PTS • ${a.tds} TD • ${a.rushYds + a.passYds} YDS • ${a.snaps} SNAPS
                  </span>
                </div>`
                )
                .join('')}
            </div>`
      }
    </div>
  `;

  body.querySelector('#btn-csv-current-game')?.addEventListener('click', () => exportSingleGameCsv(game));
  body.querySelector('#btn-csv-full-season')?.addEventListener('click', () => exportFullSeasonCsv(savedGames, game));
}

// ============================================================================
// 4. OPPONENT SCOUTING NOTEBOOK & GAMEDAY COUNTER SHEET
// ============================================================================

export function loadOpponentScoutNotes() {
  const arr = readLocalJson(SCOUT_NOTES_KEY, []);
  return Array.isArray(arr) ? arr : [];
}

export function getMatchingOpponentScoutNotes(awayName, homeName) {
  const notes = loadOpponentScoutNotes();
  const a = String(awayName || '').trim().toLowerCase();
  const h = String(homeName || '').trim().toLowerCase();
  if (!a && !h) return [];
  return notes.filter((n) => {
    const opp = String(n?.opponent || '').trim().toLowerCase();
    if (!opp) return false;
    return (a && (opp.includes(a) || a.includes(opp))) || (h && (opp.includes(h) || h.includes(opp)));
  });
}

export function openOpponentScoutNotebookModal(game, openModal, onUpdated) {
  if (typeof openModal !== 'function') return;
  const body = openModal(
    'Opponent Scouting Notebook & Counter Sheet',
    'Track Real Tendencies by Team, Formation, Down & Key Jersey #'
  );
  if (!body) return;

  let filterTeam = '';

  const render = () => {
    const notes = loadOpponentScoutNotes();
    const visible = filterTeam
      ? notes.filter((n) => String(n.opponent || '').toLowerCase().includes(filterTeam.toLowerCase()))
      : notes;

    body.innerHTML = `
      <div class="gc-section-box">
        <div class="pro-command-kicker">LOG NEW SCOUTING TENDENCY / COUNTER</div>
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:8px;margin-top:8px;">
          <input id="inp-scout-opp" type="text" placeholder="Opponent Team (e.g. ${esc(game.awayName)})" value="${esc(
            filterTeam || game.awayName || ''
          )}" />
          <input id="inp-scout-sit" type="text" placeholder="Down / Situation (e.g. 3rd &amp; Short, Red Zone)" />
          <input id="inp-scout-form" type="text" placeholder="Formation / Key Jersey # (e.g. Trips Rt • #7)" />
        </div>
        <div style="display:flex;gap:8px;margin-top:8px;flex-wrap:wrap;">
          <input id="inp-scout-note" type="text" style="flex:1;min-width:220px;" placeholder="Tendency &amp; Our Counter Call (e.g. Jet sweep left — contain edge w/ OLB)" />
          <button type="button" id="btn-add-scout-note" class="primary-btn">Save Note</button>
        </div>
      </div>

      <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
        <input id="inp-scout-filter" type="search" placeholder="Filter notes by opponent..." value="${esc(
          filterTeam
        )}" style="max-width:260px;" />
        <div style="display:flex;gap:6px;">
          <button type="button" class="photo-glass-btn" id="btn-scout-filter-matchup">Active Matchup Only</button>
          <button type="button" class="photo-glass-btn" id="btn-scout-filter-all">All (${notes.length})</button>
        </div>
      </div>

      ${
        visible.length === 0
          ? `<div class="empty-state">No scouting notes logged yet. Every note you enter stays private on your device and pops up automatically when you play that opponent.</div>`
          : `<div style="display:flex;flex-direction:column;gap:8px;">
              ${visible
                .map(
                  (n) => `
                <div class="gc-section-box" style="margin:0;">
                  <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
                    <div>
                      <span class="apple-league-pill">${esc(n.opponent)}</span>
                      ${n.situation ? `<span class="apple-tv-pill" style="margin-left:6px;">${esc(n.situation)}</span>` : ''}
                      ${
                        n.formation
                          ? `<strong style="margin-left:6px;color:#fcc934;font-size:0.84rem;">${esc(n.formation)}</strong>`
                          : ''
                      }
                    </div>
                    <button type="button" class="photo-glass-btn" style="padding:2px 8px;font-size:0.72rem;" data-del-scout="${esc(
                      n.id
                    )}">Delete</button>
                  </div>
                  <div style="margin-top:6px;font-size:0.9rem;line-height:1.4;">${esc(n.note)}</div>
                </div>`
                )
                .join('')}
            </div>`
      }
    `;

    body.querySelector('#btn-add-scout-note')?.addEventListener('click', () => {
      const opponent = body.querySelector('#inp-scout-opp')?.value?.trim() || '';
      const situation = body.querySelector('#inp-scout-sit')?.value?.trim() || '';
      const formation = body.querySelector('#inp-scout-form')?.value?.trim() || '';
      const note = body.querySelector('#inp-scout-note')?.value?.trim() || '';
      if (!opponent || !note) return;
      const next = [
        {
          id: `sc_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
          opponent,
          situation,
          formation,
          note,
          createdAt: new Date().toISOString(),
        },
        ...loadOpponentScoutNotes(),
      ];
      writeLocalJson(SCOUT_NOTES_KEY, next);
      if (typeof onUpdated === 'function') onUpdated();
      render();
    });

    body.querySelector('#inp-scout-filter')?.addEventListener('input', (e) => {
      filterTeam = e.target.value;
      render();
      const inp = body.querySelector('#inp-scout-filter');
      if (inp) {
        inp.focus();
        inp.setSelectionRange(filterTeam.length, filterTeam.length);
      }
    });

    body.querySelector('#btn-scout-filter-matchup')?.addEventListener('click', () => {
      filterTeam = game.awayName || '';
      render();
    });
    body.querySelector('#btn-scout-filter-all')?.addEventListener('click', () => {
      filterTeam = '';
      render();
    });

    body.querySelectorAll('[data-del-scout]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const id = btn.getAttribute('data-del-scout');
        const next = loadOpponentScoutNotes().filter((x) => x.id !== id);
        writeLocalJson(SCOUT_NOTES_KEY, next);
        if (typeof onUpdated === 'function') onUpdated();
        render();
      });
    });
  };

  render();
}

// ============================================================================
// 5. YOUTH SIDELINE INJURY / HARD-HIT INCIDENT LOG & EMERGENCY CONTACT VAULT
// ============================================================================

function formatClockSec(sec) {
  const s = Math.max(0, Math.floor(Number(sec || 0)));
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`;
}

export function openSidelineInjuryAndEmergencyModal(game, familyRoster = [], openModal, onShareText) {
  if (typeof openModal !== 'function') return;
  const body = openModal(
    'Sideline Safety, Hard-Hit Log & Emergency Contacts',
    'Private On-Device Observation Log & Parent Emergency Cards'
  );
  if (!body) return;

  let activeTab = 'incidents';

  const render = () => {
    const incidents = readLocalJson(INJURY_LOG_KEY, []);
    const contacts = readLocalJson(EMERGENCY_CARDS_KEY, {});
    const rosterNames = familyRoster.map((p) => (p.jersey ? `${p.name} #${p.jersey}` : p.name));

    body.innerHTML = `
      <div class="viewer-notice" style="border-color:#fcc934;">
        <div style="font-size:0.78rem;line-height:1.38;">
          <strong style="color:#fcc934;">YOUTH SAFETY &amp; CDC HEADS UP REMINDER:</strong>
          Sideline observation log only — not medical diagnosis. When in doubt after any head impact, sit the athlete out and require written clearance from a licensed healthcare professional.
        </div>
      </div>

      <div class="telemetry-tabs-bar">
        <button type="button" class="telemetry-tab-btn ${activeTab === 'incidents' ? 'active' : ''}" data-saf-tab="incidents">
          Incident Log (${incidents.length})
        </button>
        <button type="button" class="telemetry-tab-btn ${activeTab === 'contacts' ? 'active' : ''}" data-saf-tab="contacts">
          Parent Emergency Cards (${Object.keys(contacts).length})
        </button>
      </div>

      ${
        activeTab === 'incidents'
          ? `
        <div class="gc-section-box">
          <div class="pro-command-kicker">TIMESTAMP SIDELINE OBSERVATION</div>
          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:8px;margin-top:8px;">
            <input id="inp-inj-player" list="dl-safety-athletes" type="text" placeholder="Athlete Name &amp; #" />
            <datalist id="dl-safety-athletes">
              ${rosterNames.map((n) => `<option value="${esc(n)}"></option>`).join('')}
            </datalist>
            <input id="inp-inj-clock" type="text" value="Q${game.period || 1} • ${formatClockSec(
              game.clockSeconds
            )}" placeholder="Quarter &amp; Clock" />
            <select id="sel-inj-status">
              <option value="Held Out — Evaluation Needed">Held Out — Evaluation Needed</option>
              <option value="Ice / Sideline Rest">Ice / Sideline Rest</option>
              <option value="Cleared by Trainer / Physician">Cleared by Trainer / Physician</option>
            </select>
          </div>

          <div style="display:flex;flex-wrap:wrap;gap:8px;margin-top:10px;">
            ${CDC_SYMPTOM_ITEMS.map(
              (sym, i) => `
              <label style="display:inline-flex;align-items:center;gap:5px;font-size:0.78rem;background:rgba(255,255,255,0.06);padding:5px 9px;border-radius:999px;cursor:pointer;">
                <input type="checkbox" data-sym-chk="${esc(sym)}" id="chk-sym-${i}" />
                <span>${esc(sym)}</span>
              </label>`
            ).join('')}
          </div>

          <div style="display:flex;gap:8px;margin-top:10px;flex-wrap:wrap;">
            <input id="inp-inj-notes" type="text" style="flex:1;min-width:210px;" placeholder="Play / mechanism &amp; action taken (optional)" />
            <button type="button" id="btn-save-inj-log" class="primary-btn">Log Incident</button>
          </div>
        </div>

        ${
          incidents.length === 0
            ? `<div class="empty-state">No sideline incidents logged. Starts 100% blank and stays private on this device.</div>`
            : `<div style="display:flex;flex-direction:column;gap:8px;">
                ${incidents
                  .map(
                    (it) => `
                  <div class="gc-section-box" style="margin:0;">
                    <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
                      <div>
                        <strong>${esc(it.athlete)}</strong>
                        <span class="apple-tv-pill" style="margin-left:6px;">${esc(it.gameClock)}</span>
                        <span style="font-size:0.74rem;opacity:0.75;margin-left:6px;">${esc(it.dateStr)}</span>
                      </div>
                      <div style="display:flex;gap:6px;">
                        <button type="button" class="photo-glass-btn photo-glass-btn--gold" style="padding:3px 8px;font-size:0.72rem;" data-share-inj="${esc(
                          it.id
                        )}">Copy Parent Note</button>
                        <button type="button" class="photo-glass-btn" style="padding:3px 8px;font-size:0.72rem;" data-del-inj="${esc(
                          it.id
                        )}">Delete</button>
                      </div>
                    </div>
                    <div style="margin-top:5px;font-size:0.82rem;color:#fcc934;font-weight:700;">${esc(it.status)}</div>
                    ${
                      Array.isArray(it.symptoms) && it.symptoms.length > 0
                        ? `<div style="margin-top:4px;font-size:0.8rem;color:#ff9aa5;">Observed: ${esc(
                            it.symptoms.join(', ')
                          )}</div>`
                        : ''
                    }
                    ${it.notes ? `<div style="margin-top:4px;font-size:0.82rem;opacity:0.9;">${esc(it.notes)}</div>` : ''}
                  </div>`
                  )
                  .join('')}
              </div>`
        }
      `
          : `
        <div class="gc-section-box">
          <div class="pro-command-kicker">SAVE PARENT EMERGENCY CONTACT &amp; ALLERGY CARD</div>
          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:8px;margin-top:8px;">
            <input id="inp-em-athlete" list="dl-em-athletes" type="text" placeholder="Athlete Name &amp; #" />
            <datalist id="dl-em-athletes">
              ${rosterNames.map((n) => `<option value="${esc(n)}"></option>`).join('')}
            </datalist>
            <input id="inp-em-guardian" type="text" placeholder="Parent / Guardian Name" />
            <input id="inp-em-phone" type="tel" placeholder="Emergency Phone #" />
            <input id="inp-em-medical" type="text" placeholder="Allergies / Inhaler / EpiPen notes" />
          </div>
          <div style="margin-top:8px;">
            <button type="button" id="btn-save-em-card" class="primary-btn">Save Emergency Card</button>
          </div>
        </div>

        ${
          Object.keys(contacts).length === 0
            ? `<div class="empty-state">No emergency contact cards saved yet. Stored strictly in on-device browser storage.</div>`
            : `<div style="display:flex;flex-direction:column;gap:8px;">
                ${Object.entries(contacts)
                  .map(
                    ([ath, c]) => `
                  <div class="standings-row" style="justify-content:space-between;flex-wrap:wrap;gap:8px;">
                    <div>
                      <strong>${esc(ath)}</strong>
                      <div style="font-size:0.8rem;opacity:0.86;">${esc(c.guardian || '')}${
                        c.phone ? ` • ${esc(c.phone)}` : ''
                      }</div>
                      ${
                        c.medical
                          ? `<div style="font-size:0.76rem;color:#fcc934;">Medical/Allergy: ${esc(c.medical)}</div>`
                          : ''
                      }
                    </div>
                    <div style="display:flex;gap:6px;">
                      ${
                        c.phone
                          ? `<a href="tel:${esc(c.phone)}" class="photo-glass-btn photo-glass-btn--gold" style="padding:4px 10px;font-size:0.74rem;text-decoration:none;">Call</a>`
                          : ''
                      }
                      <button type="button" class="photo-glass-btn" style="padding:4px 9px;font-size:0.74rem;" data-del-em="${esc(
                        ath
                      )}">Remove</button>
                    </div>
                  </div>`
                  )
                  .join('')}
              </div>`
        }
      `
      }
    `;

    body.querySelectorAll('[data-saf-tab]').forEach((b) => {
      b.addEventListener('click', () => {
        activeTab = b.getAttribute('data-saf-tab') || 'incidents';
        render();
      });
    });

    body.querySelector('#btn-save-inj-log')?.addEventListener('click', () => {
      const athlete = body.querySelector('#inp-inj-player')?.value?.trim() || '';
      if (!athlete) return;
      const gameClock = body.querySelector('#inp-inj-clock')?.value?.trim() || '';
      const status = body.querySelector('#sel-inj-status')?.value || 'Held Out';
      const notes = body.querySelector('#inp-inj-notes')?.value?.trim() || '';
      const symptoms = [];
      body.querySelectorAll('[data-sym-chk]').forEach((chk) => {
        if (chk.checked) symptoms.push(chk.getAttribute('data-sym-chk'));
      });
      const rec = {
        id: `inj_${Date.now()}`,
        athlete,
        matchup: `${game.awayName} vs ${game.homeName}`,
        gameClock,
        dateStr: new Date().toLocaleString(),
        status,
        symptoms,
        notes,
      };
      writeLocalJson(INJURY_LOG_KEY, [rec, ...readLocalJson(INJURY_LOG_KEY, [])]);
      render();
    });

    body.querySelectorAll('[data-share-inj]').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const id = btn.getAttribute('data-share-inj');
        const it = readLocalJson(INJURY_LOG_KEY, []).find((x) => x.id === id);
        if (!it) return;
        const summary = [
          `SIDELINE OBSERVATION NOTE — ${it.athlete}`,
          `Matchup: ${it.matchup} (${it.gameClock}) • ${it.dateStr}`,
          `Status: ${it.status}`,
          it.symptoms?.length ? `Observed Items: ${it.symptoms.join(', ')}` : '',
          it.notes ? `Notes: ${it.notes}` : '',
        ]
          .filter(Boolean)
          .join('\n');
        try {
          await navigator.clipboard.writeText(summary);
        } catch {
          // fallback ignored
        }
        if (typeof onShareText === 'function') onShareText('Copied timestamped incident note to clipboard!');
      });
    });

    body.querySelectorAll('[data-del-inj]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const id = btn.getAttribute('data-del-inj');
        writeLocalJson(
          INJURY_LOG_KEY,
          readLocalJson(INJURY_LOG_KEY, []).filter((x) => x.id !== id)
        );
        render();
      });
    });

    body.querySelector('#btn-save-em-card')?.addEventListener('click', () => {
      const ath = body.querySelector('#inp-em-athlete')?.value?.trim() || '';
      if (!ath) return;
      const map = readLocalJson(EMERGENCY_CARDS_KEY, {});
      map[ath] = {
        guardian: body.querySelector('#inp-em-guardian')?.value?.trim() || '',
        phone: body.querySelector('#inp-em-phone')?.value?.trim() || '',
        medical: body.querySelector('#inp-em-medical')?.value?.trim() || '',
      };
      writeLocalJson(EMERGENCY_CARDS_KEY, map);
      render();
    });

    body.querySelectorAll('[data-del-em]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const ath = btn.getAttribute('data-del-em');
        const map = readLocalJson(EMERGENCY_CARDS_KEY, {});
        delete map[ath];
        writeLocalJson(EMERGENCY_CARDS_KEY, map);
        render();
      });
    });
  };

  render();
}

// ============================================================================
// 6. TEAM MANAGER EQUIPMENT, JERSEY & PAPERWORK CHECKOFF VAULT
// ============================================================================

export function openEquipmentAndPaperworkVaultModal(familyRoster = [], openModal, onToast) {
  if (typeof openModal !== 'function') return;
  const body = openModal(
    'Team Manager Gear, Jersey & Paperwork Vault',
    'Jerseys • Helmet/Pad Sizing • Physicals • Age Verification • Gear Return'
  );
  if (!body) return;

  const syncFromRoster = () => {
    const store = readLocalJson(GEAR_VAULT_KEY, {});
    for (const p of familyRoster) {
      if (!p?.name) continue;
      const key = p.name.trim();
      if (!store[key]) {
        store[key] = {
          name: key,
          jersey: p.jersey || '',
          helmetPad: '',
          physicalDone: false,
          ageIdDone: false,
          waiverDone: false,
          gearReturned: false,
        };
      } else if (!store[key].jersey && p.jersey) {
        store[key].jersey = p.jersey;
      }
    }
    writeLocalJson(GEAR_VAULT_KEY, store);
    return store;
  };

  const render = () => {
    const store = syncFromRoster();
    const list = Object.values(store).sort((a, b) => String(a.name).localeCompare(String(b.name)));
    const readyCount = list.filter((x) => x.physicalDone && x.ageIdDone && x.waiverDone).length;

    body.innerHTML = `
      <div class="gc-section-box" style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
        <div>
          <div class="pro-command-kicker">PRESEASON &amp; POSTSEASON LOGISTICS</div>
          <strong>${readyCount} / ${list.length} Athletes Cleared (Physical + Age ID + Waiver)</strong>
        </div>
        <div style="display:flex;gap:6px;flex-wrap:wrap;">
          <button type="button" id="btn-gear-copy-missing" class="photo-glass-btn photo-glass-btn--gold">Copy Missing Forms / Gear List</button>
        </div>
      </div>

      <div class="gc-section-box">
        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <input id="inp-gear-new-name" type="text" style="flex:1;min-width:160px;" placeholder="Add Athlete Name..." />
          <input id="inp-gear-new-jrs" type="text" style="width:92px;" placeholder="Jersey #" />
          <input id="inp-gear-new-size" type="text" style="width:155px;" placeholder="Helmet / Pad Size" />
          <button type="button" id="btn-gear-add" class="primary-btn">+ Add Athlete</button>
        </div>
      </div>

      ${
        list.length === 0
          ? `<div class="empty-state">No athletes in your roster yet. Add your players above or in the Athletes tab—zero pre-filled rows.</div>`
          : `<div style="display:flex;flex-direction:column;gap:8px;">
              ${list
                .map(
                  (r) => `
                <div class="gc-section-box" style="margin:0;">
                  <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
                    <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
                      <strong>${esc(r.name)}</strong>
                      <input type="text" data-gear-jrs="${esc(r.name)}" value="${esc(
                        r.jersey || ''
                      )}" placeholder="Jersey #" style="width:78px;padding:3px 7px;font-size:0.78rem;" />
                      <input type="text" data-gear-pad="${esc(r.name)}" value="${esc(
                        r.helmetPad || ''
                      )}" placeholder="Helmet/Pad ID" style="width:140px;padding:3px 7px;font-size:0.78rem;" />
                    </div>
                    <button type="button" class="photo-glass-btn" style="padding:2px 8px;font-size:0.72rem;" data-gear-del="${esc(
                      r.name
                    )}">Remove</button>
                  </div>
                  <div style="display:flex;flex-wrap:wrap;gap:10px;margin-top:8px;font-size:0.79rem;">
                    <label style="display:inline-flex;align-items:center;gap:5px;cursor:pointer;">
                      <input type="checkbox" data-gear-chk="physicalDone" data-gear-who="${esc(r.name)}" ${
                        r.physicalDone ? 'checked' : ''
                      } />
                      <span>Physical Form</span>
                    </label>
                    <label style="display:inline-flex;align-items:center;gap:5px;cursor:pointer;">
                      <input type="checkbox" data-gear-chk="ageIdDone" data-gear-who="${esc(r.name)}" ${
                        r.ageIdDone ? 'checked' : ''
                      } />
                      <span>Birth Cert / Age ID</span>
                    </label>
                    <label style="display:inline-flex;align-items:center;gap:5px;cursor:pointer;">
                      <input type="checkbox" data-gear-chk="waiverDone" data-gear-who="${esc(r.name)}" ${
                        r.waiverDone ? 'checked' : ''
                      } />
                      <span>Parent Waiver</span>
                    </label>
                    <label style="display:inline-flex;align-items:center;gap:5px;cursor:pointer;">
                      <input type="checkbox" data-gear-chk="gearReturned" data-gear-who="${esc(r.name)}" ${
                        r.gearReturned ? 'checked' : ''
                      } />
                      <span>Gear Returned</span>
                    </label>
                  </div>
                </div>`
                )
                .join('')}
            </div>`
      }
    `;

    body.querySelector('#btn-gear-add')?.addEventListener('click', () => {
      const nm = body.querySelector('#inp-gear-new-name')?.value?.trim() || '';
      if (!nm) return;
      const st = readLocalJson(GEAR_VAULT_KEY, {});
      st[nm] = {
        name: nm,
        jersey: body.querySelector('#inp-gear-new-jrs')?.value?.trim() || '',
        helmetPad: body.querySelector('#inp-gear-new-size')?.value?.trim() || '',
        physicalDone: false,
        ageIdDone: false,
        waiverDone: false,
        gearReturned: false,
      };
      writeLocalJson(GEAR_VAULT_KEY, st);
      render();
    });

    body.querySelectorAll('[data-gear-chk]').forEach((chk) => {
      chk.addEventListener('change', () => {
        const who = chk.getAttribute('data-gear-who');
        const field = chk.getAttribute('data-gear-chk');
        const st = readLocalJson(GEAR_VAULT_KEY, {});
        if (st[who] && field) {
          st[who][field] = chk.checked;
          writeLocalJson(GEAR_VAULT_KEY, st);
          render();
        }
      });
    });

    body.querySelectorAll('[data-gear-jrs]').forEach((inp) => {
      inp.addEventListener('change', () => {
        const who = inp.getAttribute('data-gear-jrs');
        const st = readLocalJson(GEAR_VAULT_KEY, {});
        if (st[who]) {
          st[who].jersey = inp.value.trim();
          writeLocalJson(GEAR_VAULT_KEY, st);
        }
      });
    });

    body.querySelectorAll('[data-gear-pad]').forEach((inp) => {
      inp.addEventListener('change', () => {
        const who = inp.getAttribute('data-gear-pad');
        const st = readLocalJson(GEAR_VAULT_KEY, {});
        if (st[who]) {
          st[who].helmetPad = inp.value.trim();
          writeLocalJson(GEAR_VAULT_KEY, st);
        }
      });
    });

    body.querySelectorAll('[data-gear-del]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const who = btn.getAttribute('data-gear-del');
        const st = readLocalJson(GEAR_VAULT_KEY, {});
        delete st[who];
        writeLocalJson(GEAR_VAULT_KEY, st);
        render();
      });
    });

    body.querySelector('#btn-gear-copy-missing')?.addEventListener('click', async () => {
      const lines = ['TEAM PAPERWORK & EQUIPMENT CHECKLIST REMINDER:'];
      for (const r of list) {
        const missing = [];
        if (!r.physicalDone) missing.push('Physical');
        if (!r.ageIdDone) missing.push('Age/Birth ID');
        if (!r.waiverDone) missing.push('Waiver');
        if (missing.length > 0) {
          lines.push(`- ${r.name}${r.jersey ? ` (#${r.jersey})` : ''}: Needs ${missing.join(', ')}`);
        }
      }
      if (lines.length === 1) lines.push('All athletes 100% cleared on paperwork!');
      try {
        await navigator.clipboard.writeText(lines.join('\n'));
      } catch {
        // ignore
      }
      if (typeof onToast === 'function') onToast('Copied team checklist reminder to clipboard!');
    });
  };

  render();
}

// ============================================================================
// 7. REAL KICKOFF FORECAST & WIND / RAIN FG IMPACT SHEET
// ============================================================================

export async function openKickoffWeatherForecastModal(opts = {}, openModal) {
  if (typeof openModal !== 'function') return;
  let savedQuery = '';
  try {
    savedQuery = localStorage.getItem(LAST_WEATHER_QUERY_KEY) || '';
  } catch {
    // ignore
  }
  let currentQuery = opts.query || savedQuery || '';
  let lat = opts.lat ?? null;
  let lon = opts.lon ?? null;

  const body = openModal(
    opts.matchupLabel ? `Kickoff Weather — ${opts.matchupLabel}` : 'Stadium & Youth Field Kickoff Forecast',
    'Live Open-Meteo Hourly Forecast • Wind Gusts • Wet-Ball & Field Goal Impact'
  );
  if (!body) return;

  const loadWeather = async () => {
    body.innerHTML = `
      <div class="gc-section-box">
        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <input id="inp-wx-location" type="text" style="flex:1;min-width:190px;" placeholder="Enter 5-digit ZIP or City, State (e.g. 19522 or Philadelphia, PA)" value="${esc(
            currentQuery
          )}" />
          <button type="button" id="btn-wx-lookup" class="primary-btn">Check Forecast</button>
          <button type="button" id="btn-wx-gps" class="secondary-btn">Use My Field GPS</button>
        </div>
      </div>
      <div id="wx-results-pane"><div class="panel-caption">Fetching live meteorological telemetry...</div></div>
    `;

    body.querySelector('#btn-wx-lookup')?.addEventListener('click', () => {
      const val = body.querySelector('#inp-wx-location')?.value?.trim() || '';
      if (!val) return;
      currentQuery = val;
      lat = null;
      lon = null;
      try {
        localStorage.setItem(LAST_WEATHER_QUERY_KEY, val);
      } catch {
        // ignore
      }
      loadWeather();
    });

    body.querySelector('#btn-wx-gps')?.addEventListener('click', () => {
      if (!navigator.geolocation) return;
      navigator.geolocation.getCurrentPosition(
        (pos) => {
          lat = pos.coords.latitude;
          lon = pos.coords.longitude;
          currentQuery = '';
          loadWeather();
        },
        () => {
          const pane = body.querySelector('#wx-results-pane');
          if (pane) pane.innerHTML = `<div class="empty-state">GPS permission declined. Enter any ZIP code or City, State above.</div>`;
        },
        { timeout: 7000 }
      );
    });

    const pane = body.querySelector('#wx-results-pane');
    if (!pane) return;

    if (!currentQuery && lat == null && lon == null) {
      pane.innerHTML = `<div class="empty-state">Enter your youth field's 5-digit ZIP code or City, State above (or tap Use My Field GPS) for real hourly kickoff temperature, rain %, and wind impact.</div>`;
      return;
    }

    try {
      const qs = new URLSearchParams();
      if (currentQuery) qs.set('q', currentQuery);
      if (lat != null && lon != null) {
        qs.set('lat', String(lat));
        qs.set('lon', String(lon));
      }
      if (opts.venueName) qs.set('venue', String(opts.venueName));
      if (opts.kickoffIso) qs.set('kickoffIso', String(opts.kickoffIso));
      if (opts.indoorDome) qs.set('indoor', '1');

      const r = await fetch(`/api/sideline-weather?${qs.toString()}`);
      const wx = await r.json();
      if (!r.ok) throw new Error(wx.error || 'Weather lookup failed');

      const ref = wx.kickoffForecast || wx;
      const riskCol =
        wx.wetBallRisk === 'HIGH' ? '#FF5C6C' : wx.wetBallRisk === 'MODERATE' ? '#FCC934' : '#50E39A';

      pane.innerHTML = `
        <div class="photo-hero-card photo-hero-card--uprights" style="min-height:132px;">
          <div class="photo-hero-inner" style="width:100%;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
            <div>
              <span class="photo-hero-kicker">${esc(wx.locationLabel)}${
                wx.kickoffForecast ? ` • KICKOFF WINDOW (${formatDateTimeShort(wx.kickoffForecast.timeIso)})` : ' • LIVE FIELD CONDITIONS'
              }</span>
              <h3 class="photo-hero-title" style="font-size:1.75rem;">${ref.tempF}°F <span style="font-size:1rem;opacity:0.82;">(Feels ${
                ref.feelsLikeF
              }°F • ${esc(ref.weatherText)})</span></h3>
            </div>
            <span class="apple-rz-badge" style="background:rgba(0,0,0,0.65);border:1px solid ${riskCol};color:${riskCol};">
              WET-BALL: ${esc(wx.wetBallRisk)}
            </span>
          </div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(125px,1fr));gap:8px;margin-top:10px;">
          <div class="gc-section-box" style="margin:0;text-align:center;">
            <div class="pro-command-kicker">WIND &amp; GUSTS</div>
            <div style="font-family:var(--font-display);font-size:1.35rem;font-weight:800;margin-top:3px;">
              ${ref.windMph} MPH ${esc(wx.windCardinal || '')}
            </div>
            <div style="font-size:0.75rem;opacity:0.78;">Gusts ${ref.windGustMph} mph</div>
          </div>
          <div class="gc-section-box" style="margin:0;text-align:center;">
            <div class="pro-command-kicker">PRECIP CHANCE</div>
            <div style="font-family:var(--font-display);font-size:1.35rem;font-weight:800;margin-top:3px;">
              ${ref.precipProbPct ?? wx.precipProbPct ?? 0}%
            </div>
            <div style="font-size:0.75rem;opacity:0.78;">Humidity ${wx.humidity}%</div>
          </div>
          <div class="gc-section-box" style="margin:0;text-align:center;">
            <div class="pro-command-kicker">FG RANGE IMPACT</div>
            <div style="font-family:var(--font-display);font-size:1.35rem;font-weight:800;margin-top:3px;color:${
              wx.fgRangeDeltaYds < 0 ? '#FCC934' : '#50E39A'
            };">
              ${wx.indoorDome ? 'DOME (0 YD)' : `${wx.fgRangeDeltaYds >= 0 ? '+' : ''}${wx.fgRangeDeltaYds} YDS`}
            </div>
            <div style="font-size:0.75rem;opacity:0.78;">${esc(wx.heatBadge || 'Normal Turf')}</div>
          </div>
        </div>

        <div class="gc-section-box" style="margin-top:10px;">
          <div class="pro-command-kicker">GAMEDAY BALL-HANDLING &amp; SPECIAL TEAMS ADVISORY</div>
          <div style="margin-top:4px;font-size:0.88rem;line-height:1.42;">${esc(wx.kickingAdvisory)}</div>
        </div>

        ${
          Array.isArray(wx.hourlyWindow) && wx.hourlyWindow.length > 0
            ? `<div class="gc-section-box" style="margin-top:10px;">
                <div class="pro-command-kicker">6-HOUR GAMEDAY TIMELINE</div>
                <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(88px,1fr));gap:6px;margin-top:8px;">
                  ${wx.hourlyWindow
                    .map(
                      (h) => `
                    <div style="background:rgba(255,255,255,0.05);border-radius:10px;padding:7px;text-align:center;">
                      <div style="font-size:0.72rem;font-weight:800;color:#fcc934;">${esc(formatHourShort(h.timeIso))}</div>
                      <div style="font-family:var(--font-display);font-size:1.18rem;font-weight:800;">${h.tempF}°</div>
                      <div style="font-size:0.7rem;opacity:0.82;">Rain ${h.precipProbPct}%</div>
                      <div style="font-size:0.68rem;opacity:0.72;">${h.windMph}/${h.windGustMph} mph</div>
                    </div>`
                    )
                    .join('')}
                </div>
              </div>`
            : ''
        }
      `;
    } catch (err) {
      pane.innerHTML = `<div class="empty-state">${esc(
        err instanceof Error ? err.message : 'Unable to fetch live weather.'
      )}</div>`;
    }
  };

  loadWeather();
}
