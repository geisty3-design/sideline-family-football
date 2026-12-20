/**
 * Wave 5 ESPN Broadcast Truck & League Commissioner Suite (v4.0.0 — Web Companion Module):
 * - Pillar 2: Interactive 9-Zone Pass & Rush Heat-Map Spray Chart ("QB & Runner Tendency Radar") + 1200x900 Scouting PNG
 * - Pillar 4: Postgame Animated Vertical 9:16 "Game Story" Auto-Recap Video Generator
 * - Pillar 5: Multi-Week Season Schedule, Halftime Snack & Chain-Gang Family Duty Roster + RFC 5545 Google Calendar (.ics) Export
 */

import {
  computeWebAthleteCardStats,
  computeWebWinProbSeries,
  drawWebCollectorFoilCard,
} from './wave4Suite.js';
import { drawWebBurnedScorebug, shareOrDownloadVideoBlob } from './wave2Suite.js';

const KEY_WEB_SPRAY = 'sideline_web_spray_events_v1';
const KEY_WEB_SCHEDULE = 'sideline_web_season_schedule_v1';

export const WEB_ZONE_COLS = ['LEFT', 'MIDDLE', 'RIGHT'];

export function zoneTitleWeb(zoneIdx) {
  const row = Math.max(0, Math.min(2, Math.floor(zoneIdx / 3)));
  const col = Math.max(0, Math.min(2, zoneIdx % 3));
  const d = row === 0 ? 'Deep' : row === 1 ? 'Medium' : 'Short/Run';
  const c = col === 0 ? 'Left' : col === 1 ? 'Middle' : 'Right';
  return `${d} ${c}`;
}

export function defaultYardsForWebZone(zoneIdx, kind) {
  if (kind === 'pass_inc') return 0;
  const row = Math.max(0, Math.min(2, Math.floor(zoneIdx / 3)));
  if (row === 0) return 22;
  if (row === 1) return 13;
  return String(kind || '').startsWith('rush') ? 5 : 6;
}

export function loadWebSprayEvents() {
  try {
    const raw = localStorage.getItem(KEY_WEB_SPRAY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function appendWebSprayEvent(ev) {
  const list = loadWebSprayEvents();
  list.push({
    side: ev.side === 'home' ? 'home' : 'away',
    zoneIndex: Math.max(0, Math.min(8, Number(ev.zoneIndex) || 0)),
    kind: ev.kind || 'pass_comp',
    yards: Number(ev.yards) || 0,
  });
  while (list.length > 240) list.shift();
  try {
    localStorage.setItem(KEY_WEB_SPRAY, JSON.stringify(list));
  } catch {
    // Ignored
  }
}

export function clearWebSprayEventsForSide(side) {
  const kept = loadWebSprayEvents().filter((e) => e.side !== side);
  try {
    localStorage.setItem(KEY_WEB_SPRAY, JSON.stringify(kept));
  } catch {
    // Ignored
  }
}

export function computeWebSpraySummary(game, targetSide = 'away', filterMode = 'all') {
  const side = targetSide === 'home' ? 'home' : 'away';
  const counts = Array(9).fill(0);
  const tds = Array(9).fill(0);
  const completions = Array(9).fill(0);
  const passAttempts = Array(9).fill(0);
  const rushes = Array(9).fill(0);
  let totalPlays = 0;

  const addEv = (ev) => {
    const z = Math.max(0, Math.min(8, Number(ev.zoneIndex) || 0));
    counts[z] += 1;
    totalPlays += 1;
    if (String(ev.kind).endsWith('_td')) tds[z] += 1;
    if (String(ev.kind).startsWith('pass')) {
      passAttempts[z] += 1;
      if (ev.kind !== 'pass_inc') completions[z] += 1;
    } else {
      rushes[z] += 1;
    }
  };

  const saved = loadWebSprayEvents().filter((e) => e.side === side);
  if (saved.length > 0) {
    for (const ev of saved) {
      if (filterMode === 'pass' && String(ev.kind).startsWith('rush')) continue;
      if (filterMode === 'rush' && !String(ev.kind).startsWith('rush')) continue;
      addEv(ev);
    }
  } else if (Array.isArray(game?.plays)) {
    let seq = 0;
    for (const pe of game.plays) {
      if (pe.side !== side) continue;
      const low = String(pe.label || '').toLowerCase();
      if (low.includes('penalty') || low.includes('timeout') || low.includes('punt') || low.includes('safety')) {
        continue;
      }
      const isPass =
        low.includes('pass') || low.includes('incomplete') || low.includes('reception') || low.includes('air');
      if (filterMode === 'pass' && !isPass && Number(pe.points || 0) < 6) continue;
      if (filterMode === 'rush' && isPass) continue;
      const col = low.includes('left') ? 0 : low.includes('right') ? 2 : seq % 3;
      const row =
        Number(pe.points || 0) >= 6 || low.includes('deep') || low.includes('25')
          ? 0
          : low.includes('15') || low.includes('10') || isPass
            ? 1
            : 2;
      seq += 1;
      const kind =
        Number(pe.points || 0) >= 6
          ? isPass
            ? 'pass_td'
            : 'rush_td'
          : low.includes('incomplete')
            ? 'pass_inc'
            : isPass
              ? 'pass_comp'
              : 'rush';
      addEv({ side, zoneIndex: row * 3 + col, kind });
    }
  }

  let hotZoneIdx = -1;
  let bestScore = 0;
  for (let i = 0; i < 9; i++) {
    const sc = counts[i] * 2 + tds[i] * 3;
    if (sc > bestScore) {
      bestScore = sc;
      hotZoneIdx = i;
    }
  }

  const teamName = side === 'home' ? game?.homeName || 'Home' : game?.awayName || 'Away';
  let scoutingInsight = 'Tap any of the 9 field zones below to chart live pass & run tendencies!';
  if (hotZoneIdx >= 0 && totalPlays > 0) {
    const pct = Math.round((counts[hotZoneIdx] * 100) / totalPlays);
    const zName = zoneTitleWeb(hotZoneIdx);
    const row = Math.floor(hotZoneIdx / 3);
    const tip =
      row === 0
        ? `Roll deep safety help over ${zName}!`
        : row === 1
          ? `Drop curl/hook defender into ${zName}!`
          : `Tighten edge & box contain on ${zName}!`;
    scoutingInsight = `🔥 ${teamName} Hot Zone: ${zName} (${counts[hotZoneIdx]} plays, ${pct}%${
      tds[hotZoneIdx] ? `, ${tds[hotZoneIdx]} TD` : ''
    }) — ${tip}`;
  }

  return {
    counts,
    tds,
    completions,
    passAttempts,
    rushes,
    totalPlays,
    hotZoneIdx,
    scoutingInsight,
  };
}

export function drawWebSprayRadarCanvas(ctx, w, h, summary, teamName) {
  ctx.clearRect(0, 0, w, h);
  const bg = ctx.createLinearGradient(0, 0, 0, h);
  bg.addColorStop(0, '#0D2818');
  bg.addColorStop(0.5, '#153D25');
  bg.addColorStop(1, '#0E2A1A');
  ctx.fillStyle = bg;
  ctx.beginPath();
  ctx.roundRect(0, 0, w, h, 22);
  ctx.fill();

  const padX = w * 0.045;
  const gridTop = h * 0.12;
  const gridBot = h * 0.86;
  const gridW = w - padX * 2;
  const gridH = gridBot - gridTop;

  ctx.fillStyle = '#FCC934';
  ctx.font = `800 ${Math.max(15, Math.round(h * 0.045))}px "Barlow Condensed", sans-serif`;
  ctx.textAlign = 'left';
  ctx.fillText(`${String(teamName || 'OFFENSE').toUpperCase()} TENDENCY RADAR (${summary.totalPlays} PLAYS)`, padX, gridTop - 10);

  ctx.strokeStyle = 'rgba(255,255,255,0.16)';
  ctx.lineWidth = 1.5;
  for (let i = 0; i <= 6; i++) {
    const y = gridTop + (i / 6) * gridH;
    ctx.beginPath();
    ctx.moveTo(padX, y);
    ctx.lineTo(w - padX, y);
    ctx.stroke();
  }

  const maxCount = Math.max(1, ...summary.counts);
  const cellW = gridW / 3;
  const cellH = gridH / 3;

  for (let row = 0; row < 3; row++) {
    for (let col = 0; col < 3; col++) {
      const idx = row * 3 + col;
      const cx = padX + col * cellW + 4;
      const cy = gridTop + row * cellH + 4;
      const cw = cellW - 8;
      const ch = cellH - 8;

      const cnt = summary.counts[idx];
      const intensity = cnt === 0 ? 0 : cnt / maxCount;
      const isHot = idx === summary.hotZoneIdx && cnt > 0;

      ctx.fillStyle =
        cnt === 0
          ? 'rgba(11,20,29,0.22)'
          : isHot || intensity >= 0.72
            ? 'rgba(255,77,94,0.68)'
            : intensity >= 0.38
              ? 'rgba(245,179,36,0.62)'
              : 'rgba(52,211,153,0.55)';
      ctx.strokeStyle = isHot ? '#FCC934' : 'rgba(255,255,255,0.25)';
      ctx.lineWidth = isHot ? 2.8 : 1.2;
      ctx.beginPath();
      ctx.roundRect(cx, cy, cw, ch, 14);
      ctx.fill();
      ctx.stroke();

      ctx.fillStyle = 'rgba(255,255,255,0.86)';
      ctx.font = `700 ${Math.max(11, Math.round(cellH * 0.125))}px "Plus Jakarta Sans", sans-serif`;
      ctx.textAlign = 'center';
      const zLbl = `${row === 0 ? 'DEEP' : row === 1 ? 'MED' : 'SHORT'} ${WEB_ZONE_COLS[col]}`;
      ctx.fillText(zLbl, cx + cw * 0.5, cy + ch * 0.24);

      ctx.fillStyle = '#FFFFFF';
      ctx.font = `800 ${Math.max(20, Math.round(cellH * 0.3))}px "Barlow Condensed", sans-serif`;
      const mainVal =
        cnt === 0 ? '—' : `${cnt}${summary.totalPlays > 0 ? ` (${Math.round((cnt * 100) / summary.totalPlays)}%)` : ''}`;
      ctx.fillText(mainVal, cx + cw * 0.5, cy + ch * 0.6);

      if (cnt > 0) {
        const parts = [];
        if (summary.passAttempts[idx] > 0) parts.push(`${summary.completions[idx]}/${summary.passAttempts[idx]} Pass`);
        if (summary.rushes[idx] > 0) parts.push(`${summary.rushes[idx]} Run`);
        if (summary.tds[idx] > 0) parts.push(`${summary.tds[idx]} TD`);
        ctx.fillStyle = isHot ? '#FFF3C4' : '#D9E6F2';
        ctx.font = `700 ${Math.max(10, Math.round(cellH * 0.12))}px "Plus Jakarta Sans", sans-serif`;
        ctx.fillText(parts.join(' • '), cx + cw * 0.5, cy + ch * 0.86);
      }
    }
  }

  ctx.save();
  ctx.setLineDash([10, 6]);
  ctx.strokeStyle = '#56D4FF';
  ctx.lineWidth = 2.8;
  ctx.beginPath();
  ctx.moveTo(padX, gridBot + 5);
  ctx.lineTo(w - padX, gridBot + 5);
  ctx.stroke();
  ctx.restore();

  ctx.fillStyle = '#BAE6FD';
  ctx.font = `700 ${Math.max(12, Math.round(h * 0.033))}px "Plus Jakarta Sans", sans-serif`;
  ctx.textAlign = 'center';
  ctx.fillText('▲ LINE OF SCRIMMAGE (QB / RB BACKFIELD) ▲', w * 0.5, h - 10);
}

export function exportWebSprayRadarPng(summary, teamName) {
  const c = document.createElement('canvas');
  c.width = 1200;
  c.height = 900;
  const ctx = c.getContext('2d');
  drawWebSprayRadarCanvas(ctx, 1200, 900, summary, teamName);
  c.toBlob((blob) => {
    if (!blob) return;
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `SidelineFamily-TendencyRadar-${String(teamName || 'Team').replace(/[^A-Za-z0-9]+/g, '-')}.png`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 4000);
  }, 'image/png');
}

// ============================================================================
// PILLAR 4: VERTICAL 9:16 "GAME STORY" AUTO-RECAP VIDEO GENERATOR
// ============================================================================
function pickWebMvpPlayer(game, familyRoster) {
  let bestTag = '';
  let bestSide = (game.awayScore || 0) >= (game.homeScore || 0) ? 'away' : 'home';
  let bestPts = -1;
  const map = new Map();
  for (const pe of game.plays || []) {
    const tag = String(pe.player || '').trim();
    if (!tag) continue;
    const next = (map.get(tag) || 0) + Math.max(1, Number(pe.points || 0));
    map.set(tag, next);
    if (next > bestPts) {
      bestPts = next;
      bestTag = tag;
      bestSide = pe.side === 'home' ? 'home' : 'away';
    }
  }
  if (bestTag) {
    const match = (familyRoster || []).find((r) => bestTag.toLowerCase().includes(String(r.name || '').toLowerCase()));
    if (match) {
      return {
        name: match.name,
        jersey: match.jersey || '1',
        position: match.position || 'MVP',
        side: match.defaultSide === 'away' ? 'away' : 'home',
      };
    }
    const [rawName, rawNum] = bestTag.split('#');
    return {
      name: (rawName || 'Game MVP').trim(),
      jersey: String(rawNum || '1').replace(/[^0-9]/g, '') || '1',
      position: 'GAME MVP',
      side: bestSide,
    };
  }
  if (familyRoster?.[0]) {
    return {
      name: familyRoster[0].name,
      jersey: familyRoster[0].jersey || '1',
      position: familyRoster[0].position || 'STAR',
      side: familyRoster[0].defaultSide === 'away' ? 'away' : 'home',
    };
  }
  return {
    name: `${bestSide === 'away' ? game.awayName : game.homeName} MVP`,
    jersey: '1',
    position: 'CAPTAIN',
    side: bestSide,
  };
}

export function drawWebStoryReelFrame(
  ctx,
  w,
  h,
  frame,
  totalFrames,
  game,
  levelName,
  wpSeries,
  mvpCardStats,
  downDistStr,
  clockStr,
  periodShortStr
) {
  const awayCol = game.awayColor || '#C44D21';
  const homeCol = game.homeColor || '#1B5E3A';

  const bg = ctx.createLinearGradient(0, 0, w, h);
  bg.addColorStop(0, awayCol);
  bg.addColorStop(0.48, '#0A121B');
  bg.addColorStop(1, homeCol);
  ctx.fillStyle = bg;
  ctx.fillRect(0, 0, w, h);
  ctx.fillStyle = 'rgba(7, 12, 18, 0.62)';
  ctx.fillRect(0, 0, w, h);

  const s = w / 720;
  const scene = frame < 52 ? 0 : frame < 106 ? 1 : 2;
  const sceneFrac = scene === 0 ? frame / 52 : scene === 1 ? (frame - 52) / 54 : (frame - 106) / 54;

  // 3-Segment Story Progress Bar
  const barW = (w - 88 * s) / 3;
  for (let i = 0; i < 3; i++) {
    const bx = 32 * s + i * (barW + 12 * s);
    ctx.fillStyle = 'rgba(255,255,255,0.22)';
    ctx.beginPath();
    ctx.roundRect(bx, 24 * s, barW, 7 * s, 4 * s);
    ctx.fill();
    const fill = i < scene ? 1 : i === scene ? Math.min(1, sceneFrac) : 0;
    if (fill > 0) {
      ctx.fillStyle = '#FCC934';
      ctx.beginPath();
      ctx.roundRect(bx, 24 * s, barW * fill, 7 * s, 4 * s);
      ctx.fill();
    }
  }

  ctx.fillStyle = '#FCC934';
  ctx.font = `800 ${Math.round(20 * s)}px "Plus Jakarta Sans", sans-serif`;
  ctx.textAlign = 'center';
  ctx.fillText('SIDELINE FAMILY • 60-SECOND GAME STORY', w * 0.5, 74 * s);

  if (scene === 0) {
    const ease = Math.min(1, sceneFrac * 1.45);
    ctx.fillStyle = '#FFFFFF';
    ctx.font = `800 ${Math.round(38 * s)}px "Barlow Condensed", sans-serif`;
    ctx.fillText(String(game.title || 'GAMEDAY RECAP').toUpperCase().slice(0, 28), w * 0.5, 140 * s);
    ctx.fillStyle = '#B8C7D6';
    ctx.font = `700 ${Math.round(20 * s)}px "Plus Jakarta Sans", sans-serif`;
    ctx.fillText(`${String(levelName || '').toUpperCase()} • ${String(game.status || 'LIVE').toUpperCase()}`, w * 0.5, 176 * s);

    const drawTeamBox = (topY, name, col, score) => {
      ctx.fillStyle = col;
      ctx.beginPath();
      ctx.roundRect(46 * s, topY, w - 92 * s, 260 * s, 32 * s);
      ctx.fill();
      ctx.fillStyle = '#FFFFFF';
      ctx.textAlign = 'center';
      ctx.font = `800 ${Math.round(44 * s)}px "Barlow Condensed", sans-serif`;
      ctx.fillText(String(name || 'TEAM').toUpperCase().slice(0, 16), w * 0.5, topY + 86 * s);
      ctx.font = `800 ${Math.round(112 * s)}px "Barlow Condensed", sans-serif`;
      ctx.fillText(String(Math.round(score * ease)), w * 0.5, topY + 206 * s);
    };
    drawTeamBox(230 * s, game.awayName, awayCol, game.awayScore || 0);
    drawTeamBox(530 * s, game.homeName, homeCol, game.homeScore || 0);
  } else if (scene === 1) {
    ctx.fillStyle = '#FFFFFF';
    ctx.font = `800 ${Math.round(38 * s)}px "Barlow Condensed", sans-serif`;
    ctx.fillText('WIN PROBABILITY & KEY DRIVES', w * 0.5, 140 * s);

    const cx = 44 * s;
    const cy = 175 * s;
    const cw = w - 88 * s;
    const ch = 330 * s;
    ctx.fillStyle = 'rgba(13,22,32,0.9)';
    ctx.beginPath();
    ctx.roundRect(cx, cy, cw, ch, 26 * s);
    ctx.fill();

    const midY = cy + ch * 0.5;
    ctx.strokeStyle = 'rgba(255,255,255,0.22)';
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    ctx.moveTo(cx + 20 * s, midY);
    ctx.lineTo(cx + cw - 20 * s, midY);
    ctx.stroke();

    const totalPts = wpSeries.length;
    const vis = Math.max(2, Math.min(totalPts, Math.round(totalPts * Math.min(1, sceneFrac * 1.25))));
    if (totalPts >= 2) {
      ctx.strokeStyle = '#FCC934';
      ctx.lineWidth = 5.5 * s;
      ctx.beginPath();
      let lx = cx + 20 * s;
      let ly = midY;
      for (let i = 0; i < vis; i++) {
        const x = cx + 20 * s + (i / (totalPts - 1)) * (cw - 40 * s);
        const y = cy + 28 * s + wpSeries[i].homeWp * (ch - 56 * s);
        if (i === 0) ctx.moveTo(x, y);
        else ctx.lineTo(x, y);
        lx = x;
        ly = y;
      }
      ctx.stroke();
      ctx.fillStyle = '#FCC934';
      ctx.beginPath();
      ctx.arc(lx, ly, 8 * s, 0, Math.PI * 2);
      ctx.fill();
    }

    let py = 535 * s;
    let shown = 0;
    for (const pe of game.plays || []) {
      if (shown >= 3) break;
      if (Number(pe.points || 0) <= 0 && (game.plays || []).length > 3) continue;
      ctx.fillStyle = 'rgba(17,28,40,0.9)';
      ctx.beginPath();
      ctx.roundRect(44 * s, py, w - 88 * s, 108 * s, 20 * s);
      ctx.fill();
      ctx.fillStyle = '#FCC934';
      ctx.textAlign = 'left';
      ctx.font = `700 ${Math.round(20 * s)}px "Plus Jakarta Sans", sans-serif`;
      ctx.fillText(`${pe.periodLabel || ''} ${pe.time || ''} • ${String(pe.teamName || '').toUpperCase()}`, 68 * s, py + 38 * s);
      ctx.fillStyle = '#FFFFFF';
      ctx.font = `800 ${Math.round(28 * s)}px "Barlow Condensed", sans-serif`;
      ctx.fillText(
        `${pe.label || ''}${pe.player ? ` — ${pe.player}` : ''} (${pe.awayScore}-${pe.homeScore})`.slice(0, 36),
        68 * s,
        py + 80 * s
      );
      py += 122 * s;
      shown += 1;
    }
  } else {
    ctx.fillStyle = '#FCC934';
    ctx.textAlign = 'center';
    ctx.font = `800 ${Math.round(38 * s)}px "Barlow Condensed", sans-serif`;
    ctx.fillText('★ PLAYER OF THE GAME ★', w * 0.5, 136 * s);

    const cardW = 480 * s;
    const cardH = 676 * s;
    const offscreen = document.createElement('canvas');
    offscreen.width = 540;
    offscreen.height = 760;
    drawWebCollectorFoilCard(
      offscreen.getContext('2d'),
      540,
      760,
      mvpCardStats,
      null,
      false,
      -0.8 + sceneFrac * 1.6,
      -0.15
    );
    ctx.drawImage(offscreen, (w - cardW) * 0.5, 160 * s, cardW, cardH);
  }

  drawWebBurnedScorebug(ctx, w, h, game, downDistStr, clockStr, periodShortStr, false);
}

export function recordWebGameStoryVideo({
  canvas,
  game,
  savedGames,
  familyRoster,
  levelName,
  downDistStr,
  clockStr,
  periodShortStr,
  onProgress,
  onComplete,
}) {
  const ctx = canvas.getContext('2d');
  const wpSeries = computeWebWinProbSeries(game);
  const mvpPl = pickWebMvpPlayer(game, familyRoster);
  const mvpCard = computeWebAthleteCardStats(game, savedGames, mvpPl, levelName);
  const totalFrames = 160;
  let frame = 0;

  const stream = canvas.captureStream(20);
  const mp4Ok = typeof MediaRecorder !== 'undefined' && MediaRecorder.isTypeSupported?.('video/mp4');
  const mimeType = mp4Ok
    ? 'video/mp4'
    : MediaRecorder.isTypeSupported?.('video/webm;codecs=vp9')
      ? 'video/webm;codecs=vp9'
      : 'video/webm';
  const ext = mp4Ok ? 'mp4' : 'webm';
  const chunks = [];
  const recorder = new MediaRecorder(stream, { mimeType });
  recorder.ondataavailable = (ev) => {
    if (ev.data && ev.data.size > 0) chunks.push(ev.data);
  };
  recorder.onstop = () => {
    const blob = new Blob(chunks, { type: mimeType });
    onComplete?.(blob, ext);
  };
  recorder.start(200);

  const timer = setInterval(() => {
    drawWebStoryReelFrame(
      ctx,
      canvas.width,
      canvas.height,
      frame,
      totalFrames,
      game,
      levelName,
      wpSeries,
      mvpCard,
      downDistStr,
      clockStr,
      periodShortStr
    );
    frame += 1;
    onProgress?.(Math.min(99, Math.round((frame * 100) / totalFrames)));
    if (frame >= totalFrames) {
      clearInterval(timer);
      if (recorder.state !== 'inactive') recorder.stop();
    }
  }, 50);

  return () => {
    clearInterval(timer);
    if (recorder.state !== 'inactive') {
      try {
        recorder.stop();
      } catch {
        // Ignored
      }
    }
  };
}

export { shareOrDownloadVideoBlob };

// ============================================================================
// PILLAR 5: SEASON SCHEDULE, SNACK & CHAIN-GANG ROSTER + .ICS EXPORT
// ============================================================================
function isLegacyAutoSeededRow(row) {
  if (!row || typeof row !== 'object') return false;
  const snack = String(row.snackFamily || '');
  const note = String(row.carpoolNote || '');
  return (
    snack === 'Martinez Family (Oranges & Water)' ||
    snack === 'Cole Family (Gatorade & Pretzels)' ||
    snack === 'Garrett Family (Fruit & Granola)' ||
    snack === 'Open — Tap to Assign' ||
    note === 'Team Picture Day 9:00 AM'
  );
}

export function loadWebSeasonSchedule() {
  try {
    const raw = localStorage.getItem(KEY_WEB_SCHEDULE);
    if (raw) {
      const parsed = JSON.parse(raw);
      if (Array.isArray(parsed)) {
        const cleaned = parsed.filter((r) => !isLegacyAutoSeededRow(r));
        if (cleaned.length !== parsed.length) {
          localStorage.setItem(KEY_WEB_SCHEDULE, JSON.stringify(cleaned));
        }
        return cleaned;
      }
    }
  } catch {
    // Ignored
  }
  return [];
}

export function saveWebSeasonSchedule(list) {
  try {
    localStorage.setItem(KEY_WEB_SCHEDULE, JSON.stringify(Array.isArray(list) ? list : []));
  } catch {
    // Ignored
  }
}

export function buildWebGroupChatDutyText(myTeamName, schedule) {
  if (!Array.isArray(schedule) || schedule.length === 0) {
    return `${myTeamName} — No scheduled games added yet.`;
  }
  const lines = [`🏈 ${myTeamName} — Season Schedule & Family Sideline Duties`];
  for (const w of schedule) {
    lines.push(
      `\n• Wk ${w.weekNumber} (${w.dateIso} @ ${w.kickoffTime}): ${w.isHome ? 'vs' : '@'} ${w.opponentName} — ${w.fieldLocation}`
    );
    if (w.snackFamily) lines.push(`   🍊 Halftime Snacks: ${w.snackFamily}`);
    if (w.chainGangCrew) lines.push(`   ⛓ Chain Gang: ${w.chainGangCrew}`);
    if (w.carpoolNote) lines.push(`   🚗 Note: ${w.carpoolNote}`);
  }
  return lines.join('\n');
}

function escapeIcsText(raw) {
  return String(raw || '')
    .replace(/\\/g, '\\\\')
    .replace(/;/g, '\\;')
    .replace(/,/g, '\\,')
    .replace(/\n/g, '\\n');
}

export function downloadWebSeasonIcs(myTeamName, divisionName, schedule) {
  if (!Array.isArray(schedule) || schedule.length === 0) return;
  const pad2 = (n) => String(n).padStart(2, '0');
  const fmtLocal = (d) =>
    `${d.getFullYear()}${pad2(d.getMonth() + 1)}${pad2(d.getDate())}T${pad2(d.getHours())}${pad2(d.getMinutes())}00`;
  const stamp = new Date().toISOString().replace(/[-:]/g, '').replace(/\.\d+Z$/, 'Z');

  const lines = [
    'BEGIN:VCALENDAR',
    'VERSION:2.0',
    'PRODID:-//Sideline Family Football//Season Schedule v4.4//EN',
    'CALSCALE:GREGORIAN',
    'METHOD:PUBLISH',
    `X-WR-CALNAME:${escapeIcsText(`${myTeamName} Football`)}`,
  ];

  for (const e of schedule) {
    const [yr, mo, dy] = String(e.dateIso || '2026-12-20')
      .split('-')
      .map((v) => Number(v) || 1);
    const [hr, mn] = String(e.kickoffTime || '10:00')
      .split(':')
      .map((v) => Number(v) || 0);
    const start = new Date(yr, Math.max(0, mo - 1), dy, hr, mn, 0);
    const end = new Date(start.getTime() + 105 * 60 * 1000);
    const summary = `Wk ${e.weekNumber}: ${e.isHome ? `${myTeamName} vs ${e.opponentName}` : `${myTeamName} @ ${e.opponentName}`}`;
    const descParts = [`Division: ${divisionName}`];
    if (e.snackFamily) descParts.push(`Halftime Snacks: ${e.snackFamily}`);
    if (e.chainGangCrew) descParts.push(`Chain Gang Crew: ${e.chainGangCrew}`);
    if (e.carpoolNote) descParts.push(`Sideline Note: ${e.carpoolNote}`);
    descParts.push('Scored with Sideline Family Football');

    lines.push(
      'BEGIN:VEVENT',
      `UID:sideline-wk${e.weekNumber}-${String(e.dateIso).replace(/[^0-9]/g, '')}@sidelinefamily.com`,
      `DTSTAMP:${stamp}`,
      `DTSTART:${fmtLocal(start)}`,
      `DTEND:${fmtLocal(end)}`,
      `SUMMARY:${escapeIcsText(summary)}`,
      `LOCATION:${escapeIcsText(e.fieldLocation)}`,
      `DESCRIPTION:${descParts.map(escapeIcsText).join('\\n')}`,
      'BEGIN:VALARM',
      'TRIGGER:-PT60M',
      'ACTION:DISPLAY',
      'DESCRIPTION:Football Kickoff in 60 Minutes!',
      'END:VALARM',
      'END:VEVENT'
    );
  }
  lines.push('END:VCALENDAR');

  const blob = new Blob([lines.join('\r\n')], { type: 'text/calendar;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = 'SidelineFamily-SeasonSchedule.ics';
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 4000);
}

/**
 * Generates an RFC 5545 METHOD:CANCEL (.ics) file targeting every UID previously exported by
 * Sideline Family (both any current schedule rows and the legacy pre-seeded Saturday dates) so
 * importing/opening it in Google Calendar cancels matching UID events.
 */
export function downloadWebCancelSeasonIcs(myTeamName = 'Football', currentSchedule = []) {
  const stamp = new Date().toISOString().replace(/[-:]/g, '').replace(/\.\d+Z$/, 'Z');
  const lines = [
    'BEGIN:VCALENDAR',
    'VERSION:2.0',
    'PRODID:-//Sideline Family Football//Calendar Cleanup v4.4//EN',
    'CALSCALE:GREGORIAN',
    'METHOD:CANCEL',
  ];

  const targets = new Map();
  for (const e of currentSchedule || []) {
    const cleanDate = String(e.dateIso || '').replace(/[^0-9]/g, '');
    if (cleanDate.length === 8) {
      const uid = `sideline-wk${e.weekNumber}-${cleanDate}@sidelinefamily.com`;
      targets.set(uid, cleanDate);
    }
  }

  // Also include every Saturday across Dec 2026 - Feb 2027 for Weeks 1..4 where legacy starter rows exported
  const base = new Date(2026, 11, 5); // Dec 5, 2026 Saturday
  const pad2 = (n) => String(n).padStart(2, '0');
  for (let s = 0; s < 12; s += 1) {
    const d = new Date(base.getTime());
    d.setDate(base.getDate() + s * 7);
    const ymd = `${d.getFullYear()}${pad2(d.getMonth() + 1)}${pad2(d.getDate())}`;
    for (let wk = 1; wk <= 4; wk += 1) {
      const uid = `sideline-wk${wk}-${ymd}@sidelinefamily.com`;
      if (!targets.has(uid)) targets.set(uid, ymd);
    }
  }

  for (const [uid, ymd] of targets.entries()) {
    lines.push(
      'BEGIN:VEVENT',
      `UID:${uid}`,
      'SEQUENCE:99',
      'STATUS:CANCELLED',
      `DTSTAMP:${stamp}`,
      `DTSTART:${ymd}T100000`,
      `DTEND:${ymd}T114500`,
      `SUMMARY:${escapeIcsText(`CANCELLED: ${myTeamName} Schedule Event`)}`,
      'END:VEVENT'
    );
  }
  lines.push('END:VCALENDAR');

  const blob = new Blob([lines.join('\r\n')], { type: 'text/calendar;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = 'SidelineFamily-RemoveCalendarEvents.ics';
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 4000);
}

