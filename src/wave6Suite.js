/**
 * Wave 6 Flagship Pro-Sports Suite (v4.1.0 — Web Companion Module):
 * 1. Landscape "Tailgate Tablet / TV Jumbotron" Arena Display + Touchdown Fireworks Canvas
 * 2. Youth Athlete Combine & Speed/Agility Progress Lab (40-Yd Reaction Stopwatch + Gauges)
 * 3. Sideline Push-to-Talk "Coach Headset" Walkie-Talkie Over Crew Co-Op (/api/crew-sync/ptt)
 * 4. Interactive Visual Offensive & Defensive Depth Chart / Formation Turf Board + PNG Export
 * 5. Full Season Backup Vault (1-Tap .sideline.json Export & Restore)
 */

const KEY_WEB_COMBINE = 'sideline_web_combine_v1';
const KEY_WEB_FORMATIONS = 'sideline_web_formations_v1';

// ============================================================================
// PILLAR 1: JUMBOTRON TOUCHDOWN FIREWORKS PARTICLE ENGINE
// ============================================================================
export function launchJumbotronFireworks(canvas, hexA = '#FCC934', hexB = '#38BDF8') {
  if (!canvas) return () => {};
  const ctx = canvas.getContext('2d');
  const dpr = Math.min(2, window.devicePixelRatio || 1);
  const resize = () => {
    canvas.width = Math.max(320, Math.floor(canvas.clientWidth * dpr));
    canvas.height = Math.max(240, Math.floor(canvas.clientHeight * dpr));
  };
  resize();

  const particles = [];
  const colors = [hexA, hexB, '#FCC934', '#FFFFFF'];
  for (let burst = 0; burst < 4; burst++) {
    const cx = canvas.width * (0.2 + burst * 0.2);
    const cy = canvas.height * (0.22 + (burst % 2) * 0.14);
    const col = colors[burst % colors.length];
    for (let i = 0; i < 36; i++) {
      const ang = (Math.PI * 2 * i) / 36 + Math.random() * 0.18;
      const spd = (2.4 + Math.random() * 5.8) * dpr;
      particles.push({
        x: cx,
        y: cy,
        vx: Math.cos(ang) * spd,
        vy: Math.sin(ang) * spd - 1.2 * dpr,
        alpha: 1,
        color: col,
        r: (2.2 + Math.random() * 2.6) * dpr,
      });
    }
  }

  let raf = 0;
  const tick = () => {
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    let alive = 0;
    for (const p of particles) {
      if (p.alpha <= 0.02) continue;
      alive++;
      p.x += p.vx;
      p.y += p.vy;
      p.vy += 0.11 * dpr;
      p.vx *= 0.985;
      p.alpha *= 0.965;
      ctx.globalAlpha = Math.max(0, p.alpha);
      ctx.fillStyle = p.color;
      ctx.beginPath();
      ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2);
      ctx.fill();
    }
    ctx.globalAlpha = 1;
    if (alive > 0) {
      raf = requestAnimationFrame(tick);
    } else {
      ctx.clearRect(0, 0, canvas.width, canvas.height);
    }
  };
  raf = requestAnimationFrame(tick);
  return () => cancelAnimationFrame(raf);
}

// ============================================================================
// PILLAR 2: YOUTH ATHLETE COMBINE & SPEED/AGILITY LAB
// ============================================================================
export function loadWebCombineRecords() {
  try {
    const raw = localStorage.getItem(KEY_WEB_COMBINE);
    if (!raw) return {};
    const parsed = JSON.parse(raw);
    return parsed && typeof parsed === 'object' ? parsed : {};
  } catch {
    return {};
  }
}

export function saveWebCombineRecord(athleteKey, entry) {
  const all = loadWebCombineRecords();
  const cur = all[athleteKey] || {};
  const dash = Number(entry.fortyYdSec) || cur.fortyYdSec || 0;
  const shuttle = Number(entry.shuttleSec) || cur.shuttleSec || 0;
  const broadIn = Number(entry.broadJumpIn) || cur.broadJumpIn || 0;
  const throwYd = Number(entry.throwDistYd) || cur.throwDistYd || 0;
  const reactionMs = Number(entry.reactionMs) || cur.reactionMs || 0;

  all[athleteKey] = {
    fortyYdSec: dash > 0 ? Number(dash.toFixed(2)) : 0,
    shuttleSec: shuttle > 0 ? Number(shuttle.toFixed(2)) : 0,
    broadJumpIn: broadIn > 0 ? Math.round(broadIn) : 0,
    throwDistYd: throwYd > 0 ? Math.round(throwYd) : 0,
    reactionMs: reactionMs > 0 ? Math.round(reactionMs) : 0,
    updatedAt: new Date().toISOString(),
  };
  try {
    localStorage.setItem(KEY_WEB_COMBINE, JSON.stringify(all));
  } catch {
    // Ignored
  }
  return all[athleteKey];
}

export function computeCombineRatings(rec) {
  if (!rec) return { spd: 0, agi: 0, pwr: 0, arm: 0, ovr: 0 };
  const spd = rec.fortyYdSec > 0
    ? Math.max(65, Math.min(99, Math.round(99 - (rec.fortyYdSec - 4.35) * 11.5)))
    : 0;
  const agi = rec.shuttleSec > 0
    ? Math.max(65, Math.min(99, Math.round(99 - (rec.shuttleSec - 4.1) * 11)))
    : 0;
  const pwr = rec.broadJumpIn > 0
    ? Math.max(65, Math.min(99, Math.round(62 + (rec.broadJumpIn - 48) * 0.52)))
    : 0;
  const arm = rec.throwDistYd > 0
    ? Math.max(65, Math.min(99, Math.round(60 + rec.throwDistYd * 0.72)))
    : 0;
  const active = [spd, agi, pwr, arm].filter((v) => v > 0);
  const ovr = active.length > 0 ? Math.round(active.reduce((a, b) => a + b, 0) / active.length) : 0;
  return { spd, agi, pwr, arm, ovr };
}

// ============================================================================
// PILLAR 3: SIDELINE PUSH-TO-TALK "COACH HEADSET" WALKIE-TALKIE AUDIO
// ============================================================================
export function playWalkieTalkieChirp(audioCtx) {
  if (!audioCtx) return;
  try {
    const now = audioCtx.currentTime;
    [1560, 1980].forEach((freq, idx) => {
      const osc = audioCtx.createOscillator();
      const gain = audioCtx.createGain();
      osc.type = 'triangle';
      osc.frequency.setValueAtTime(freq, now + idx * 0.045);
      gain.gain.setValueAtTime(0.11, now + idx * 0.045);
      gain.gain.exponentialRampToValueAtTime(0.001, now + idx * 0.045 + 0.04);
      osc.connect(gain);
      gain.connect(audioCtx.destination);
      osc.start(now + idx * 0.045);
      osc.stop(now + idx * 0.045 + 0.042);
    });
  } catch {
    // Ignored
  }
}

export async function recordThreeSecondPttClip() {
  if (!navigator.mediaDevices?.getUserMedia || typeof MediaRecorder === 'undefined') {
    throw new Error('Microphone unavailable in this browser');
  }
  const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
  const mimeType = MediaRecorder.isTypeSupported?.('audio/webm;codecs=opus')
    ? 'audio/webm;codecs=opus'
    : MediaRecorder.isTypeSupported?.('audio/mp4')
      ? 'audio/mp4'
      : '';
  const recorder = mimeType ? new MediaRecorder(stream, { mimeType }) : new MediaRecorder(stream);
  const chunks = [];
  recorder.ondataavailable = (e) => {
    if (e.data && e.data.size > 0) chunks.push(e.data);
  };

  return new Promise((resolve, reject) => {
    recorder.onerror = (err) => {
      stream.getTracks().forEach((t) => t.stop());
      reject(err);
    };
    recorder.onstop = () => {
      stream.getTracks().forEach((t) => t.stop());
      const finalMime = recorder.mimeType || mimeType || 'audio/webm';
      const blob = new Blob(chunks, { type: finalMime });
      const reader = new FileReader();
      reader.onloadend = () => {
        const dataUrl = String(reader.result || '');
        const comma = dataUrl.indexOf(',');
        resolve({
          audioBase64: comma >= 0 ? dataUrl.slice(comma + 1) : '',
          audioMime: finalMime,
        });
      };
      reader.readAsDataURL(blob);
    };
    recorder.start();
    setTimeout(() => {
      if (recorder.state !== 'inactive') recorder.stop();
    }, 2800);
  });
}

// ============================================================================
// PILLAR 4: INTERACTIVE VISUAL DEPTH CHART / FORMATION FIELD BOARD
// ============================================================================
export const FORMATION_TEMPLATES = {
  bayfl_8v8: {
    label: '8v8 BAYFL Flag',
    slots: [
      { id: 'WR1', role: 'WR', x: 0.14, y: 0.56 },
      { id: 'LT', role: 'OL', x: 0.38, y: 0.56 },
      { id: 'C', role: 'C', x: 0.50, y: 0.56 },
      { id: 'RT', role: 'OL', x: 0.62, y: 0.56 },
      { id: 'WR2', role: 'WR', x: 0.86, y: 0.56 },
      { id: 'SLOT', role: 'SL', x: 0.74, y: 0.64 },
      { id: 'QB', role: 'QB', x: 0.50, y: 0.72 },
      { id: 'RB', role: 'RB', x: 0.38, y: 0.82 },
    ],
  },
  flag_5v5: {
    label: '5v5 Youth Flag',
    slots: [
      { id: 'X', role: 'WR', x: 0.16, y: 0.56 },
      { id: 'C', role: 'C', x: 0.50, y: 0.56 },
      { id: 'Z', role: 'WR', x: 0.84, y: 0.56 },
      { id: 'QB', role: 'QB', x: 0.50, y: 0.73 },
      { id: 'RB', role: 'RB', x: 0.64, y: 0.80 },
    ],
  },
  tackle_11_off: {
    label: '11v11 Offense',
    slots: [
      { id: 'X', role: 'WR', x: 0.10, y: 0.56 },
      { id: 'LT', role: 'LT', x: 0.34, y: 0.56 },
      { id: 'LG', role: 'LG', x: 0.42, y: 0.56 },
      { id: 'C', role: 'C', x: 0.50, y: 0.56 },
      { id: 'RG', role: 'RG', x: 0.58, y: 0.56 },
      { id: 'RT', role: 'RT', x: 0.66, y: 0.56 },
      { id: 'TE', role: 'TE', x: 0.75, y: 0.56 },
      { id: 'Z', role: 'WR', x: 0.90, y: 0.60 },
      { id: 'H', role: 'SL', x: 0.22, y: 0.63 },
      { id: 'QB', role: 'QB', x: 0.50, y: 0.73 },
      { id: 'RB', role: 'RB', x: 0.50, y: 0.86 },
    ],
  },
  tackle_11_def: {
    label: '11v11 Defense',
    slots: [
      { id: 'CB1', role: 'CB', x: 0.12, y: 0.40 },
      { id: 'DE1', role: 'DE', x: 0.34, y: 0.48 },
      { id: 'DT1', role: 'DT', x: 0.45, y: 0.48 },
      { id: 'DT2', role: 'DT', x: 0.55, y: 0.48 },
      { id: 'DE2', role: 'DE', x: 0.66, y: 0.48 },
      { id: 'CB2', role: 'CB', x: 0.88, y: 0.40 },
      { id: 'WLB', role: 'LB', x: 0.34, y: 0.34 },
      { id: 'MLB', role: 'LB', x: 0.50, y: 0.34 },
      { id: 'SLB', role: 'LB', x: 0.66, y: 0.34 },
      { id: 'FS', role: 'FS', x: 0.35, y: 0.18 },
      { id: 'SS', role: 'SS', x: 0.65, y: 0.18 },
    ],
  },
};

export function loadWebFormations() {
  try {
    const raw = localStorage.getItem(KEY_WEB_FORMATIONS);
    if (!raw) return {};
    const parsed = JSON.parse(raw);
    return parsed && typeof parsed === 'object' ? parsed : {};
  } catch {
    return {};
  }
}

export function saveWebFormations(map) {
  try {
    localStorage.setItem(KEY_WEB_FORMATIONS, JSON.stringify(map));
  } catch {
    // Ignored
  }
}

export function drawWebFormationBoard(ctx, w, h, templateKey, assignments, game, selectedSlotId = '') {
  const tpl = FORMATION_TEMPLATES[templateKey] || FORMATION_TEMPLATES.bayfl_8v8;
  const teamCol = (game?.possession === 'away' ? game?.awayColor : game?.homeColor) || '#1B5E3A';
  const teamName = (game?.possession === 'away' ? game?.awayName : game?.homeName) || 'LINEUP';

  const bg = ctx.createLinearGradient(0, 0, 0, h);
  bg.addColorStop(0, '#091E12');
  bg.addColorStop(0.5, '#123622');
  bg.addColorStop(1, '#0B2416');
  ctx.fillStyle = bg;
  ctx.beginPath();
  ctx.roundRect(0, 0, w, h, 24);
  ctx.fill();

  // Yard lines & hash marks
  ctx.strokeStyle = 'rgba(255,255,255,0.14)';
  ctx.lineWidth = 1.5;
  for (let i = 1; i <= 7; i++) {
    const y = (i / 8) * h;
    ctx.beginPath();
    ctx.moveTo(24, y);
    ctx.lineTo(w - 24, y);
    ctx.stroke();
  }

  // Line of Scrimmage
  const losY = h * 0.53;
  ctx.save();
  ctx.setLineDash([12, 7]);
  ctx.strokeStyle = '#38BDF8';
  ctx.lineWidth = 2.6;
  ctx.beginPath();
  ctx.moveTo(24, losY);
  ctx.lineTo(w - 24, losY);
  ctx.stroke();
  ctx.restore();

  // Title header
  ctx.fillStyle = '#FCC934';
  ctx.font = `800 ${Math.round(h * 0.044)}px "Barlow Condensed", sans-serif`;
  ctx.textAlign = 'left';
  ctx.fillText(`${String(teamName).toUpperCase()} • ${tpl.label.toUpperCase()}`, 26, 34);

  const puckR = Math.max(24, Math.min(w, h) * 0.062);
  for (const slot of tpl.slots) {
    const px = slot.x * w;
    const py = slot.y * h;
    const tag = assignments?.[slot.id] || '';
    const snaps = tag && game?.playerSnaps ? Number(game.playerSnaps[tag] || 0) : 0;
    const isSel = slot.id === selectedSlotId;

    // Outer 6-Play MPR compliance halo
    ctx.beginPath();
    ctx.arc(px, py, puckR + 5, 0, Math.PI * 2);
    ctx.strokeStyle = isSel
      ? '#FCC934'
      : tag
        ? snaps >= 6
          ? '#4ADE80'
          : '#F59E0B'
        : 'rgba(255,255,255,0.22)';
    ctx.lineWidth = isSel ? 3.5 : 2.2;
    ctx.stroke();

    // Jersey Puck
    ctx.beginPath();
    ctx.arc(px, py, puckR, 0, Math.PI * 2);
    ctx.fillStyle = tag ? teamCol : 'rgba(13, 22, 31, 0.82)';
    ctx.fill();

    // Jersey # or Role
    let jerseyTxt = slot.role;
    let subName = 'OPEN';
    if (tag) {
      const hash = tag.indexOf('#');
      if (hash >= 0) {
        jerseyTxt = `#${tag.slice(hash + 1).trim()}`;
        subName = tag.slice(0, hash).trim().slice(0, 9).toUpperCase();
      } else {
        jerseyTxt = slot.role;
        subName = tag.slice(0, 9).toUpperCase();
      }
    }

    ctx.fillStyle = '#FFFFFF';
    ctx.textAlign = 'center';
    ctx.font = `800 ${Math.round(puckR * 0.68)}px "Barlow Condensed", sans-serif`;
    ctx.fillText(jerseyTxt, px, py + puckR * 0.22);

    // Name pill under puck
    ctx.fillStyle = 'rgba(7,12,18,0.82)';
    ctx.beginPath();
    ctx.roundRect(px - puckR * 1.25, py + puckR + 7, puckR * 2.5, 20, 8);
    ctx.fill();

    ctx.fillStyle = tag ? '#F8FAFC' : '#94A3B8';
    ctx.font = `700 11px "Plus Jakarta Sans", sans-serif`;
    const snapSuffix = tag ? ` (${snaps}/6)` : '';
    ctx.fillText(`${subName}${snapSuffix}`, px, py + puckR + 21);
  }
}

export function exportWebFormationPng(templateKey, assignments, game) {
  const c = document.createElement('canvas');
  c.width = 1200;
  c.height = 900;
  drawWebFormationBoard(c.getContext('2d'), 1200, 900, templateKey, assignments, game, '');
  c.toBlob((blob) => {
    if (!blob) return;
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `SidelineFamily-Lineup-${templateKey}.png`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 4000);
  }, 'image/png');
}

// ============================================================================
// PILLAR 5: FULL SEASON BACKUP VAULT (.SIDELINE.JSON EXPORT & RESTORE)
// ============================================================================
const VAULT_LOCAL_KEYS = [
  'sideline_web_combine_v1',
  'sideline_web_formations_v1',
  'sideline_web_spray_events_v1',
  'sideline_web_season_schedule_v1',
  'sideline_bayfl_season_config_v1',
  'sideline_wristband_playbook_v1',
  'sideline_web_bracket_v1',
];

export function exportWebSeasonVaultJson(activeGame, savedGames, familyRoster) {
  const localBag = {};
  for (const k of VAULT_LOCAL_KEYS) {
    try {
      const v = localStorage.getItem(k);
      if (v) localBag[k] = JSON.parse(v);
    } catch {
      // Ignored
    }
  }
  const payload = {
    schema: 'sideline-family-vault-v4.1',
    exportedAt: new Date().toISOString(),
    activeGame,
    savedGames: Array.isArray(savedGames) ? savedGames : [],
    familyRoster: Array.isArray(familyRoster) ? familyRoster : [],
    localModules: localBag,
  };
  const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = `SidelineFamily-Vault-${new Date().toISOString().slice(0, 10)}.sideline.json`;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 4000);
}

export function restoreWebSeasonVaultObject(parsed) {
  if (!parsed || typeof parsed !== 'object' || !String(parsed.schema || '').startsWith('sideline-family-vault')) {
    throw new Error('Invalid .sideline.json backup file');
  }
  if (parsed.localModules && typeof parsed.localModules === 'object') {
    for (const k of VAULT_LOCAL_KEYS) {
      if (parsed.localModules[k] !== undefined) {
        try {
          localStorage.setItem(k, JSON.stringify(parsed.localModules[k]));
        } catch {
          // Ignored
        }
      }
    }
  }
  return parsed;
}
