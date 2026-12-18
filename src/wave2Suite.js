// Wave 2 Overachiever Suite (v3.5.0 — Companion Web Module):
// 1. Broadcast Highlight Cam Recorder (Live Rear Camera / Turf Replay + Burned ESPN Scorebug -> MP4/WebM)
// 2. Bluetooth Speaker / Tailgate PA Stadium Announcer (Web Speech TTS + Organ CHARGE!, Crowd Roar & 3rd-Down Bell)
// 3. Pixel Watch / Wear OS Circular OLED Wrist Ref Mode (?watch=1) & Wrist Haptic Ref Timer (10s / 3s / 2m)
// 4. Saturday Multi-Field Jamboree & BAYFL Playoff Bracket / Tiebreaker Engine + Auto-Advance on FINAL + PNG
// 5. Postgame "The Sideline Gazette" Sports-Page Story + Newspaper PNG + Gold-Foil Youth Award Certificates

import { DEFAULT_BAYFL_2026_CLUBS, loadBayflSeasonConfig } from './bayfl.js';
import { buildWebDriveChart } from './overachieverSuite.js';

export const WEB_YOUTH_AWARD_PRESETS = [
  ['🏆 Game Ball Offensive MVP', 'Dominant offensive execution, leadership & clutch scoring'],
  ['🛡 Lockdown Flag Puller / Defensive MVP', 'Relentless pursuit, open-field stops & defensive grit'],
  ['⚡ Ironman Award (6+ Plays & Grit)', 'Every-down toughness, nonstop effort & sideline heart'],
  ['🎯 Clutch Playmaker of the Week', 'Game-changing momentum plays when the team needed it most'],
  ['🤝 Sportsmanship & Team Captain', 'First to help teammates up and set the standard on the field'],
  ['🚀 Trench Warrior / Hustle Award', 'Unselfish blocking, pursuit & 100% effort snap after snap'],
];

// ============================================================================
// 1. BROADCAST HIGHLIGHT CAM RECORDER (LIVE CAMERA + BURNED ESPN SCOREBUG)
// ============================================================================
export function drawWebBurnedScorebug(ctx, w, h, game, downDistanceStr, clockStr, periodShort, isRec) {
  const pad = w * 0.04;
  roundRect(ctx, pad, pad, 250, 40, 20, 'rgba(10, 18, 25, 0.84)');
  ctx.fillStyle = isRec ? '#FF4D5E' : '#4ADE80';
  ctx.beginPath();
  ctx.arc(pad + 20, pad + 20, 6.5, 0, Math.PI * 2);
  ctx.fill();
  ctx.fillStyle = '#FFFFFF';
  ctx.textAlign = 'left';
  ctx.font = '800 15.5px system-ui, sans-serif';
  ctx.fillText('SIDELINE FAMILY HD', pad + 34, pad + 25.5);

  const bugL = w * 0.04;
  const bugW = w * 0.92;
  const bugH = 148;
  const bugT = h - h * 0.045 - bugH;

  roundRect(ctx, bugL, bugT, bugW, bugH, 24, 'rgba(12, 21, 30, 0.92)');
  ctx.strokeStyle = 'rgba(255,255,255,0.28)';
  ctx.lineWidth = 2;
  ctx.stroke();

  const teamW = (bugW - 32) / 2;
  roundRect(ctx, bugL + 10, bugT + 10, teamW, 66, 16, game.awayColor || '#C44D21');
  roundRect(ctx, bugL + 22 + teamW, bugT + 10, teamW, 66, 16, game.homeColor || '#1B5E3A');

  ctx.fillStyle = '#FFFFFF';
  ctx.font = '800 20px system-ui, sans-serif';
  const awName = `${game.possession === 'away' ? '🏈 ' : ''}${String(game.awayName || 'AWAY').toUpperCase()}`.slice(0, 14);
  const hmName = `${game.possession === 'home' ? '🏈 ' : ''}${String(game.homeName || 'HOME').toUpperCase()}`.slice(0, 14);
  ctx.textAlign = 'left';
  ctx.fillText(awName, bugL + 22, bugT + 50);
  ctx.fillText(hmName, bugL + 34 + teamW, bugT + 50);

  ctx.textAlign = 'right';
  ctx.font = '900 34px system-ui, sans-serif';
  ctx.fillText(String(game.awayScore ?? 0), bugL + 10 + teamW - 14, bugT + 54);
  ctx.fillText(String(game.homeScore ?? 0), bugL + 22 + teamW * 2 - 14, bugT + 54);

  ctx.textAlign = 'left';
  ctx.fillStyle = '#F5B324';
  ctx.font = '800 18.5px system-ui, sans-serif';
  ctx.fillText(`${periodShort}  ${clockStr}   •   ${downDistanceStr}`, bugL + 16, bugT + 104);

  ctx.fillStyle = '#D2E0EC';
  ctx.font = '600 15.5px system-ui, sans-serif';
  let ticker = game.title || 'Sideline Family Broadcast';
  if (Array.isArray(game.plays) && game.plays.length > 0) {
    const pe = game.plays[0];
    const who = pe.player ? ` (${pe.player})` : '';
    ticker = `LATEST: ${pe.teamName} — ${pe.label}${who}`;
  }
  ctx.fillText(ticker.slice(0, 56), bugL + 16, bugT + 131);
}

export function drawWebAnimatedTurfBackdrop(ctx, w, h, frameTick) {
  const g = ctx.createLinearGradient(0, 0, 0, h);
  g.addColorStop(0, '#0E2A1A');
  g.addColorStop(1, '#18502F');
  ctx.fillStyle = g;
  ctx.fillRect(0, 0, w, h);

  ctx.strokeStyle = 'rgba(255,255,255,0.16)';
  ctx.lineWidth = 2;
  for (let y = 120; y < h - 180; y += 76) {
    ctx.beginPath();
    ctx.moveTo(30, y);
    ctx.lineTo(w - 30, y);
    ctx.stroke();
  }

  const prog = (frameTick % 180) / 180;
  const bx = w * 0.5 + Math.sin(frameTick * 0.14) * 52;
  const by = h * 0.65 - prog * h * 0.28;
  ctx.strokeStyle = 'rgba(245, 179, 36, 0.45)';
  ctx.lineWidth = 6;
  ctx.beginPath();
  ctx.moveTo(w * 0.5, h * 0.67);
  ctx.lineTo(bx, by);
  ctx.stroke();

  ctx.fillStyle = '#B8441B';
  ctx.beginPath();
  ctx.ellipse(bx, by, 20, 12, 0, 0, Math.PI * 2);
  ctx.fill();
  ctx.strokeStyle = '#FFFFFF';
  ctx.lineWidth = 2.5;
  ctx.stroke();
}

export async function shareOrDownloadVideoBlob(blob, ext, title) {
  if (!blob) return;
  const fileName = `SidelineFamily-Highlight.${ext}`;
  const mime = ext === 'mp4' ? 'video/mp4' : 'video/webm';
  try {
    const file = new File([blob], fileName, { type: mime });
    if (navigator.canShare && navigator.canShare({ files: [file] })) {
      await navigator.share({ files: [file], title, text: title });
      return;
    }
  } catch {
    // Fallback to direct download
  }
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = fileName;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 6000);
}

// ============================================================================
// 2. BLUETOOTH SPEAKER / TAILGATE PA STADIUM ANNOUNCER & SOUNDBOARD
// ============================================================================
let paAudioCtx = null;

function getPaAudioCtx() {
  if (typeof window === 'undefined') return null;
  const Ctx = window.AudioContext || window.webkitAudioContext;
  if (!Ctx) return null;
  if (!paAudioCtx) paAudioCtx = new Ctx();
  if (paAudioCtx.state === 'suspended') paAudioCtx.resume();
  return paAudioCtx;
}

export function playWebStadiumOrganCharge() {
  const ctx = getPaAudioCtx();
  if (!ctx) return;
  const notes = [392.0, 523.25, 659.25, 783.99, 659.25, 783.99];
  const durs = [0.13, 0.13, 0.13, 0.24, 0.12, 0.44];
  let t = ctx.currentTime + 0.02;
  notes.forEach((f, idx) => {
    const dur = durs[idx];
    [1, 2, 1.498].forEach((mult, hIdx) => {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = hIdx === 0 ? 'sawtooth' : 'triangle';
      osc.frequency.setValueAtTime(f * mult, t);
      const peak = [0.11, 0.06, 0.04][hIdx];
      gain.gain.setValueAtTime(0.001, t);
      gain.gain.linearRampToValueAtTime(peak, t + 0.02);
      gain.gain.exponentialRampToValueAtTime(0.001, t + dur);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start(t);
      osc.stop(t + dur + 0.02);
    });
    t += dur + 0.015;
  });
}

export function playWebCrowdTouchdownRoar() {
  const ctx = getPaAudioCtx();
  if (!ctx) return;
  const len = Math.floor(ctx.sampleRate * 1.05);
  const buf = ctx.createBuffer(1, len, ctx.sampleRate);
  const data = buf.getChannelData(0);
  let b0 = 0;
  let b1 = 0;
  for (let i = 0; i < len; i += 1) {
    const w = Math.random() * 2 - 1;
    b0 = 0.88 * b0 + 0.12 * w;
    b1 = 0.95 * b1 + 0.05 * w;
    const t = i / ctx.sampleRate;
    const env = Math.min(1, t / 0.15) * Math.max(0, 1 - Math.max(0, (t - 0.35) / 0.7));
    data[i] = (b0 - b1) * 1.9 * env;
  }
  const src = ctx.createBufferSource();
  src.buffer = buf;
  const gain = ctx.createGain();
  gain.gain.value = 0.35;
  src.connect(gain);
  gain.connect(ctx.destination);
  src.start();
}

export function playWebThirdDownBell() {
  const ctx = getPaAudioCtx();
  if (!ctx) return;
  const now = ctx.currentTime + 0.01;
  [164.81, 329.63, 493.88, 830.61].forEach((freq, idx) => {
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = 'sine';
    osc.frequency.setValueAtTime(freq, now);
    gain.gain.setValueAtTime([0.16, 0.11, 0.07, 0.05][idx], now);
    gain.gain.exponentialRampToValueAtTime(0.0008, now + 0.95);
    osc.connect(gain);
    gain.connect(ctx.destination);
    osc.start(now);
    osc.stop(now + 0.96);
  });
}

export function loadWebPaMode() {
  try {
    return Number(localStorage.getItem('sideline_web_pa_mode') || 0);
  } catch {
    return 0;
  }
}

export function saveWebPaMode(mode) {
  try {
    localStorage.setItem('sideline_web_pa_mode', String(mode));
  } catch {
    // Ignored
  }
}

export function loadWebWatchHapticsEnabled() {
  try {
    return localStorage.getItem('sideline_web_watch_haptics') !== 'false';
  } catch {
    return true;
  }
}

export function saveWebWatchHapticsEnabled(on) {
  try {
    localStorage.setItem('sideline_web_watch_haptics', String(Boolean(on)));
  } catch {
    // Ignored
  }
}

export function speakWebPaText(text) {
  if (typeof window === 'undefined' || !window.speechSynthesis || !text) return;
  try {
    window.speechSynthesis.cancel();
    const utt = new SpeechSynthesisUtterance(text);
    utt.lang = 'en-US';
    utt.pitch = 0.95;
    utt.rate = 1.04;
    window.speechSynthesis.speak(utt);
  } catch {
    // Ignored
  }
}

export function buildScoreCalloutSpeech(game) {
  if (game.awayScore === game.homeScore) {
    return `We are tied at ${game.awayScore} apiece!`;
  }
  const leader = game.awayScore > game.homeScore ? game.awayName : game.homeName;
  const hi = Math.max(game.awayScore, game.homeScore);
  const lo = Math.min(game.awayScore, game.homeScore);
  return `${leader} leads, ${hi} to ${lo}!`;
}

export function announceWebPlayIfEnabled(game, { side, points, label, player, isTD }) {
  const mode = loadWebPaMode();
  if (!mode || !game) return;
  const lower = String(label || '').toLowerCase();
  const isBig =
    isTD ||
    points > 0 ||
    lower.includes('interception') ||
    lower.includes('turnover') ||
    lower.includes('fumble') ||
    lower.includes('sack');
  if (mode === 1 && !isBig) return;

  const teamName = side === 'away' ? game.awayName : game.homeName;
  const cleanPlayer = String(player || '').replace('#', 'Number ').trim();
  let msg = '';
  if (isTD) {
    playWebCrowdTouchdownRoar();
    msg = `Touchdown, ${teamName}! ${cleanPlayer ? `${cleanPlayer}! ` : ''}${buildScoreCalloutSpeech(game)}`;
  } else if (points >= 3 || lower.includes('field goal')) {
    msg = `Field goal is good for ${teamName}! ${buildScoreCalloutSpeech(game)}`;
  } else if (lower.includes('safety')) {
    playWebCrowdTouchdownRoar();
    msg = `Safety on the play! Two points for ${teamName}! ${buildScoreCalloutSpeech(game)}`;
  } else if (points === 1 || points === 2) {
    msg = `Conversion is good! ${buildScoreCalloutSpeech(game)}`;
  } else if (lower.includes('interception') || lower.includes('turnover')) {
    msg = `Turnover on the field! ${teamName} takes over, first down!`;
  } else if (mode === 2) {
    const ord = ['First', 'Second', 'Third', 'Fourth'][game.down - 1] || 'First';
    const offTeam = game.possession === 'away' ? game.awayName : game.homeName;
    msg = `${teamName}, ${label}${cleanPlayer ? `, ${cleanPlayer}` : ''}. ${ord} down and ${game.yardsToGo} for ${offTeam}.`;
  }
  if (msg) {
    setTimeout(() => speakWebPaText(msg), isTD ? 550 : 90);
  }
}

// ============================================================================
// 4. PLAYOFF BRACKET, JAMBOREE & OFFICIAL BAYFL TIEBREAKER ENGINE
// ============================================================================
export function seedWebTeamsWithBayflTiebreakers(savedGames, currentDraft, countNeeded = 6) {
  const map = new Map();
  const h2h = new Map();
  const cfg = loadBayflSeasonConfig();

  const getTeam = (name, color) => {
    const k = String(name || 'Team').trim() || 'Team';
    if (!map.has(k)) {
      map.set(k, { name: k, color: color || '#1B5E3A', wins: 0, losses: 0, ties: 0, pf: 0, pa: 0, seed: 1 });
    }
    return map.get(k);
  };

  const games = Array.isArray(savedGames) && savedGames.length > 0 ? savedGames : [];
  for (const g of games) {
    if (!g) continue;
    const aw = getTeam(g.awayName, g.awayColor);
    const hm = getTeam(g.homeName, g.homeColor);
    const as = Number(g.awayScore) || 0;
    const hs = Number(g.homeScore) || 0;
    aw.pf += as;
    aw.pa += hs;
    hm.pf += hs;
    hm.pa += as;
    const k1 = `${aw.name}::${hm.name}`;
    const k2 = `${hm.name}::${aw.name}`;
    if (as > hs) {
      aw.wins += 1;
      hm.losses += 1;
      h2h.set(k1, (h2h.get(k1) || 0) + 1);
      h2h.set(k2, (h2h.get(k2) || 0) - 1);
    } else if (hs > as) {
      hm.wins += 1;
      aw.losses += 1;
      h2h.set(k2, (h2h.get(k2) || 0) + 1);
      h2h.set(k1, (h2h.get(k1) || 0) - 1);
    } else {
      aw.ties += 1;
      hm.ties += 1;
    }
  }

  const list = [...map.values()].sort((a, b) => {
    const ap = a.wins * 2 + a.ties;
    const bp = b.wins * 2 + b.ties;
    if (bp !== ap) return bp - ap;
    const direct = h2h.get(`${a.name}::${b.name}`) || 0;
    if (direct !== 0) return direct > 0 ? -1 : 1;
    if (a.pa !== b.pa) return a.pa - b.pa; // Official BAYFL defensive tiebreaker: fewest PA!
    return b.pf - b.pa - (a.pf - a.pa);
  });

  const clubs = (cfg.clubs || DEFAULT_BAYFL_2026_CLUBS).filter((c) => c.active !== false);
  for (const club of clubs) {
    if (list.length >= countNeeded) break;
    const full = club.mascot ? `${club.organization} ${club.mascot}` : club.organization;
    if (!list.some((t) => t.name.toLowerCase() === full.toLowerCase())) {
      list.push({ name: full, color: club.primaryHex || '#1B5E3A', wins: 0, losses: 0, ties: 0, pf: 0, pa: 0, seed: 1 });
    }
  }

  while (list.length < countNeeded) {
    list.push({
      name: `Seed Team ${list.length + 1}`,
      color: list.length % 2 === 0 ? '#C44D21' : '#1B5E3A',
      wins: 0,
      losses: 0,
      ties: 0,
      pf: 0,
      pa: 0,
      seed: 1,
    });
  }

  list.forEach((t, idx) => {
    t.seed = idx + 1;
  });
  return list;
}

export function generateWebPlayoffBracket(format, savedGames, currentDraft) {
  const yr = loadBayflSeasonConfig().seasonYear || '2026';
  const mk = (id, roundLabel, fieldSlot, aw, hm, nextMatchId = '', nextSlot = '') => ({
    id,
    roundLabel,
    fieldSlot,
    awayName: typeof aw === 'string' ? aw : `#${aw.seed} ${aw.name}`,
    awayColor: typeof aw === 'string' ? '#475569' : aw.color,
    awayScore: -1,
    homeName: typeof hm === 'string' ? hm : `#${hm.seed} ${hm.name}`,
    homeColor: typeof hm === 'string' ? '#334155' : hm.color,
    homeScore: -1,
    status: 'scheduled',
    nextMatchId,
    nextSlot,
  });

  let title = `${yr} BAYFL 6-Team Playoff Bracket (Top 2 Byes)`;
  const matches = [];

  if (format === 'bracket_4') {
    const s = seedWebTeamsWithBayflTiebreakers(savedGames, currentDraft, 4);
    title = `${yr} 4-Team Championship Playoff Bracket`;
    matches.push(mk('SF1', 'Semifinal 1', 'Field 1 • 10:00 AM', s[3], s[0], 'CHAMP', 'home'));
    matches.push(mk('SF2', 'Semifinal 2', 'Field 2 • 10:00 AM', s[2], s[1], 'CHAMP', 'away'));
    matches.push(mk('CHAMP', '🏆 Championship Final', 'Main Stadium • 1:00 PM', 'Winner SF2', 'Winner SF1'));
  } else if (format === 'bracket_8') {
    const s = seedWebTeamsWithBayflTiebreakers(savedGames, currentDraft, 8);
    title = `${yr} 8-Team Tournament Bracket`;
    matches.push(mk('QF1', 'Quarterfinal 1', 'Field 1 • 9:00 AM', s[7], s[0], 'SF1', 'home'));
    matches.push(mk('QF2', 'Quarterfinal 2', 'Field 2 • 9:00 AM', s[4], s[3], 'SF1', 'away'));
    matches.push(mk('QF3', 'Quarterfinal 3', 'Field 1 • 10:30 AM', s[5], s[2], 'SF2', 'away'));
    matches.push(mk('QF4', 'Quarterfinal 4', 'Field 2 • 10:30 AM', s[6], s[1], 'SF2', 'home'));
    matches.push(mk('SF1', 'Semifinal 1', 'Field 1 • 12:30 PM', 'Winner QF2', 'Winner QF1', 'CHAMP', 'home'));
    matches.push(mk('SF2', 'Semifinal 2', 'Field 2 • 12:30 PM', 'Winner QF3', 'Winner QF4', 'CHAMP', 'away'));
    matches.push(mk('CHAMP', '🏆 Championship Final', 'Main Stadium • 2:30 PM', 'Winner SF2', 'Winner SF1'));
  } else if (format === 'jamboree_6') {
    const s = seedWebTeamsWithBayflTiebreakers(savedGames, currentDraft, 6);
    title = `${yr} Saturday Multi-Field Flag Jamboree`;
    matches.push(mk('J1', 'Wave 1', 'Field 1 • 9:00 AM', s[1], s[0]));
    matches.push(mk('J2', 'Wave 1', 'Field 2 • 9:00 AM', s[3], s[2]));
    matches.push(mk('J3', 'Wave 1', 'Field 3 • 9:00 AM', s[5], s[4]));
    matches.push(mk('J4', 'Wave 2', 'Field 1 • 10:15 AM', s[2], s[0]));
    matches.push(mk('J5', 'Wave 2', 'Field 2 • 10:15 AM', s[4], s[1]));
    matches.push(mk('J6', 'Wave 2', 'Field 3 • 10:15 AM', s[5], s[3]));
  } else {
    const s = seedWebTeamsWithBayflTiebreakers(savedGames, currentDraft, 6);
    format = 'bayfl_6';
    matches.push(mk('QF1', 'Quarterfinal A (#3 vs #6)', 'Field 2 • Sat 10:00 AM', s[5], s[2], 'SF2', 'away'));
    matches.push(mk('QF2', 'Quarterfinal B (#4 vs #5)', 'Field 1 • Sat 10:00 AM', s[4], s[3], 'SF1', 'away'));
    const sf1 = mk('SF1', 'Semifinal 1 (#1 Bye Host)', 'Field 1 • Sun 1:00 PM', 'Winner #4/#5', s[0], 'CHAMP', 'home');
    const sf2 = mk('SF2', 'Semifinal 2 (#2 Bye Host)', 'Field 2 • Sun 1:00 PM', 'Winner #3/#6', s[1], 'CHAMP', 'away');
    matches.push(sf1, sf2);
    matches.push(mk('CHAMP', '🏆 BAYFL Championship Final', 'Main Stadium • Sun 3:30 PM', 'Winner SF2', 'Winner SF1'));
  }

  const state = { title, format, matches };
  saveWebPlayoffBracket(state);
  return state;
}

export function loadWebPlayoffBracket(savedGames, currentDraft) {
  try {
    const raw = localStorage.getItem('sideline_web_playoff_bracket_v1');
    if (raw) {
      const parsed = JSON.parse(raw);
      if (parsed && Array.isArray(parsed.matches) && parsed.matches.length > 0) return parsed;
    }
  } catch {
    // Ignored
  }
  return generateWebPlayoffBracket('bayfl_6', savedGames, currentDraft);
}

export function saveWebPlayoffBracket(state) {
  try {
    localStorage.setItem('sideline_web_playoff_bracket_v1', JSON.stringify(state));
  } catch {
    // Ignored
  }
}

export function getActiveWebBracketMatchId() {
  try {
    return localStorage.getItem('sideline_web_active_bracket_match') || '';
  } catch {
    return '';
  }
}

export function setActiveWebBracketMatchId(id) {
  try {
    if (id) localStorage.setItem('sideline_web_active_bracket_match', id);
    else localStorage.removeItem('sideline_web_active_bracket_match');
  } catch {
    // Ignored
  }
}

export function onWebScoreboardGameFinal(game, savedGames) {
  const activeId = getActiveWebBracketMatchId();
  if (!activeId || !game) return '';
  const bracket = loadWebPlayoffBracket(savedGames, game);
  const match = bracket.matches.find((m) => m.id === activeId);
  if (!match) return '';

  match.awayScore = game.awayScore;
  match.homeScore = game.homeScore;
  match.status = 'final';

  const awayWon = game.awayScore >= game.homeScore;
  const winName = awayWon ? match.awayName : match.homeName;
  const winColor = awayWon ? match.awayColor : match.homeColor;
  let note = `🏆 Bracket Updated: ${winName} won ${match.roundLabel}!`;

  if (match.nextMatchId) {
    const next = bracket.matches.find((m) => m.id === match.nextMatchId);
    if (next) {
      if (match.nextSlot === 'away') {
        next.awayName = winName;
        next.awayColor = winColor;
      } else {
        next.homeName = winName;
        next.homeColor = winColor;
      }
      note = `🏆 Bracket Auto-Advance: ${winName} advances to ${next.roundLabel}!`;
    }
  }
  setActiveWebBracketMatchId('');
  saveWebPlayoffBracket(bracket);
  return note;
}

export async function exportWebBracketPng(bracket) {
  const W = 1400;
  const H = Math.max(760, 170 + bracket.matches.length * 124);
  const canvas = document.createElement('canvas');
  canvas.width = W;
  canvas.height = H;
  const ctx = canvas.getContext('2d');

  const g = ctx.createLinearGradient(0, 0, W, H);
  g.addColorStop(0, '#0A1219');
  g.addColorStop(1, '#12232E');
  ctx.fillStyle = g;
  ctx.fillRect(0, 0, W, H);

  ctx.textAlign = 'center';
  ctx.fillStyle = '#F5B324';
  ctx.font = '800 34px system-ui, sans-serif';
  ctx.fillText(`🏆 ${String(bracket.title || 'PLAYOFF BRACKET').toUpperCase()}`, W / 2, 64);

  ctx.fillStyle = '#9EB0BE';
  ctx.font = '600 20px system-ui, sans-serif';
  ctx.fillText('Official BAYFL Tiebreakers: Standings Pts (2/1/0)  →  Head-to-Head  →  Fewest Points Allowed', W / 2, 102);

  let y = 136;
  bracket.matches.forEach((m) => {
    roundRect(ctx, 56, y, W - 112, 104, 24, '#182634');
    ctx.textAlign = 'left';
    ctx.fillStyle = '#F5B324';
    ctx.font = '700 20px system-ui, sans-serif';
    ctx.fillText(`${m.roundLabel}  •  ${m.fieldSlot}`, 84, y + 34);

    roundRect(ctx, 84, y + 48, 566, 42, 12, m.awayColor || '#C44D21');
    roundRect(ctx, 710, y + 48, W - 794, 42, 12, m.homeColor || '#1B5E3A');

    ctx.fillStyle = '#FFFFFF';
    ctx.font = '700 21px system-ui, sans-serif';
    const awTxt = `${m.awayName}${m.awayScore >= 0 ? `   [${m.awayScore}]` : ''}`;
    const hmTxt = `${m.homeName}${m.homeScore >= 0 ? `   [${m.homeScore}]` : ''}`;
    ctx.fillText(awTxt.slice(0, 36), 100, y + 76);
    ctx.fillText(hmTxt.slice(0, 36), 726, y + 76);

    ctx.textAlign = 'center';
    ctx.fillStyle = '#9EB0BE';
    ctx.fillText('VS', 680, y + 76);
    y += 120;
  });

  await shareOrDownloadPngCanvas(canvas, 'SidelineFamily-Playoff-Bracket.png', `🏆 ${bracket.title}`);
}

// ============================================================================
// 5. HOMETOWN SPORTS GAZETTE STORY & GOLD-FOIL YOUTH AWARD CERTIFICATES
// ============================================================================
export function buildWebGazetteStory(game, levelSpec, weatherSummary = '') {
  const dateStr = new Date().toLocaleDateString('en-US', {
    weekday: 'long',
    month: 'long',
    day: 'numeric',
    year: 'numeric',
  });
  const dateline = `SIDELINE GAZETTE SPORTS DESK • ${dateStr.toUpperCase()}`;
  const tied = game.awayScore === game.homeScore;
  const awayWon = game.awayScore > game.homeScore;
  const winner = awayWon ? game.awayName : game.homeName;
  const loser = awayWon ? game.homeName : game.awayName;
  const hi = Math.max(game.awayScore, game.homeScore);
  const lo = Math.min(game.awayScore, game.homeScore);
  const margin = hi - lo;
  const shortLvl = levelSpec?.shortName || 'Football';

  let headline;
  let subhead;
  if (tied) {
    headline = `${game.awayName.toUpperCase()} AND ${game.homeName.toUpperCase()} BATTLE TO ${hi}–${lo} THRILLER`;
    subhead = `Neither sideline flinches in hard-fought ${shortLvl} showdown`;
  } else if (margin <= 8) {
    headline = `${winner.toUpperCase()} EDGES ${loser.toUpperCase()} ${hi}–${lo} IN DOWN-TO-THE-WIRE CLASSIC`;
    subhead = `Clutch late-game execution seals one-possession ${shortLvl} victory`;
  } else if (lo === 0) {
    headline = `${winner.toUpperCase()} PITCHES DOMINANT ${hi}–0 SHUTOUT OVER ${loser.toUpperCase()}`;
    subhead = `Lockdown defense and explosive drives power wire-to-wire statement win`;
  } else {
    headline = `${winner.toUpperCase()} ROLLS PAST ${loser.toUpperCase()}, ${hi}–${lo}`;
    subhead = `Balanced scoring attack lights up the scoreboard in ${shortLvl} action`;
  }

  const pStats = new Map();
  let scoringCount = 0;
  for (const pe of game.plays || []) {
    if ((pe.points || 0) > 0) scoringCount += 1;
    if (pe.player) {
      const k = pe.player.trim();
      if (!pStats.has(k)) pStats.set(k, { tag: k, pts: 0, tds: 0, hl: 0 });
      const s = pStats.get(k);
      s.pts += Number(pe.points) || 0;
      if ((pe.points || 0) >= 6) s.tds += 1;
      if ((pe.points || 0) === 0) s.hl += 1;
    }
  }
  const stars = [...pStats.values()].sort((a, b) => b.pts - a.pts || b.hl - a.hl);
  const drives = buildWebDriveChart(game, levelSpec?.defaultStartYard || 20);

  const paras = [];
  let lead = tied
    ? `In a back-and-forth ${levelSpec?.fullName || shortLvl} battle featuring ${game.title}, ${game.awayName} and ${game.homeName} traded big plays all day before finishing deadlocked at ${hi}–${lo}.`
    : `${winner} delivered a memorable ${levelSpec?.fullName || shortLvl} performance in ${game.title}, topping ${loser} by a final score of ${hi}–${lo}.`;
  if (weatherSummary) {
    lead += ` Played under ${weatherSummary} conditions, both sidelines brought playoff-caliber energy from the opening whistle.`;
  }
  paras.push(lead);

  if (stars.length > 0) {
    let starLine = `HEADLINE PLAYMAKERS: ${stars[0].tag} paced the highlight reel with ${stars[0].pts} points (${stars[0].tds} touchdowns and ${stars[0].hl} key field highlights).`;
    if (stars.length > 1) {
      starLine += ` ${stars[1].tag} also made a major impact with ${stars[1].pts} points and ${stars[1].hl} hustle plays.`;
    }
    paras.push(starLine);
  }

  paras.push(
    `BY THE NUMBERS: Across ${Math.max(1, (game.plays || []).length)} logged plays and ${drives.length} charted offensive possessions, the teams combined for ${game.awayScore + game.homeScore} total points across ${scoringCount} scoring strikes. ${game.awayName} posted period totals of [${(game.awayPeriodScores || []).join('-')}], while ${game.homeName} answered with [${(game.homePeriodScores || []).join('-')}].`
  );

  const topPlays = (game.plays || []).slice(0, 5);
  if (topPlays.length > 0) {
    paras.push(
      'KEY PLAY LOG HIGHLIGHTS:\n' +
        topPlays
          .map((pe) => {
            const who = pe.player ? ` (${pe.player})` : '';
            return `• ${pe.periodLabel} ${pe.time} — ${pe.teamName}: ${pe.label}${who} [${pe.awayScore}–${pe.homeScore}]`;
          })
          .join('\n')
    );
  }

  return {
    headline,
    subhead,
    dateline,
    bodyText: paras.join('\n\n'),
    starsOfGame: stars.slice(0, 3).map((s) => `${s.tag} (${s.pts} pts, ${s.tds} TD, ${s.hl} HL)`),
  };
}

export async function exportWebGazetteFrontPagePng(game, levelSpec, weatherSummary = '') {
  const st = buildWebGazetteStory(game, levelSpec, weatherSummary);
  const W = 1080;
  const H = 1380;
  const canvas = document.createElement('canvas');
  canvas.width = W;
  canvas.height = H;
  const ctx = canvas.getContext('2d');

  ctx.fillStyle = '#0E161E';
  ctx.fillRect(0, 0, W, H);
  roundRect(ctx, 36, 36, W - 72, H - 72, 24, '#F6F1E3');

  ctx.fillStyle = '#111827';
  ctx.textAlign = 'center';
  ctx.font = '900 52px Georgia, serif';
  ctx.fillText('THE SIDELINE GAZETTE', W / 2, 118);

  ctx.strokeStyle = '#111827';
  ctx.lineWidth = 3;
  ctx.beginPath();
  ctx.moveTo(72, 138);
  ctx.lineTo(W - 72, 138);
  ctx.moveTo(72, 180);
  ctx.lineTo(W - 72, 180);
  ctx.stroke();

  ctx.fillStyle = '#374151';
  ctx.font = '700 18px system-ui, sans-serif';
  ctx.fillText(st.dateline, W / 2, 166);

  ctx.fillStyle = '#111827';
  ctx.font = '800 34px Georgia, serif';
  let y = drawWrappedCanvasText(ctx, st.headline, W / 2, 232, W - 150, 40, true);

  ctx.fillStyle = '#4B5563';
  ctx.font = 'italic 23px Georgia, serif';
  y = drawWrappedCanvasText(ctx, st.subhead, W / 2, y + 10, W - 160, 30, true);

  y += 16;
  roundRect(ctx, 72, y, W - 144, 114, 18, '#111827');
  roundRect(ctx, 86, y + 14, 434, 86, 14, game.awayColor || '#C44D21');
  roundRect(ctx, 560, y + 14, 434, 86, 14, game.homeColor || '#1B5E3A');

  ctx.fillStyle = '#FFFFFF';
  ctx.font = '800 26px system-ui, sans-serif';
  ctx.textAlign = 'left';
  ctx.fillText(String(game.awayName || 'AWAY').toUpperCase().slice(0, 15), 104, y + 66);
  ctx.fillText(String(game.homeName || 'HOME').toUpperCase().slice(0, 15), 578, y + 66);
  ctx.textAlign = 'right';
  ctx.font = '900 44px system-ui, sans-serif';
  ctx.fillText(String(game.awayScore ?? 0), 502, y + 72);
  ctx.fillText(String(game.homeScore ?? 0), W - 104, y + 72);

  y += 156;
  ctx.fillStyle = '#1F2937';
  ctx.font = '22px Georgia, serif';
  for (const line of st.bodyText.split('\n')) {
    if (!line.trim()) {
      y += 12;
      continue;
    }
    if (y > H - 190) break;
    y = drawWrappedCanvasText(ctx, line.trim(), 76, y, W - 152, 30, false);
    y += 8;
  }

  ctx.textAlign = 'center';
  ctx.fillStyle = '#6B7280';
  ctx.font = '600 18px system-ui, sans-serif';
  ctx.fillText('Published by Sideline Family  •  sideline-family.cloud.run', W / 2, H - 56);

  await shareOrDownloadPngCanvas(canvas, 'SidelineFamily-Gazette.png', `📰 ${st.headline}`);
}

export async function exportWebYouthAwardCertificatePng(
  game,
  levelSpec,
  playerName,
  teamSide,
  awardTitle,
  awardSubtitle
) {
  const W = 1400;
  const H = 1000;
  const canvas = document.createElement('canvas');
  canvas.width = W;
  canvas.height = H;
  const ctx = canvas.getContext('2d');

  const g = ctx.createLinearGradient(0, 0, W, H);
  g.addColorStop(0, '#0A131C');
  g.addColorStop(1, '#152736');
  ctx.fillStyle = g;
  ctx.fillRect(0, 0, W, H);

  ctx.strokeStyle = '#F5B324';
  ctx.lineWidth = 10;
  ctx.strokeRect(36, 36, W - 72, H - 72);
  ctx.strokeStyle = 'rgba(253, 230, 138, 0.6)';
  ctx.lineWidth = 3;
  ctx.strokeRect(56, 56, W - 112, H - 112);

  const teamColor = teamSide === 'home' ? game.homeColor || '#1B5E3A' : game.awayColor || '#C44D21';
  const teamName = teamSide === 'home' ? game.homeName : game.awayName;
  roundRect(ctx, 180, 96, W - 360, 82, 41, teamColor);

  ctx.fillStyle = '#FFFFFF';
  ctx.textAlign = 'center';
  ctx.font = '800 30px system-ui, sans-serif';
  ctx.fillText(
    `${String(teamName).toUpperCase()}  •  ${String(levelSpec?.shortName || 'FOOTBALL').toUpperCase()} OFFICIAL AWARD`,
    W / 2,
    148
  );

  const cleanAward = String(awardTitle || 'GAME BALL MVP')
    .replace(/^[^A-Za-z0-9]+/, '')
    .trim()
    .toUpperCase();
  ctx.fillStyle = '#F5B324';
  ctx.font = '900 52px Georgia, serif';
  ctx.fillText(cleanAward, W / 2, 276);

  ctx.fillStyle = '#B9CAD8';
  ctx.font = '600 26px system-ui, sans-serif';
  ctx.fillText('PROUDLY PRESENTED TO', W / 2, 356);

  const who = String(playerName || 'STAR ATHLETE').trim() || 'STAR ATHLETE';
  ctx.fillStyle = '#FFFFFF';
  ctx.font = '900 76px Georgia, serif';
  ctx.fillText(who.slice(0, 26), W / 2, 458);

  ctx.strokeStyle = '#F5B324';
  ctx.lineWidth = 4;
  ctx.beginPath();
  ctx.moveTo(310, 486);
  ctx.lineTo(W - 310, 486);
  ctx.stroke();

  ctx.fillStyle = '#E2ECF5';
  ctx.font = 'italic 28px system-ui, sans-serif';
  ctx.fillText(awardSubtitle || '', W / 2, 554);

  let pts = 0;
  let tds = 0;
  let hl = 0;
  for (const pe of game.plays || []) {
    if (String(pe.player || '').toLowerCase() === who.toLowerCase()) {
      pts += Number(pe.points) || 0;
      if ((pe.points || 0) >= 6) tds += 1;
      if ((pe.points || 0) === 0) hl += 1;
    }
  }
  const snaps = Number(game.playerSnaps?.[who]) || 0;

  roundRect(ctx, 220, 602, W - 440, 104, 26, '#1A2D3D');
  ctx.fillStyle = '#F5B324';
  ctx.font = '800 29px system-ui, sans-serif';
  ctx.fillText(
    `GAME PERFORMANCE:  ${pts} PTS   •   ${tds} TD   •   ${hl} HIGHLIGHTS${snaps ? `   •   ${snaps} SNAPS` : ''}`,
    W / 2,
    665
  );

  const dateStr = new Date().toLocaleDateString('en-US', { month: 'long', day: 'numeric', year: 'numeric' });
  ctx.fillStyle = '#D0DCE6';
  ctx.font = '700 26px system-ui, sans-serif';
  ctx.fillText(`${game.awayName} ${game.awayScore}  —  ${game.homeScore} ${game.homeName}   •   ${dateStr}`, W / 2, 792);

  ctx.fillStyle = '#8FA4B5';
  ctx.font = '600 21px system-ui, sans-serif';
  ctx.fillText('HEAD COACH / FAMILY SCOREKEEPER  •  SIDELINE FAMILY OFFICIAL AWARD', W / 2, 892);

  await shareOrDownloadPngCanvas(canvas, 'SidelineFamily-Player-Award.png', `${awardTitle} — ${who}`);
}

function drawWrappedCanvasText(ctx, text, x, startY, maxWidth, lineHeight, centered) {
  ctx.textAlign = centered ? 'center' : 'left';
  const words = String(text || '').split(/\s+/);
  let line = '';
  let y = startY;
  for (const w of words) {
    const test = line ? `${line} ${w}` : w;
    if (ctx.measureText(test).width > maxWidth && line) {
      ctx.fillText(line, x, y);
      line = w;
      y += lineHeight;
    } else {
      line = test;
    }
  }
  if (line) {
    ctx.fillText(line, x, y);
    y += lineHeight;
  }
  return y;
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

async function shareOrDownloadPngCanvas(canvas, fileName, title) {
  const blob = await new Promise((res) => canvas.toBlob(res, 'image/png'));
  if (!blob) return;
  try {
    const file = new File([blob], fileName, { type: 'image/png' });
    if (navigator.canShare && navigator.canShare({ files: [file] })) {
      await navigator.share({ files: [file], title, text: title });
      return;
    }
  } catch {
    // Fallback to download
  }
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = fileName;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 5000);
}
