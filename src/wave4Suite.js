/**
 * Wave 4 Pro Flagship Suite (v3.9.0 — Web Companion Module):
 * - Pillar 2: Madden / Romo Film-Room Telestrator Chalk Renderer & 0.5x Slow-Mo Badge
 * - Pillar 3: Live Win-Probability Engine, Dual-Team Next-Gen Stats SVG Curve & Division-Aware 4th-Down Analytics Coach
 * - Pillar 4: Interactive 3D-Tiltable Holographic Foil Athlete Trading Cards (Front/Back Flip, Custom Photo or Varsity Jersey Art, 1080x1520 PNG Export)
 */

function escapeHtml(raw) {
  return String(raw ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

// ============================================================================
// PILLAR 2: COACH'S FILM-ROOM TELESTRATOR CHALK OVERLAY
// ============================================================================
export const TELESTRATOR_COLORS = [
  { id: 'yellow', hex: '#FCC934', label: 'Madden Yellow' },
  { id: 'cyan', hex: '#56D4FF', label: 'Pass Cyan' },
  { id: 'red', hex: '#FF4D5E', label: 'Blitz Red' },
];

export function drawWebTelestratorStrokes(ctx, w, h, strokes) {
  if (!ctx || !Array.isArray(strokes) || strokes.length === 0) return;
  const strokePx = Math.max(4.5, w * 0.012);

  for (const st of strokes) {
    if (!st || !Array.isArray(st.points) || st.points.length < 2) continue;
    const color = st.color || '#FCC934';
    ctx.save();
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';

    const drawShape = (isGlow) => {
      ctx.lineWidth = isGlow ? strokePx * 2.2 : strokePx;
      ctx.strokeStyle = isGlow ? 'rgba(0,0,0,0.52)' : color;

      if (st.tool === 'circle') {
        const p0 = st.points[0];
        const p1 = st.points[st.points.length - 1];
        const cx = ((p0[0] + p1[0]) * 0.5) * w;
        const cy = ((p0[1] + p1[1]) * 0.5) * h;
        const rx = Math.max(14, Math.abs(p1[0] - p0[0]) * w * 0.5);
        const ry = Math.max(14, Math.abs(p1[1] - p0[1]) * h * 0.5);
        ctx.beginPath();
        ctx.ellipse(cx, cy, rx, ry, 0, 0, Math.PI * 2);
        if (!isGlow) {
          ctx.fillStyle = `${color}26`;
          ctx.fill();
        }
        ctx.stroke();
      } else {
        ctx.beginPath();
        ctx.moveTo(st.points[0][0] * w, st.points[0][1] * h);
        for (let i = 1; i < st.points.length; i++) {
          ctx.lineTo(st.points[i][0] * w, st.points[i][1] * h);
        }
        ctx.stroke();

        if (st.tool === 'arrow') {
          const end = st.points[st.points.length - 1];
          const prev = st.points[Math.max(0, st.points.length - 4)];
          const ex = end[0] * w;
          const ey = end[1] * h;
          const dx = ex - prev[0] * w;
          const dy = ey - prev[1] * h;
          if (Math.hypot(dx, dy) > 4) {
            const ang = Math.atan2(dy, dx);
            const headLen = strokePx * 3.4;
            const wing = (29 * Math.PI) / 180;
            ctx.beginPath();
            ctx.moveTo(ex - headLen * Math.cos(ang - wing), ey - headLen * Math.sin(ang - wing));
            ctx.lineTo(ex, ey);
            ctx.lineTo(ex - headLen * Math.cos(ang + wing), ey - headLen * Math.sin(ang + wing));
            ctx.stroke();
          }
        }
      }
    };

    drawShape(true);
    drawShape(false);
    ctx.restore();
  }
}

export function drawWebFilmRoomBadge(ctx, w, slowMoActive, hasTelestrator) {
  if (!ctx || (!slowMoActive && !hasTelestrator)) return;
  const tag =
    slowMoActive && hasTelestrator
      ? '0.5× SLOW-MO • TELESTRATOR'
      : slowMoActive
        ? '0.5× SLOW-MO REPLAY'
        : 'COACH TELESTRATOR';
  ctx.save();
  ctx.font = '800 12px "Plus Jakarta Sans", sans-serif';
  const tw = ctx.measureText(tag).width + 24;
  const pad = w * 0.04;
  const bx = w - pad - tw;
  const by = pad;
  ctx.fillStyle = 'rgba(16, 25, 36, 0.9)';
  ctx.strokeStyle = '#FCC934';
  ctx.lineWidth = 1.6;
  ctx.beginPath();
  ctx.roundRect(bx, by, tw, 30, 15);
  ctx.fill();
  ctx.stroke();
  ctx.fillStyle = '#FCC934';
  ctx.textAlign = 'center';
  ctx.textBaseline = 'middle';
  ctx.fillText(tag, bx + tw * 0.5, by + 15.5);
  ctx.restore();
}

// ============================================================================
// PILLAR 3: LIVE WIN-PROBABILITY ENGINE & DIVISION-AWARE 4TH-DOWN COACH
// ============================================================================
export function computeSituationalHomeWinProbWeb({
  awayScore = 0,
  homeScore = 0,
  period = 1,
  totalPeriods = 4,
  periodMinutes = 12,
  clockSeconds = 720,
  possession = 'away',
  down = 1,
  yardsToGo = 10,
  ballOn = 25,
  fieldLength = 100,
  status = 'live',
}) {
  const diff = Number(homeScore) - Number(awayScore);
  if (status === 'final') {
    if (diff > 0) return 0.995;
    if (diff < 0) return 0.005;
    return 0.5;
  }
  const totalRegSec = Math.max(120, Number(totalPeriods || 4) * Math.max(1, Number(periodMinutes || 12)) * 60);
  let remRatio = 0.06;
  if (period <= totalPeriods) {
    const afterPeriods = Math.max(0, totalPeriods - period);
    const remSec = Math.max(0, Number(clockSeconds || 0)) + afterPeriods * Math.max(1, Number(periodMinutes || 12)) * 60;
    remRatio = Math.max(0.03, Math.min(1, remSec / totalRegSec));
  }

  const safeLen = Math.max(40, Number(fieldLength || 100));
  const offDistFromOwn = possession === 'home' ? safeLen - Number(ballOn || 25) : Number(ballOn || 25);
  const fieldFrac = Math.max(0, Math.min(1, offDistFromOwn / safeLen));
  const downFactor = down === 1 ? 1.0 : down === 2 ? 0.78 : down === 3 ? 0.48 : 0.18;
  const distPenalty = Math.min(0.45, Math.max(0, (Number(yardsToGo || 10) - 5) * 0.03));
  const expPossPts = (0.75 + fieldFrac * 3.1) * Math.max(0.1, downFactor - distPenalty);
  const signedPoss = possession === 'home' ? expPossPts : -expPossPts;

  const effDiff = diff + signedPoss * (0.45 + 0.55 * (1 - remRatio));
  const leverage = 0.21 / Math.sqrt(Math.max(0.045, remRatio));
  const p = 1 / (1 + Math.exp(-effDiff * leverage));
  return Math.max(0.005, Math.min(0.995, p));
}

function parseWebClockSeconds(clockStr, fallback) {
  if (!clockStr || typeof clockStr !== 'string' || !clockStr.includes(':')) return fallback;
  const [m, s] = clockStr.split(':').map((n) => Number(n) || 0);
  return m * 60 + s;
}

export function computeWebWinProbSeries(game) {
  const series = [{ idx: 0, homeWp: 0.5, awayWp: 0.5, label: 'Kickoff • 50%', scoring: false }];
  if (!game) return series;
  const plays = Array.isArray(game.plays) ? game.plays : [];
  let step = 1;
  for (let i = plays.length - 1; i >= 0; i--) {
    const pe = plays[i];
    const pLbl = String(pe.period || pe.periodLabel || '1').toUpperCase();
    const pNum = pLbl.includes('OT') ? (game.totalPeriods || 4) + 1 : Math.max(1, Number(pLbl.replace(/[^0-9]/g, '')) || 1);
    const clk = parseWebClockSeconds(pe.clock || pe.time, (game.periodMinutes || 12) * 30);
    const pts = Number(pe.points || 0);
    const nextPoss = pts >= 6 ? (pe.side === 'away' ? 'home' : 'away') : pe.side || 'away';
    const homeWp = computeSituationalHomeWinProbWeb({
      awayScore: pe.awayScore ?? game.awayScore,
      homeScore: pe.homeScore ?? game.homeScore,
      period: pNum,
      totalPeriods: game.totalPeriods,
      periodMinutes: game.periodMinutes,
      clockSeconds: clk,
      possession: nextPoss,
      down: 1,
      yardsToGo: 10,
      ballOn: (game.fieldLength || 100) / 2,
      fieldLength: game.fieldLength,
      status: 'live',
    });
    series.push({
      idx: step++,
      homeWp,
      awayWp: 1 - homeWp,
      label: `${pe.teamName || ''} ${pe.label || ''}`.trim(),
      scoring: pts > 0,
    });
  }

  const liveHomeWp = computeSituationalHomeWinProbWeb({
    awayScore: game.awayScore,
    homeScore: game.homeScore,
    period: game.period,
    totalPeriods: game.totalPeriods,
    periodMinutes: game.periodMinutes,
    clockSeconds: game.clockSeconds,
    possession: game.possession,
    down: game.down,
    yardsToGo: game.yardsToGo,
    ballOn: game.ballOn,
    fieldLength: game.fieldLength,
    status: game.status,
  });
  series.push({
    idx: step,
    homeWp: liveHomeWp,
    awayWp: 1 - liveHomeWp,
    label: 'Current Situation',
    scoring: false,
  });
  return series;
}

export function renderWebWinProbSvg(game, series) {
  const pts = Array.isArray(series) && series.length >= 2 ? series : computeWebWinProbSeries(game);
  const w = 520;
  const h = 158;
  const padL = 16;
  const padR = 16;
  const padT = 26;
  const padB = 24;
  const plotW = w - padL - padR;
  const plotH = h - padT - padB;
  const midY = padT + plotH * 0.5;

  const latest = pts[pts.length - 1];
  const awayPct = (latest.awayWp * 100).toFixed(1);
  const homePct = (latest.homeWp * 100).toFixed(1);
  const awayCol = escapeHtml(game?.awayColor || '#C44D21');
  const homeCol = escapeHtml(game?.homeColor || '#1B5E3A');
  const leadCol = latest.awayWp >= 0.5 ? awayCol : homeCol;

  const coords = pts.map((pt, idx) => {
    const x = padL + (idx / Math.max(1, pts.length - 1)) * plotW;
    const y = padT + pt.homeWp * plotH;
    return { x, y, scoring: pt.scoring, isLast: idx === pts.length - 1 };
  });

  const lineD = coords.map((c, i) => `${i === 0 ? 'M' : 'L'}${c.x.toFixed(1)},${c.y.toFixed(1)}`).join(' ');
  const areaD = `M${coords[0].x.toFixed(1)},${midY.toFixed(1)} `
    + coords.map((c) => `L${c.x.toFixed(1)},${c.y.toFixed(1)}`).join(' ')
    + ` L${coords[coords.length - 1].x.toFixed(1)},${midY.toFixed(1)} Z`;

  const dots = coords
    .filter((c) => c.scoring || c.isLast)
    .map(
      (c) =>
        `<circle cx="${c.x.toFixed(1)}" cy="${c.y.toFixed(1)}" r="${c.isLast ? '4.8' : '3.2'}" fill="${
          c.isLast ? '#FCC934' : '#FFFFFF'
        }" />`
    )
    .join('');

  return `
    <svg viewBox="0 0 ${w} ${h}" style="width:100%;height:auto;border-radius:16px;background:linear-gradient(180deg, rgba(14,22,31,0.96), rgba(10,16,24,0.96));display:block;" role="img" aria-label="Live Win Probability Curve">
      <line x1="${padL}" y1="${midY}" x2="${w - padR}" y2="${midY}" stroke="rgba(255,255,255,0.22)" stroke-width="1.3" stroke-dasharray="6 5" />
      <text x="${padL}" y="17" fill="#F8FAFC" font-size="11.5" font-weight="800" font-family="Barlow Condensed, sans-serif" letter-spacing="0.6">
        ${escapeHtml((game?.awayName || 'AWAY').toUpperCase())} ${awayPct}%
      </text>
      <text x="${w - padR}" y="${h - 7}" text-anchor="end" fill="#F8FAFC" font-size="11.5" font-weight="800" font-family="Barlow Condensed, sans-serif" letter-spacing="0.6">
        ${escapeHtml((game?.homeName || 'HOME').toUpperCase())} ${homePct}%
      </text>
      <path d="${areaD}" fill="${leadCol}" fill-opacity="0.24" />
      <path d="${lineD}" fill="none" stroke="${leadCol}" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round" />
      ${dots}
    </svg>
  `;
}

export function evaluateWebFourthDownCoach(game, levelSpec, windMph = 0, inNoRunZone = false) {
  const offHome = game.possession === 'home';
  const oppSide = offHome ? 'away' : 'home';
  const fieldLen = Math.max(40, Number(game.fieldLength || 100));
  const distToGoal = offHome ? Number(game.ballOn || 25) : fieldLen - Number(game.ballOn || 25);
  const ytg = Math.max(1, Number(game.yardsToGo || 10));

  let baseConv =
    ytg <= 1 ? 0.73 : ytg <= 2 ? 0.63 : ytg <= 4 ? 0.52 : ytg <= 7 ? 0.41 : ytg <= 10 ? 0.31 : ytg <= 15 ? 0.21 : 0.14;
  if (inNoRunZone) baseConv *= 0.88;

  let tdPts = 6;
  let fgPts = 0;
  for (const sp of levelSpec?.scoringPlays || []) {
    if (sp.isTD) tdPts = sp.points;
    const idLow = String(sp.id || '').toLowerCase();
    const lblLow = String(sp.label || '').toLowerCase();
    if (!sp.isTD && (idLow.includes('fg') || lblLow.includes('field goal'))) {
      fgPts = Math.max(fgPts, Number(sp.points || 3));
    }
  }

  let wpConvert;
  if (ytg >= distToGoal) {
    const nextAw = offHome ? game.awayScore : game.awayScore + tdPts + 1;
    const nextHm = offHome ? game.homeScore + tdPts + 1 : game.homeScore;
    const hWp = computeSituationalHomeWinProbWeb({
      ...game,
      awayScore: nextAw,
      homeScore: nextHm,
      clockSeconds: Math.max(0, game.clockSeconds - 8),
      possession: oppSide,
      down: 1,
      yardsToGo: 10,
      ballOn: fieldLen / 2,
    });
    wpConvert = offHome ? hWp : 1 - hWp;
  } else {
    const newSpot = offHome ? Math.max(1, game.ballOn - ytg) : Math.min(fieldLen - 1, game.ballOn + ytg);
    const hWp = computeSituationalHomeWinProbWeb({
      ...game,
      clockSeconds: Math.max(0, game.clockSeconds - 8),
      down: 1,
      yardsToGo: Math.min(10, Math.max(1, distToGoal - ytg)),
      ballOn: newSpot,
    });
    wpConvert = offHome ? hWp : 1 - hWp;
  }

  const failSpot = levelSpec?.id === 'bayfl_flag' ? (oppSide === 'away' ? 10 : fieldLen - 10) : game.ballOn;
  const hWpFail = computeSituationalHomeWinProbWeb({
    ...game,
    clockSeconds: Math.max(0, game.clockSeconds - 8),
    possession: oppSide,
    down: 1,
    yardsToGo: 10,
    ballOn: failSpot,
  });
  const wpFail = offHome ? hWpFail : 1 - hWpFail;
  const goWp = baseConv * wpConvert + (1 - baseConv) * wpFail;

  const isWalkOffDiv = ['bayfl_mighty_mites', 'bayfl_mites', 'bayfl_midgets'].includes(levelSpec?.id);
  let puntLabel = 'PUNT';
  let puntNet = 34;
  if (isWalkOffDiv) {
    if (distToGoal <= 40) {
      puntLabel = 'PUNT (Walk-Off Blocked ≤Opp 40)';
      puntNet = Math.min(20, Math.max(8, distToGoal - 12));
    } else {
      puntLabel = 'WALK-OFF PUNT (+20 YD)';
      puntNet = 20;
    }
  } else if (levelSpec?.id === 'bayfl_flag' || levelSpec?.noRunZones || fieldLen <= 50) {
    puntLabel = 'COACH / FLAG PUNT';
    puntNet = Math.max(10, Math.min(25, Math.floor(distToGoal / 2)));
  } else {
    const drag = Math.max(0, Math.floor((windMph - 10) / 3));
    puntNet = Math.max(15, Math.min(37 - drag, distToGoal - 15));
  }
  const puntSpot = offHome ? Math.max(5, game.ballOn - puntNet) : Math.min(fieldLen - 5, game.ballOn + puntNet);
  const hWpPunt = computeSituationalHomeWinProbWeb({
    ...game,
    clockSeconds: Math.max(0, game.clockSeconds - 10),
    possession: oppSide,
    down: 1,
    yardsToGo: 10,
    ballOn: puntSpot,
  });
  const puntWp = offHome ? hWpPunt : 1 - hWpPunt;

  const fgAllowed = fgPts > 0;
  const kickDist = distToGoal + (fieldLen >= 80 ? 17 : 10);
  let fgMake = 0;
  let fgWp = 0;
  const fgLabel = fgAllowed ? `FIELD GOAL (${kickDist} YD • +${fgPts})` : 'FG N/A (No Kick Rule)';
  if (fgAllowed) {
    fgMake =
      kickDist <= 27 ? 0.88 : kickDist <= 35 ? 0.76 : kickDist <= 43 ? 0.61 : kickDist <= 51 ? 0.44 : kickDist <= 57 ? 0.24 : 0.07;
    const idStr = String(levelSpec?.id || '');
    if (idStr.includes('youth') || idStr.includes('peewee') || idStr.startsWith('bayfl_')) {
      fgMake *= kickDist > 34 ? 0.35 : 0.72;
    } else if (idStr.includes('hs')) {
      fgMake *= kickDist > 45 ? 0.58 : 0.86;
    }
    if (windMph >= 12) {
      fgMake *= Math.max(0.55, 1 - (windMph - 10) * 0.022);
    }
    fgMake = Math.max(0.02, Math.min(0.95, fgMake));
    const fgAw = offHome ? game.awayScore : game.awayScore + fgPts;
    const fgHm = offHome ? game.homeScore + fgPts : game.homeScore;
    const hWpMake = computeSituationalHomeWinProbWeb({
      ...game,
      awayScore: fgAw,
      homeScore: fgHm,
      clockSeconds: Math.max(0, game.clockSeconds - 6),
      possession: oppSide,
      down: 1,
      yardsToGo: 10,
      ballOn: fieldLen / 2,
    });
    const wpMake = offHome ? hWpMake : 1 - hWpMake;
    fgWp = fgMake * wpMake + (1 - fgMake) * wpFail;
  }

  let best = 'GO FOR IT';
  let bestWp = goWp;
  let secondWp = puntWp;
  if (puntWp > bestWp) {
    secondWp = bestWp;
    bestWp = puntWp;
    best = puntLabel;
  }
  if (fgAllowed) {
    if (fgWp > bestWp) {
      secondWp = bestWp;
      bestWp = fgWp;
      best = `FIELD GOAL (${kickDist} YD)`;
    } else if (fgWp > secondWp) {
      secondWp = fgWp;
    }
  }
  const edgePct = Math.max(0.1, (bestWp - secondWp) * 100);
  const offName = offHome ? game.homeName : game.awayName;
  const nrzTag = inNoRunZone ? ' [5-Yd No-Run Zone: Pass Only]' : '';
  const windTag = windMph >= 12 && fgAllowed ? ` • ${windMph} mph wind factored` : '';

  return {
    recommendedAction: best,
    recommendedWpPct: bestWp * 100,
    edgePct,
    goWinProbPct: goWp * 100,
    goConversionPct: baseConv * 100,
    puntWinProbPct: puntWp * 100,
    puntLabel,
    fgAllowed,
    fgWinProbPct: fgWp * 100,
    fgMakePct: fgMake * 100,
    fgLabel,
    rationale: `${offName}${nrzTag}${windTag} — ${best} adds +${edgePct.toFixed(1)}% Win Prob.`,
  };
}

// ============================================================================
// PILLAR 4: HOLOGRAPHIC FOIL ATHLETE DIGITAL TRADING CARDS
// ============================================================================
export function computeWebAthleteCardStats(game, savedGames, player, levelName = 'Football') {
  const name = player?.name?.trim() || 'Family MVP';
  const jersey = String(player?.jersey ?? '1').trim() || '1';
  const position = String(player?.position || 'ATH').trim().toUpperCase();
  const side = player?.side === 'away' ? 'away' : 'home';
  const teamName = side === 'away' ? game.awayName : game.homeName;
  const teamColor = side === 'away' ? game.awayColor : game.homeColor;

  let tds = 0;
  let pts = 0;
  let highlights = 0;
  let latestMoment = '';
  const nameLow = name.toLowerCase();

  const pool = [game, ...(Array.isArray(savedGames) ? savedGames : [])];
  const seenIds = new Set();
  for (const g of pool) {
    if (!g) continue;
    const gid = g.id || g.title;
    if (gid && seenIds.has(gid) && g !== game) continue;
    if (gid) seenIds.add(gid);
    for (const pe of g.plays || []) {
      const pStr = String(pe.player || '').toLowerCase();
      if (pStr && pStr.includes(nameLow)) {
        const pVal = Math.max(0, Number(pe.points || 0));
        pts += pVal;
        if (pVal >= 6) tds += 1;
        highlights += 1;
        if (!latestMoment) {
          latestMoment = `${pe.label || 'Highlight'} (${pe.period || pe.periodLabel || 'Q1'} ${pe.clock || pe.time || ''})`.trim();
        }
      }
    }
  }

  let snaps = highlights;
  const snapMap = game?.playerSnaps || {};
  for (const [k, v] of Object.entries(snapMap)) {
    if (k.toLowerCase().includes(nameLow)) {
      snaps = Math.max(snaps, Number(v) || 0);
    }
  }

  const archetype =
    tds >= 2
      ? 'ENDZONE BREAKER'
      : position.includes('QB')
        ? 'FIELD GENERAL'
        : snaps >= 6
          ? 'IRONMAN SNAP LEADER'
          : highlights >= 1
            ? 'CLUTCH PLAYMAKER'
            : 'ALL-PURPOSE VARSITY STAR';

  const scoutingNote = latestMoment
    ? `Signature Moment: ${latestMoment} for ${teamName} in ${levelName} play.`
    : `Official ${teamName} standout in ${levelName}. Ready to make game-changing plays on every snap!`;

  return {
    playerName: name,
    jersey,
    position,
    side,
    teamName,
    teamColor: teamColor || '#1B5E3A',
    divisionLabel: levelName,
    touchdowns: tds,
    totalPoints: pts,
    highlightPlays: highlights,
    snapsPlayed: snaps,
    archetype,
    scoutingNote,
  };
}

export function drawWebCollectorFoilCard(ctx, w, h, st, photoImg = null, isBack = false, tiltX = 0.2, tiltY = -0.15) {
  const s = w / 1080;
  const teamCol = st.teamColor || '#1B5E3A';

  ctx.clearRect(0, 0, w, h);

  // 1. Outer Metallic Chrome Foil Border
  const shift = (tiltX + 1) * 0.22;
  const foilGrad = ctx.createLinearGradient(w * shift, 0, w * (0.75 + shift), h);
  foilGrad.addColorStop(0, '#E2E8F0');
  foilGrad.addColorStop(0.2, '#FCC934');
  foilGrad.addColorStop(0.42, '#56D4FF');
  foilGrad.addColorStop(0.62, '#E879F9');
  foilGrad.addColorStop(0.82, '#5CE085');
  foilGrad.addColorStop(1, '#F8FAFC');
  ctx.fillStyle = foilGrad;
  ctx.beginPath();
  ctx.roundRect(6 * s, 6 * s, w - 12 * s, h - 12 * s, 56 * s);
  ctx.fill();

  // 2. Dark Obsidian Inner Body
  const pad = 34 * s;
  const bodyGrad = ctx.createLinearGradient(0, pad, 0, h - pad);
  bodyGrad.addColorStop(0, teamCol);
  bodyGrad.addColorStop(0.32, '#0D1622');
  bodyGrad.addColorStop(1, '#090E15');
  ctx.fillStyle = bodyGrad;
  ctx.beginPath();
  ctx.roundRect(pad, pad, w - pad * 2, h - pad * 2, 42 * s);
  ctx.fill();

  if (!isBack) {
    // Header
    ctx.fillStyle = '#FCC934';
    ctx.font = `800 ${Math.round(25 * s)}px "Plus Jakarta Sans", sans-serif`;
    ctx.textAlign = 'center';
    ctx.fillText('SIDELINE CHROME • COLLECTOR EDITION', w * 0.5, 92 * s);

    // Portrait Window
    const ax = 74 * s;
    const ay = 120 * s;
    const aw = w - 148 * s;
    const ah = h - 530 * s;
    ctx.save();
    ctx.beginPath();
    ctx.roundRect(ax, ay, aw, ah, 34 * s);
    ctx.clip();

    const pGrad = ctx.createLinearGradient(ax, ay, ax + aw, ay + ah);
    pGrad.addColorStop(0, '#101D2A');
    pGrad.addColorStop(0.55, teamCol);
    pGrad.addColorStop(1, '#080D14');
    ctx.fillStyle = pGrad;
    ctx.fillRect(ax, ay, aw, ah);

    if (photoImg && photoImg.width > 0) {
      const sc = Math.max(aw / photoImg.width, ah / photoImg.height);
      const dw = photoImg.width * sc;
      const dh = photoImg.height * sc;
      ctx.drawImage(photoImg, ax + (aw - dw) * 0.5, ay + (ah - dh) * 0.5, dw, dh);
    } else {
      // Varsity Helmet & Jersey Silhouette
      const cx = w * 0.5;
      const headCy = ay + ah * 0.3;
      const headR = 116 * s;
      ctx.fillStyle = teamCol;
      ctx.beginPath();
      ctx.arc(cx, headCy, headR, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = 'rgba(255,255,255,0.45)';
      ctx.lineWidth = 5 * s;
      ctx.stroke();

      ctx.fillStyle = '#FCC934';
      ctx.beginPath();
      ctx.roundRect(cx - 13 * s, headCy - headR, 26 * s, 96 * s, 8 * s);
      ctx.fill();

      ctx.fillStyle = 'rgba(10,16,24,0.88)';
      ctx.beginPath();
      ctx.roundRect(cx - 74 * s, headCy - 12 * s, 148 * s, 64 * s, 22 * s);
      ctx.fill();

      // Jersey Torso
      const shTop = headCy + headR * 0.8;
      ctx.fillStyle = teamCol;
      ctx.beginPath();
      ctx.moveTo(cx - 275 * s, shTop + 65 * s);
      ctx.quadraticCurveTo(cx - 240 * s, shTop - 10 * s, cx - 90 * s, shTop);
      ctx.lineTo(cx, shTop + 34 * s);
      ctx.lineTo(cx + 90 * s, shTop);
      ctx.quadraticCurveTo(cx + 240 * s, shTop - 10 * s, cx + 275 * s, shTop + 65 * s);
      ctx.lineTo(cx + 305 * s, ay + ah);
      ctx.lineTo(cx - 305 * s, ay + ah);
      ctx.closePath();
      ctx.fill();
      ctx.strokeStyle = 'rgba(255,255,255,0.3)';
      ctx.lineWidth = 4 * s;
      ctx.stroke();

      ctx.fillStyle = '#FFFFFF';
      ctx.font = `800 ${Math.round(225 * s)}px "Barlow Condensed", sans-serif`;
      ctx.textAlign = 'center';
      ctx.fillText(st.jersey, cx, shTop + 300 * s);
    }
    ctx.restore();

    ctx.strokeStyle = '#FCC934';
    ctx.lineWidth = 4.5 * s;
    ctx.beginPath();
    ctx.roundRect(ax, ay, aw, ah, 34 * s);
    ctx.stroke();

    // Jersey Medallion Top-Right
    ctx.fillStyle = 'rgba(11,17,24,0.9)';
    ctx.strokeStyle = '#FCC934';
    ctx.lineWidth = 3.2 * s;
    ctx.beginPath();
    ctx.roundRect(w - 238 * s, 142 * s, 144 * s, 112 * s, 24 * s);
    ctx.fill();
    ctx.stroke();
    ctx.fillStyle = '#FFFFFF';
    ctx.font = `800 ${Math.round(58 * s)}px "Barlow Condensed", sans-serif`;
    ctx.textAlign = 'center';
    ctx.fillText(`#${st.jersey}`, w - 166 * s, 218 * s);

    // Archetype Pill
    const archY = ay + ah - 28 * s;
    ctx.fillStyle = '#111A25';
    ctx.strokeStyle = '#FCC934';
    ctx.lineWidth = 3 * s;
    ctx.beginPath();
    ctx.roundRect(w * 0.5 - 245 * s, archY - 28 * s, 490 * s, 56 * s, 999);
    ctx.fill();
    ctx.stroke();
    ctx.fillStyle = '#FCC934';
    ctx.font = `800 ${Math.round(23 * s)}px "Plus Jakarta Sans", sans-serif`;
    ctx.fillText(`★  ${st.archetype}  ★`, w * 0.5, archY + 8 * s);

    // Nameplate
    const pt = ay + ah + 48 * s;
    ctx.fillStyle = teamCol;
    ctx.beginPath();
    ctx.roundRect(ax, pt, aw, 148 * s, 28 * s);
    ctx.fill();

    ctx.fillStyle = '#FFFFFF';
    ctx.textAlign = 'left';
    ctx.font = `800 ${Math.round(62 * s)}px "Barlow Condensed", sans-serif`;
    ctx.fillText(st.playerName.toUpperCase().slice(0, 20), ax + 30 * s, pt + 74 * s);

    ctx.fillStyle = '#E2ECF5';
    ctx.font = `700 ${Math.round(26 * s)}px "Plus Jakarta Sans", sans-serif`;
    ctx.fillText(
      `${st.position}  •  ${st.teamName.toUpperCase()}  •  ${st.divisionLabel.toUpperCase()}`.slice(0, 42),
      ax + 30 * s,
      pt + 120 * s
    );

    // 3 Stat Mini Tiles
    const stTop = pt + 174 * s;
    const tw = (aw - 32 * s) / 3;
    const labels = ['TOUCHDOWNS', 'TOTAL PTS', 'SNAPS / PLAYS'];
    const vals = [String(st.touchdowns), String(st.totalPoints), String(st.snapsPlayed)];
    for (let i = 0; i < 3; i++) {
      const tx = ax + i * (tw + 16 * s);
      ctx.fillStyle = 'rgba(17,27,38,0.88)';
      ctx.strokeStyle = 'rgba(255,255,255,0.26)';
      ctx.lineWidth = 2 * s;
      ctx.beginPath();
      ctx.roundRect(tx, stTop, tw, 120 * s, 22 * s);
      ctx.fill();
      ctx.stroke();

      ctx.fillStyle = '#FCC934';
      ctx.textAlign = 'center';
      ctx.font = `800 ${Math.round(48 * s)}px "Barlow Condensed", sans-serif`;
      ctx.fillText(vals[i], tx + tw * 0.5, stTop + 62 * s);

      ctx.fillStyle = '#B8C7D6';
      ctx.font = `700 ${Math.round(18 * s)}px "Plus Jakarta Sans", sans-serif`;
      ctx.fillText(labels[i], tx + tw * 0.5, stTop + 98 * s);
    }
  } else {
    // BACK OF CARD: Official Scouting Dossier
    const hx = 74 * s;
    const hw = w - 148 * s;
    ctx.fillStyle = teamCol;
    ctx.beginPath();
    ctx.roundRect(hx, 86 * s, hw, 185 * s, 30 * s);
    ctx.fill();

    ctx.fillStyle = '#FFFFFF';
    ctx.textAlign = 'left';
    ctx.font = `800 ${Math.round(58 * s)}px "Barlow Condensed", sans-serif`;
    ctx.fillText(`#${st.jersey} ${st.playerName.toUpperCase()}`.slice(0, 22), hx + 34 * s, 170 * s);

    ctx.fillStyle = '#FCC934';
    ctx.font = `700 ${Math.round(25 * s)}px "Plus Jakarta Sans", sans-serif`;
    ctx.fillText(`${st.position} • ${st.teamName.toUpperCase()} • SCOUTING DOSSIER`, hx + 34 * s, 226 * s);

    const titles = ['TOUCHDOWNS', 'TOTAL POINTS', 'SNAPS PLAYED', '6-PLAY MPR BADGE'];
    const values = [
      String(st.touchdowns),
      String(st.totalPoints),
      String(st.snapsPlayed),
      st.snapsPlayed >= 6 ? '✓ CLEARED' : `${st.snapsPlayed} / 6`,
    ];
    const colW = (hw - 28 * s) * 0.5;
    const rowH = 195 * s;
    for (let idx = 0; idx < 4; idx++) {
      const col = idx % 2;
      const row = Math.floor(idx / 2);
      const cx = hx + col * (colW + 28 * s);
      const cy = 320 * s + row * (rowH + 24 * s);
      ctx.fillStyle = 'rgba(18,28,39,0.9)';
      ctx.strokeStyle = 'rgba(252,201,52,0.35)';
      ctx.lineWidth = 2.5 * s;
      ctx.beginPath();
      ctx.roundRect(cx, cy, colW, rowH, 28 * s);
      ctx.fill();
      ctx.stroke();

      ctx.fillStyle = idx === 3 && st.snapsPlayed >= 6 ? '#5CE085' : '#FFFFFF';
      ctx.textAlign = 'center';
      ctx.font = `800 ${Math.round((idx === 3 ? 50 : 70) * s)}px "Barlow Condensed", sans-serif`;
      ctx.fillText(values[idx], cx + colW * 0.5, cy + 104 * s);

      ctx.fillStyle = '#D0E0EE';
      ctx.font = `700 ${Math.round(22 * s)}px "Plus Jakarta Sans", sans-serif`;
      ctx.fillText(titles[idx], cx + colW * 0.5, cy + 156 * s);
    }

    // Bio Box
    const by = 785 * s;
    const bh = h - by - 180 * s;
    ctx.fillStyle = 'rgba(16,24,34,0.9)';
    ctx.strokeStyle = 'rgba(255,255,255,0.22)';
    ctx.lineWidth = 2.5 * s;
    ctx.beginPath();
    ctx.roundRect(hx, by, hw, bh, 30 * s);
    ctx.fill();
    ctx.stroke();

    ctx.fillStyle = '#FCC934';
    ctx.textAlign = 'left';
    ctx.font = `800 ${Math.round(27 * s)}px "Plus Jakarta Sans", sans-serif`;
    ctx.fillText(`SIDELINE SCOUTING REPORT • ${st.archetype}`, hx + 34 * s, by + 60 * s);

    ctx.fillStyle = '#E5EDF5';
    ctx.font = `500 ${Math.round(31 * s)}px "Plus Jakarta Sans", sans-serif`;
    const words = String(st.scoutingNote || '').split(/\s+/);
    let line = '';
    let ly = by + 122 * s;
    const maxW = hw - 68 * s;
    for (const wd of words) {
      const test = line ? `${line} ${wd}` : wd;
      if (ctx.measureText(test).width > maxW && line) {
        ctx.fillText(line, hx + 34 * s, ly);
        line = wd;
        ly += 44 * s;
      } else {
        line = test;
      }
    }
    if (line) ctx.fillText(line, hx + 34 * s, ly);

    ctx.fillStyle = '#FCC934';
    ctx.textAlign = 'center';
    ctx.font = `800 ${Math.round(22 * s)}px "Plus Jakarta Sans", sans-serif`;
    ctx.fillText('SIDELINE FAMILY OFFICIAL CHROME • SERIAL #01/01 FAMILY FIRST-PRINT', w * 0.5, h - 90 * s);
  }

  // 3. Holographic Sheen Beam
  const beamX = w * (0.5 + tiltX * 0.42);
  const sheen = ctx.createLinearGradient(
    beamX - 260 * s,
    h * (0.2 + tiltY * 0.15),
    beamX + 260 * s,
    h * (0.8 + tiltY * 0.15)
  );
  sheen.addColorStop(0, 'rgba(255,255,255,0)');
  sheen.addColorStop(0.35, 'rgba(86,212,255,0.12)');
  sheen.addColorStop(0.5, 'rgba(252,201,52,0.18)');
  sheen.addColorStop(0.65, 'rgba(232,121,249,0.13)');
  sheen.addColorStop(1, 'rgba(255,255,255,0)');
  ctx.fillStyle = sheen;
  ctx.beginPath();
  ctx.roundRect(6 * s, 6 * s, w - 12 * s, h - 12 * s, 56 * s);
  ctx.fill();
}

export function exportWebTradingCardPng(stats, photoImg = null, isBack = false) {
  const canvas = document.createElement('canvas');
  canvas.width = 1080;
  canvas.height = 1520;
  const ctx = canvas.getContext('2d');
  drawWebCollectorFoilCard(ctx, 1080, 1520, stats, photoImg, isBack, 0.22, -0.16);
  canvas.toBlob((blob) => {
    if (!blob) return;
    const fileName = `SidelineChrome-${stats.playerName.replace(/[^A-Za-z0-9]+/g, '-')}.png`;
    const file = new File([blob], fileName, { type: 'image/png' });
    if (navigator.canShare && navigator.canShare({ files: [file] })) {
      navigator
        .share({
          files: [file],
          title: `${stats.playerName} #${stats.jersey} Collector Card`,
        })
        .catch(() => {});
      return;
    }
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = fileName;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 4000);
  }, 'image/png');
}
