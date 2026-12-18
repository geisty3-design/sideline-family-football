// Overachiever v3.4.0 Companion Web Suite:
// - ISO Version 4-L Scannable QR Code SVG Generator (zero dependencies)
// - Live ?cast=XXXXXX Bleacher Spectator Feed + 👏 🔥 🏈 📣 Cheer Reactions + Web Broadcaster
// - 30-Minute PIAA / NFHS Lightning Delay Countdown + Live Sideline Weather & SVG Turf Wind Compass
// - Guided Coin Toss & 2nd-Half Defer Memory
// - Youth / BAYFL 6-Play Minimum-Play (MPR), Tweener (>50% Varsity), & Half-TD Cap Badges
// - Visual Drive Chart SVG, Season Standings & Career Leaders, Broadcast Score Card PNG, & QB Wristband Designer

// ============================================================================
// 1. PURE JS ISO/IEC 18004 VERSION 4-L (33x33) SCANNABLE QR SVG GENERATOR
// ============================================================================
export function renderQrSvgMarkup(payload, sizePx = 196) {
  const SIZE = 33;
  const DATA_CW = 80;
  const EC_CW = 20;
  const utf8 = Array.from(new TextEncoder().encode(String(payload || ''))).slice(0, 78);

  const bits = [];
  const pushBits = (val, count) => {
    for (let i = count - 1; i >= 0; i -= 1) bits.push((val >>> i) & 1);
  };
  pushBits(0b0100, 4);
  pushBits(utf8.length, 8);
  utf8.forEach((b) => pushBits(b, 8));
  pushBits(0, Math.min(4, DATA_CW * 8 - bits.length));
  while (bits.length % 8 !== 0) bits.push(0);

  const dataBytes = [];
  for (let i = 0; i < bits.length / 8; i += 1) {
    let v = 0;
    for (let b = 0; b < 8; b += 1) v = (v << 1) | bits[i * 8 + b];
    dataBytes.push(v);
  }
  let p = 0;
  while (dataBytes.length < DATA_CW) {
    dataBytes.push(p % 2 === 0 ? 0xec : 0x11);
    p += 1;
  }

  const ecBytes = computeRsGf256(dataBytes, EC_CW);
  const allCw = [...dataBytes, ...ecBytes];

  const grid = Array.from({ length: SIZE }, () => Array(SIZE).fill(false));
  const isFunc = Array.from({ length: SIZE }, () => Array(SIZE).fill(false));

  const placeFinder = (top, left) => {
    for (let dy = -1; dy <= 7; dy += 1) {
      for (let dx = -1; dx <= 7; dx += 1) {
        const r = top + dy;
        const c = left + dx;
        if (r < 0 || r >= SIZE || c < 0 || c >= SIZE) continue;
        const dark =
          dx >= 0 &&
          dx <= 6 &&
          dy >= 0 &&
          dy <= 6 &&
          (dx === 0 || dx === 6 || dy === 0 || dy === 6 || (dx >= 2 && dx <= 4 && dy >= 2 && dy <= 4));
        grid[r][c] = dark;
        isFunc[r][c] = true;
      }
    }
  };
  placeFinder(0, 0);
  placeFinder(0, SIZE - 7);
  placeFinder(SIZE - 7, 0);

  for (let dy = -2; dy <= 2; dy += 1) {
    for (let dx = -2; dx <= 2; dx += 1) {
      grid[26 + dy][26 + dx] = Math.max(Math.abs(dx), Math.abs(dy)) !== 1;
      isFunc[26 + dy][26 + dx] = true;
    }
  }

  for (let i = 8; i < SIZE - 8; i += 1) {
    const dark = i % 2 === 0;
    if (!isFunc[6][i]) {
      grid[6][i] = dark;
      isFunc[6][i] = true;
    }
    if (!isFunc[i][6]) {
      grid[i][6] = dark;
      isFunc[i][6] = true;
    }
  }

  grid[25][8] = true;
  isFunc[25][8] = true;
  for (let i = 0; i <= 8; i += 1) {
    if (i !== 6) {
      isFunc[8][i] = true;
      isFunc[i][8] = true;
    }
  }
  for (let i = 0; i < 8; i += 1) isFunc[8][SIZE - 1 - i] = true;
  for (let i = 0; i < 7; i += 1) isFunc[SIZE - 1 - i][8] = true;

  let k = 0;
  let upward = true;
  const totalBits = allCw.length * 8;
  for (let right = SIZE - 1; right >= 1; right -= 2) {
    if (right === 6) right = 5;
    for (let step = 0; step < SIZE; step += 1) {
      const r = upward ? SIZE - 1 - step : step;
      for (let dx = 0; dx < 2; dx += 1) {
        const c = right - dx;
        if (!isFunc[r][c]) {
          let dark = false;
          if (k < totalBits) {
            dark = ((allCw[Math.floor(k / 8)] >>> (7 - (k % 8))) & 1) === 1;
            k += 1;
          }
          if ((r + c) % 2 === 0) dark = !dark;
          grid[r][c] = dark;
        }
      }
    }
    upward = !upward;
  }

  const fmtData = (0b01 << 3) | 0;
  let rem = fmtData << 10;
  for (let i = 14; i >= 10; i -= 1) {
    if (((rem >>> i) & 1) === 1) rem ^= 0x537 << (i - 10);
  }
  const format = ((fmtData << 10) | rem) ^ 0x5412;
  const tlCols = [0, 1, 2, 3, 4, 5, 7, 8];
  tlCols.forEach((col, idx) => {
    grid[8][col] = ((format >>> (14 - idx)) & 1) === 1;
  });
  const tlRows = [7, 5, 4, 3, 2, 1, 0];
  tlRows.forEach((row, idx) => {
    grid[row][8] = ((format >>> (6 - idx)) & 1) === 1;
  });
  for (let i = 0; i < 7; i += 1) grid[SIZE - 1 - i][8] = ((format >>> (14 - i)) & 1) === 1;
  for (let i = 0; i < 8; i += 1) grid[8][SIZE - 8 + i] = ((format >>> (7 - i)) & 1) === 1;

  const quiet = 3;
  const total = SIZE + quiet * 2;
  let rects = '';
  for (let r = 0; r < SIZE; r += 1) {
    for (let c = 0; c < SIZE; c += 1) {
      if (grid[r][c]) {
        rects += `<rect x="${c + quiet}" y="${r + quiet}" width="1.03" height="1.03" fill="#0E161E"/>`;
      }
    }
  }
  return `<svg viewBox="0 0 ${total} ${total}" width="${sizePx}" height="${sizePx}" style="border-radius:14px;background:#FDFBF7;display:block;margin:0 auto;" role="img" aria-label="Live Bleacher Cast QR Code"><rect width="${total}" height="${total}" fill="#FDFBF7"/>${rects}</svg>`;
}

function computeRsGf256(data, degree) {
  const exp = new Array(512).fill(0);
  const log = new Array(256).fill(0);
  let x = 1;
  for (let i = 0; i < 255; i += 1) {
    exp[i] = x;
    log[x] = i;
    x <<= 1;
    if ((x & 0x100) !== 0) x ^= 0x11d;
  }
  for (let i = 255; i < 512; i += 1) exp[i] = exp[i - 255];

  const gen = new Array(degree + 1).fill(0);
  gen[0] = 1;
  for (let i = 0; i < degree; i += 1) {
    for (let j = i + 1; j >= 1; j -= 1) {
      const mul = gen[j - 1] === 0 ? 0 : exp[log[gen[j - 1]] + i];
      gen[j] ^= mul;
    }
  }

  const rem = new Array(degree).fill(0);
  for (const b of data) {
    const factor = b ^ rem[0];
    rem.shift();
    rem.push(0);
    if (factor !== 0) {
      const lf = log[factor];
      for (let j = 0; j < degree; j += 1) {
        if (gen[j + 1] !== 0) rem[j] ^= exp[lf + log[gen[j + 1]]];
      }
    }
  }
  return rem;
}

// ============================================================================
// 2. DRIVE CHART, SEASON ROLLUP & HALF-TD CAP HELPERS
// ============================================================================
export function getWebPlayerHalfTdCount(game, playerTag) {
  if (!game || !playerTag) return 0;
  const halfLbl = `${game.totalPeriods === 2 ? 'H' : 'Q'}${game.period}`;
  return (game.plays || []).filter(
    (pe) =>
      pe &&
      pe.periodLabel === halfLbl &&
      Number(pe.points) >= 6 &&
      String(pe.player || '').toLowerCase() === String(playerTag).toLowerCase()
  ).length;
}

export function buildWebDriveChart(game, defaultStartYard = 20) {
  const drives = [];
  if (!game || !Array.isArray(game.plays) || game.plays.length === 0) return drives;
  const chrono = [...game.plays].reverse();
  let curSide = null;
  let startPeriod = 'Q1';
  let startTime = '';
  let plays = 0;
  let yards = 0;
  let pts = 0;
  let num = 1;

  const finalize = (side, outcome) => {
    const teamName = side === 'away' ? game.awayName : game.homeName;
    const color = side === 'away' ? game.awayColor : game.homeColor;
    const startYd = side === 'away' ? defaultStartYard : game.fieldLength - defaultStartYard;
    let endYd;
    let net = yards;
    if (outcome.includes('TD')) {
      endYd = side === 'away' ? game.fieldLength : 0;
      net = Math.max(net, Math.abs(endYd - startYd));
    } else {
      const raw = side === 'away' ? startYd + net : startYd - net;
      endYd = Math.min(game.fieldLength - 2, Math.max(2, raw));
    }
    drives.push({
      driveNumber: num++,
      side,
      teamName,
      color,
      startPeriod,
      startTime,
      plays,
      netYards: net,
      points: pts,
      outcome,
      startYd,
      endYd,
    });
  };

  for (const pe of chrono) {
    if (!pe || !pe.label) continue;
    const lbl = String(pe.label).toLowerCase();
    if (lbl.startsWith('⏱') || lbl.startsWith('🏆') || lbl.startsWith('⚠') || lbl.startsWith('🪙')) {
      continue;
    }
    const isPat =
      (pe.points === 1 || pe.points === 2) &&
      (lbl.includes('pat') || lbl.includes('try') || lbl.includes('conversion'));
    if (isPat && drives.length > 0) {
      const last = drives[drives.length - 1];
      if (last.side === pe.side && last.outcome.includes('TD')) {
        last.points += pe.points;
        last.outcome = `🏈 TD (+${last.points})`;
        continue;
      }
    }

    if (!curSide) {
      curSide = pe.side;
      startPeriod = pe.periodLabel || 'Q1';
      startTime = pe.time || '';
    } else if (curSide !== pe.side) {
      finalize(curSide, '⇄ POSS');
      curSide = pe.side;
      startPeriod = pe.periodLabel || 'Q1';
      startTime = pe.time || '';
      plays = 0;
      yards = 0;
      pts = 0;
    }

    plays += 1;
    if (!lbl.includes('punt')) {
      const m = lbl.match(/([+-]?\d{1,2})\s*yd/);
      if (m) yards += Number(m[1]) || 0;
    }
    pts += Number(pe.points) || 0;

    if (pe.points >= 6 || lbl.includes('touchdown')) {
      finalize(curSide, `🏈 TD (+${pts})`);
      curSide = null;
      plays = 0;
      yards = 0;
      pts = 0;
    } else if (lbl.includes('field goal')) {
      finalize(curSide, `🥅 FG (+${pe.points})`);
      curSide = null;
      plays = 0;
      yards = 0;
      pts = 0;
    } else if (lbl.includes('safety')) {
      finalize(curSide, '⚡ SAFETY (+2)');
      curSide = null;
      plays = 0;
      yards = 0;
      pts = 0;
    } else if (lbl.includes('punt')) {
      finalize(curSide, '🦵 PUNT');
      curSide = null;
      plays = 0;
      yards = 0;
      pts = 0;
    } else if (lbl.includes('turnover') || lbl.includes('interception') || lbl.includes('4th down stop')) {
      finalize(curSide, lbl.includes('downs') ? '🛑 DOWNS' : '⇄ TURNOVER');
      curSide = null;
      plays = 0;
      yards = 0;
      pts = 0;
    }
  }

  if (curSide && plays > 0) {
    finalize(curSide, game.status === 'final' ? '⏱ END' : '▶ ACTIVE');
  }
  return drives;
}

export function renderDriveChartSvgMarkup(game, drives) {
  if (!drives || drives.length === 0) return '';
  const visible = drives.slice(-10);
  const W = 640;
  const H = 26 + visible.length * 24;
  const ez = 48;
  const pw = W - ez * 2;
  const fl = Math.max(40, Number(game.fieldLength) || 100);

  let arrows = '';
  visible.forEach((d, idx) => {
    const y = 18 + idx * 23;
    const x1 = ez + (d.startYd / fl) * pw;
    let x2 = ez + (d.endYd / fl) * pw;
    if (Math.abs(x2 - x1) < 16) x2 = d.side === 'away' ? x1 + 16 : x1 - 16;
    const dir = x2 >= x1 ? 1 : -1;
    const tx = Math.min(W - ez - 92, Math.max(ez + 4, Math.min(x1, x2)));
    const safeTag = String(`#${d.driveNumber} ${d.outcome}`)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;');
    arrows += `
      <line x1="${x1.toFixed(1)}" y1="${y}" x2="${x2.toFixed(1)}" y2="${y}" stroke="${d.color}" stroke-width="4.5" stroke-linecap="round" />
      <line x1="${x2.toFixed(1)}" y1="${y}" x2="${(x2 - dir * 6).toFixed(1)}" y2="${y - 4.5}" stroke="${d.color}" stroke-width="3.5" stroke-linecap="round" />
      <line x1="${x2.toFixed(1)}" y1="${y}" x2="${(x2 - dir * 6).toFixed(1)}" y2="${y + 4.5}" stroke="${d.color}" stroke-width="3.5" stroke-linecap="round" />
      <text x="${tx.toFixed(1)}" y="${y - 5}" fill="#F6F9F4" font-size="10.5" font-weight="700" font-family="system-ui, sans-serif">${safeTag}</text>
    `;
  });

  return `
    <svg viewBox="0 0 ${W} ${H}" style="width:100%;height:auto;border-radius:14px;display:block;" role="img" aria-label="Visual Drive Chart">
      <rect width="${W}" height="${H}" rx="14" fill="#194B2A" />
      <rect x="0" y="0" width="${ez}" height="${H}" fill="${game.awayColor}" fill-opacity="0.72" />
      <rect x="${W - ez}" y="0" width="${ez}" height="${H}" fill="${game.homeColor}" fill-opacity="0.72" />
      <line x1="${ez + pw * 0.25}" y1="0" x2="${ez + pw * 0.25}" y2="${H}" stroke="#FFFFFF" stroke-opacity="0.22" />
      <line x1="${ez + pw * 0.5}" y1="0" x2="${ez + pw * 0.5}" y2="${H}" stroke="#FFFFFF" stroke-opacity="0.4" stroke-width="1.5" />
      <line x1="${ez + pw * 0.75}" y1="0" x2="${ez + pw * 0.75}" y2="${H}" stroke="#FFFFFF" stroke-opacity="0.22" />
      ${arrows}
    </svg>
  `;
}

export function computeWebSeasonRollup(savedGames, currentDraft) {
  const teams = new Map();
  const athletes = new Map();

  const sourceList =
    Array.isArray(savedGames) && savedGames.length > 0
      ? savedGames
      : currentDraft && Array.isArray(currentDraft.plays) && currentDraft.plays.length > 0
        ? [currentDraft]
        : [];

  const getTeam = (name) => {
    const k = String(name || 'Team').trim() || 'Team';
    if (!teams.has(k)) teams.set(k, { teamName: k, wins: 0, losses: 0, ties: 0, pf: 0, pa: 0 });
    return teams.get(k);
  };
  const getAth = (tag) => {
    const k = String(tag || '').trim();
    if (!athletes.has(k)) athletes.set(k, { playerTag: k, tds: 0, pts: 0, highlights: 0, snaps: 0 });
    return athletes.get(k);
  };

  for (const g of sourceList) {
    if (!g) continue;
    const aw = getTeam(g.awayName);
    const hm = getTeam(g.homeName);
    const as = Number(g.awayScore) || 0;
    const hs = Number(g.homeScore) || 0;
    aw.pf += as;
    aw.pa += hs;
    hm.pf += hs;
    hm.pa += as;
    if (as > hs) {
      aw.wins += 1;
      hm.losses += 1;
    } else if (hs > as) {
      hm.wins += 1;
      aw.losses += 1;
    } else {
      aw.ties += 1;
      hm.ties += 1;
    }

    let plays = g.plays;
    if (typeof g.playsJson === 'string') {
      try {
        plays = JSON.parse(g.playsJson);
      } catch {
        plays = [];
      }
    }
    if (Array.isArray(plays)) {
      for (const pe of plays) {
        if (!pe || !pe.player) continue;
        const a = getAth(pe.player);
        const pts = Number(pe.points) || 0;
        a.pts += pts;
        if (pts >= 6) a.tds += 1;
        if (pts === 0) a.highlights += 1;
      }
    }
    if (g.playerSnaps && typeof g.playerSnaps === 'object') {
      for (const [tag, cnt] of Object.entries(g.playerSnaps)) {
        if (tag) getAth(tag).snaps += Number(cnt) || 0;
      }
    }
  }

  const teamStandings = [...teams.values()].sort((a, b) => {
    const ap = a.wins * 2 + a.ties;
    const bp = b.wins * 2 + b.ties;
    if (bp !== ap) return bp - ap;
    return b.pf - b.pa - (a.pf - a.pa);
  });
  const athleteLeaders = [...athletes.values()].sort(
    (a, b) => b.pts - a.pts || b.highlights - a.highlights || b.snaps - a.snaps
  );
  return { teamStandings, athleteLeaders };
}

// ============================================================================
// 3. BROADCAST FINAL-SCORE PNG CARD GENERATOR (HTML5 CANVAS -> SHARE/DOWNLOAD)
// ============================================================================
export async function exportWebBroadcastScoreCardPng(game, levelSpec) {
  const W = 1080;
  const H = 1320;
  const canvas = document.createElement('canvas');
  canvas.width = W;
  canvas.height = H;
  const ctx = canvas.getContext('2d');

  const grad = ctx.createLinearGradient(0, 0, W, H);
  grad.addColorStop(0, '#0A1219');
  grad.addColorStop(0.55, '#13222E');
  grad.addColorStop(1, '#0E1B16');
  ctx.fillStyle = grad;
  ctx.fillRect(0, 0, W, H);

  ctx.fillStyle = game.awayColor || '#C44D21';
  ctx.fillRect(0, 0, W / 2, 22);
  ctx.fillStyle = game.homeColor || '#1B5E3A';
  ctx.fillRect(W / 2, 0, W / 2, 22);

  ctx.textAlign = 'center';
  ctx.fillStyle = '#F5B324';
  ctx.font = '800 28px system-ui, sans-serif';
  ctx.fillText(`SIDELINE FAMILY  •  ${String(levelSpec?.shortName || 'FOOTBALL').toUpperCase()}`, W / 2, 84);

  ctx.fillStyle = '#D6E2EA';
  ctx.font = '700 34px system-ui, sans-serif';
  ctx.fillText(String(game.title || 'Game Recap').slice(0, 42), W / 2, 134);

  roundRect(ctx, 56, 174, W - 112, 376, 40, 'rgba(24,35,46,0.92)');
  roundRect(ctx, W / 2 - 180, 196, 360, 50, 25, 'rgba(245,179,36,0.2)');
  ctx.fillStyle = '#F5B324';
  ctx.font = '800 25px system-ui, sans-serif';
  ctx.fillText(`${String(game.status || 'LIVE').toUpperCase()}`, W / 2, 229);

  roundRect(ctx, 92, 274, 404, 240, 32, game.awayColor || '#C44D21');
  roundRect(ctx, 584, 274, 404, 240, 32, game.homeColor || '#1B5E3A');

  ctx.fillStyle = 'rgba(255,255,255,0.8)';
  ctx.font = '700 22px system-ui, sans-serif';
  ctx.fillText('AWAY', 294, 314);
  ctx.fillText('HOME', 786, 314);

  ctx.fillStyle = '#FFFFFF';
  ctx.font = '800 34px system-ui, sans-serif';
  ctx.fillText(String(game.awayName || 'AWAY').toUpperCase().slice(0, 15), 294, 358);
  ctx.fillText(String(game.homeName || 'HOME').toUpperCase().slice(0, 15), 786, 358);

  ctx.font = '900 112px system-ui, sans-serif';
  ctx.fillText(String(game.awayScore ?? 0), 294, 478);
  ctx.fillText(String(game.homeScore ?? 0), 786, 478);

  roundRect(ctx, 56, 580, W - 112, 210, 34, 'rgba(24,35,46,0.92)');
  const cols = Math.max(
    Number(game.totalPeriods) || 2,
    (game.awayPeriodScores || []).length,
    (game.homePeriodScores || []).length
  );
  const pPref = Number(game.totalPeriods) === 2 ? 'H' : 'Q';
  ctx.textAlign = 'left';
  ctx.fillStyle = '#9EB0BE';
  ctx.font = '700 24px system-ui, sans-serif';
  ctx.fillText('TEAM', 96, 632);
  const colStart = 460;
  const colStep = Math.min(105, 420 / Math.max(1, cols));
  ctx.textAlign = 'center';
  for (let i = 0; i < cols; i += 1) {
    ctx.fillText(i + 1 > (game.totalPeriods || 2) ? 'OT' : `${pPref}${i + 1}`, colStart + i * colStep, 632);
  }
  ctx.fillText('TOT', 950, 632);

  const drawBox = (team, arr, tot, y) => {
    ctx.textAlign = 'left';
    ctx.fillStyle = '#FFFFFF';
    ctx.font = '700 28px system-ui, sans-serif';
    ctx.fillText(String(team || '').slice(0, 17), 96, y);
    ctx.textAlign = 'center';
    ctx.fillStyle = '#D7E2EC';
    for (let i = 0; i < cols; i += 1) ctx.fillText(String(arr?.[i] ?? 0), colStart + i * colStep, y);
    ctx.fillStyle = '#F5B324';
    ctx.fillText(String(tot ?? 0), 950, y);
  };
  drawBox(game.awayName, game.awayPeriodScores, game.awayScore, 692);
  drawBox(game.homeName, game.homePeriodScores, game.homeScore, 750);

  roundRect(ctx, 56, 820, W - 112, 406, 34, 'rgba(24,35,46,0.92)');
  ctx.textAlign = 'left';
  ctx.fillStyle = '#F5B324';
  ctx.font = '800 27px system-ui, sans-serif';
  ctx.fillText('★ SCORING & HIGHLIGHT SUMMARY', 94, 874);

  ctx.fillStyle = '#C5D3DE';
  ctx.font = '600 23px system-ui, sans-serif';
  const topPlays = (game.plays || []).slice(0, 6);
  if (topPlays.length === 0) {
    ctx.fillText('• Ready for kickoff on Sideline Family!', 94, 930);
  } else {
    topPlays.forEach((pe, idx) => {
      const who = pe.player ? ` (${pe.player})` : '';
      const pts = pe.points > 0 ? ` +${pe.points}` : '';
      const line = `• ${pe.periodLabel} ${pe.time} — ${pe.teamName}: ${pe.label}${pts}${who} [${pe.awayScore}-${pe.homeScore}]`;
      ctx.fillText(line.slice(0, 58), 94, 930 + idx * 46);
    });
  }

  ctx.textAlign = 'center';
  ctx.fillStyle = '#7D92A1';
  ctx.font = '600 22px system-ui, sans-serif';
  ctx.fillText('Sideline Family  •  sideline-family.cloud.run', W / 2, 1278);

  await shareOrDownloadCanvasPng(
    canvas,
    'SidelineFamily-ScoreCard.png',
    `🏈 ${game.awayName} ${game.awayScore} – ${game.homeScore} ${game.homeName}`
  );
}

// ============================================================================
// 4. COLOR-CODED 6-PLAY QB WRISTBAND DESIGNER & PNG SHEET EXPORTER
// ============================================================================
export const WRISTBAND_ROUTE_COLORS = ['#F5B324', '#38BDF8', '#FF7A59', '#4ADE80', '#F8FAFC'];
export const WRISTBAND_ROUTE_LABELS = ['Gold X', 'Blue Y', 'Coral RB', 'Lime Z', 'White C'];

export function loadWebWristbandPlaybook() {
  try {
    const raw = localStorage.getItem('sideline_wristband_6plays_v1');
    if (raw) {
      const parsed = JSON.parse(raw);
      if (Array.isArray(parsed) && parsed.length === 6) return parsed;
    }
  } catch {
    // Ignored
  }
  return [
    {
      name: '1. Mesh Cross',
      formation: '8v8 BAYFL Flag',
      routes: [
        [[0.14, 0.75], [0.14, 0.55], [0.72, 0.48]],
        [[0.86, 0.75], [0.86, 0.58], [0.28, 0.52]],
        [[0.5, 0.88], [0.78, 0.72], [0.9, 0.58]],
        [[0.3, 0.75], [0.3, 0.26], [0.14, 0.18]],
        [[0.5, 0.75], [0.5, 0.42]],
      ],
    },
    {
      name: '2. Flood Right',
      formation: '8v8 BAYFL Flag',
      routes: [
        [[0.15, 0.75], [0.15, 0.38], [0.45, 0.25]],
        [[0.72, 0.75], [0.72, 0.42], [0.93, 0.38]],
        [[0.5, 0.88], [0.85, 0.74], [0.94, 0.68]],
        [[0.88, 0.75], [0.88, 0.16]],
        [[0.5, 0.75], [0.64, 0.55]],
      ],
    },
    {
      name: '3. Jet Sweep Left',
      formation: '8v8 BAYFL Flag',
      routes: [
        [[0.15, 0.75], [0.26, 0.55]],
        [[0.88, 0.75], [0.88, 0.3]],
        [[0.8, 0.8], [0.48, 0.83], [0.16, 0.65], [0.12, 0.24]],
        [[0.32, 0.75], [0.38, 0.55]],
        [],
      ],
    },
    {
      name: '4. Double Slants',
      formation: '5v5 Flag',
      routes: [
        [[0.14, 0.75], [0.14, 0.58], [0.42, 0.42]],
        [[0.3, 0.75], [0.3, 0.6], [0.56, 0.44]],
        [],
        [[0.86, 0.75], [0.86, 0.58], [0.58, 0.42]],
        [[0.5, 0.75], [0.5, 0.24]],
      ],
    },
    {
      name: '5. Endzone Corner',
      formation: '8v8 BAYFL Flag',
      routes: [
        [[0.18, 0.75], [0.18, 0.42], [0.06, 0.18]],
        [[0.82, 0.75], [0.82, 0.42], [0.94, 0.18]],
        [[0.5, 0.88], [0.68, 0.68]],
        [],
        [[0.5, 0.75], [0.5, 0.52], [0.32, 0.52]],
      ],
    },
    {
      name: '6. Power Off-Tackle',
      formation: '11v11 Tackle',
      routes: [
        [[0.12, 0.75], [0.12, 0.25]],
        [],
        [[0.5, 0.9], [0.64, 0.72], [0.68, 0.26]],
        [[0.88, 0.75], [0.82, 0.52]],
        [[0.58, 0.75], [0.54, 0.56]],
      ],
    },
  ];
}

export function saveWebWristbandPlaybook(plays) {
  try {
    localStorage.setItem('sideline_wristband_6plays_v1', JSON.stringify(plays));
  } catch {
    // Ignored
  }
}

export function drawWristbandPanelToCtx(ctx, play, left, top, w, h, showHint = false) {
  roundRect(ctx, left, top, w, h, 18, '#1F5D34');
  ctx.fillStyle = 'rgba(252,201,52,0.25)';
  ctx.fillRect(left, top, w, h * 0.14);

  ctx.strokeStyle = 'rgba(255,255,255,0.25)';
  ctx.lineWidth = 1.5;
  for (let i = 1; i <= 4; i += 1) {
    const y = top + h * (i * 0.2);
    ctx.beginPath();
    ctx.moveTo(left + 8, y);
    ctx.lineTo(left + w - 8, y);
    ctx.stroke();
  }

  const losY = top + h * 0.75;
  ctx.strokeStyle = '#38BDF8';
  ctx.lineWidth = 3;
  ctx.beginPath();
  ctx.moveTo(left + 6, losY);
  ctx.lineTo(left + w - 6, losY);
  ctx.stroke();

  ctx.fillStyle = '#0E171F';
  ctx.beginPath();
  ctx.arc(left + w * 0.5, top + h * 0.86, Math.max(7, w * 0.025), 0, Math.PI * 2);
  ctx.fill();
  ctx.strokeStyle = '#FFFFFF';
  ctx.lineWidth = 2;
  ctx.stroke();

  (play?.routes || []).forEach((pts, idx) => {
    if (!Array.isArray(pts) || pts.length === 0) return;
    const col = WRISTBAND_ROUTE_COLORS[idx] || '#FFFFFF';
    const sx = left + pts[0][0] * w;
    const sy = top + pts[0][1] * h;
    ctx.fillStyle = col;
    ctx.beginPath();
    ctx.arc(sx, sy, Math.max(6, w * 0.022), 0, Math.PI * 2);
    ctx.fill();

    if (pts.length >= 2) {
      ctx.strokeStyle = col;
      ctx.lineWidth = Math.max(3.5, w * 0.013);
      ctx.lineCap = 'round';
      ctx.lineJoin = 'round';
      ctx.beginPath();
      ctx.moveTo(sx, sy);
      for (let k = 1; k < pts.length; k += 1) {
        ctx.lineTo(left + pts[k][0] * w, top + pts[k][1] * h);
      }
      ctx.stroke();

      const prev = pts[pts.length - 2];
      const end = pts[pts.length - 1];
      const ex = left + end[0] * w;
      const ey = top + end[1] * h;
      const ang = Math.atan2((end[1] - prev[1]) * h, (end[0] - prev[0]) * w);
      const aLen = Math.max(9, w * 0.03);
      ctx.beginPath();
      ctx.moveTo(ex, ey);
      ctx.lineTo(ex - aLen * Math.cos(ang - 0.55), ey - aLen * Math.sin(ang - 0.55));
      ctx.moveTo(ex, ey);
      ctx.lineTo(ex - aLen * Math.cos(ang + 0.55), ey - aLen * Math.sin(ang + 0.55));
      ctx.stroke();
    }
  });

  if (showHint) {
    ctx.fillStyle = 'rgba(255,255,255,0.85)';
    ctx.textAlign = 'center';
    ctx.font = '700 13px system-ui, sans-serif';
    ctx.fillText('ENDZONE (Drag across turf to draw selected route)', left + w * 0.5, top + h * 0.095);
  }
}

export async function exportWebWristbandSheetPng(plays, teamTitle) {
  const W = 1400;
  const H = 980;
  const canvas = document.createElement('canvas');
  canvas.width = W;
  canvas.height = H;
  const ctx = canvas.getContext('2d');
  ctx.fillStyle = '#0E161E';
  ctx.fillRect(0, 0, W, H);

  ctx.textAlign = 'center';
  ctx.fillStyle = '#F5B324';
  ctx.font = '800 32px system-ui, sans-serif';
  ctx.fillText(`QB WRISTBAND PLAY CARD  •  ${String(teamTitle || 'SQUAD').toUpperCase().slice(0, 34)}`, W / 2, 54);

  const padX = 34;
  const gap = 24;
  const cardW = (W - padX * 2 - gap * 2) / 3;
  const cardH = 408;

  plays.slice(0, 6).forEach((wp, i) => {
    const col = i % 3;
    const row = Math.floor(i / 3);
    const x = padX + col * (cardW + gap);
    const y = 84 + row * (cardH + gap);
    roundRect(ctx, x, y, cardW, cardH, 22, '#192430');

    ctx.textAlign = 'left';
    ctx.fillStyle = '#FFFFFF';
    ctx.font = '700 23px system-ui, sans-serif';
    ctx.fillText(String(wp.name || `Play ${i + 1}`).slice(0, 22), x + 16, y + 33);

    ctx.textAlign = 'right';
    ctx.fillStyle = '#9EB0BE';
    ctx.font = '600 16px system-ui, sans-serif';
    ctx.fillText(String(wp.formation || ''), x + cardW - 16, y + 32);

    drawWristbandPanelToCtx(ctx, wp, x + 12, y + 48, cardW - 24, cardH - 60, false);
  });

  await shareOrDownloadCanvasPng(
    canvas,
    'SidelineFamily-QB-Wristband.png',
    `🏈 ${teamTitle || 'Team'} — 6-Play Color-Coded QB Wristband Card`
  );
}

function roundRect(ctx, x, y, w, h, r, fill) {
  ctx.beginPath();
  ctx.moveTo(x + r, y);
  ctx.arcTo(x + w, y, x + w, y + h, r);
  ctx.arcTo(x + w, y + h, x, y + h, r);
  ctx.arcTo(x, y + h, x, y, r);
  ctx.arcTo(x, y, x + w, y, r);
  ctx.closePath();
  ctx.fillStyle = fill;
  ctx.fill();
}

async function shareOrDownloadCanvasPng(canvas, fileName, title) {
  const blob = await new Promise((res) => canvas.toBlob(res, 'image/png'));
  if (!blob) return;
  try {
    const file = new File([blob], fileName, { type: 'image/png' });
    if (navigator.canShare && navigator.canShare({ files: [file] })) {
      await navigator.share({ files: [file], title, text: title });
      return;
    }
  } catch {
    // Fall back to direct PNG download
  }
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = fileName;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 4000);
}
