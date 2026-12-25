// Sideline Family V7.0 Major Release (Wave 15 — All 7 Next-Gen Pillars):
// 1. Animated Playbook & Route-Tree Motion Designer ("Chalkboard-to-Motion" + Watch Beam + PNG)
// 2. Youth / BAYFL Pre-Game Weigh-In, Ball-Carrier Stripper & Jersey Check-In Inspector
// 3. Live Drive Ledger, Red-Zone Efficiency & Official NFL (0-158.3) / NCAA Passer Rating Engine
// 4. Pixel Watch 4 "Silent Huddle Play-Caller" (Phone/Web-to-Wrist Wristband Code Beam via /api/wrist-playcall)
// 5. Live NFL Playoff Picture & NCAA Conference Standings Center (/api/live-standings)
// 6. Hands-Free Winter-Glove Voice Scorekeeper ("Touchdown Home #12", "1st Down Ball on 38", "Timeout Away")
// 7. Team Helmet, Uniform & Loaner Gear Inventory Vault (NOCSAE Re-Cert, Serial #, Issued/Returned Ledger)
// Strictly zero artificial/pre-populated fallback numbers or automatic Google Calendar writes.

import { getLevelById } from './presets.js';
import { postWithDeadZoneQueue } from './wave14V6MajorSuite.js';

const V7_PLAYBOOK_KEY = 'sideline_v7_animated_playbook_v1';
const V7_WEIGHIN_KEY = 'sideline_v7_pregame_weighin_v1';
const V7_DRIVE_QBR_KEY = 'sideline_v7_drive_qbr_ledger_v1';
const V7_WRIST_PIN_KEY = 'sideline_v7_wrist_playcall_cfg_v1';
const V7_GEAR_VAULT_KEY = 'sideline_v7_equipment_vault_v1';

function esc(val) {
  return String(val ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function randomPin6() {
  return String(Math.floor(100000 + Math.random() * 900000));
}

function downloadCanvasPng(canvas, filename, onDone) {
  canvas.toBlob((blob) => {
    if (!blob) return;
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1800);
    if (typeof onDone === 'function') onDone();
  }, 'image/png');
}

// ============================================================================
// 1. ANIMATED PLAYBOOK & ROUTE-TREE MOTION DESIGNER ("CHALKBOARD-TO-MOTION")
// ============================================================================

const ROUTE_VECTORS = {
  streak: [
    [0, -0.34],
    [0, -0.62],
  ],
  slant: [
    [0, -0.13],
    [0.18, -0.36],
  ],
  post: [
    [0, -0.26],
    [0.18, -0.56],
  ],
  corner: [
    [0, -0.26],
    [-0.18, -0.54],
  ],
  out: [
    [0, -0.22],
    [-0.2, -0.22],
  ],
  drag: [
    [0, -0.09],
    [0.32, -0.11],
  ],
  wheel: [
    [-0.14, -0.04],
    [-0.18, -0.52],
  ],
  orbit: [
    [0.16, 0.08],
    [0.34, -0.08],
  ],
  block: [
    [0, -0.06],
    [0, -0.08],
  ],
  pull_r: [
    [0.12, 0.04],
    [0.24, -0.14],
  ],
  qb_drop: [
    [0, 0.09],
    [0, 0.11],
  ],
};

function buildFormationTokens(preset) {
  if (preset === '5v5_flag') {
    return [
      { id: 'X', label: 'X', x: 0.16, y: 0.72, route: 'slant', color: '#38BDF8' },
      { id: 'C', label: 'C', x: 0.5, y: 0.72, route: 'drag', color: '#50E39A' },
      { id: 'Z', label: 'Z', x: 0.84, y: 0.72, route: 'post', color: '#FCC934' },
      { id: 'RB', label: 'RB', x: 0.38, y: 0.83, route: 'wheel', color: '#FF5C6C' },
      { id: 'QB', label: 'QB', x: 0.5, y: 0.84, route: 'qb_drop', color: '#FFFFFF' },
    ];
  }
  if (preset === '7v7_trips') {
    return [
      { id: 'X', label: 'X', x: 0.14, y: 0.72, route: 'post', color: '#38BDF8' },
      { id: 'C', label: 'C', x: 0.5, y: 0.72, route: 'block', color: '#94A3B8' },
      { id: 'H', label: 'H', x: 0.66, y: 0.75, route: 'drag', color: '#50E39A' },
      { id: 'Y', label: 'Y', x: 0.76, y: 0.72, route: 'corner', color: '#FCC934' },
      { id: 'Z', label: 'Z', x: 0.88, y: 0.75, route: 'streak', color: '#38BDF8' },
      { id: 'RB', label: 'RB', x: 0.42, y: 0.85, route: 'orbit', color: '#FF5C6C' },
      { id: 'QB', label: 'QB', x: 0.5, y: 0.85, route: 'qb_drop', color: '#FFFFFF' },
    ];
  }
  // 11v11 Gun Doubles
  return [
    { id: 'X', label: 'X', x: 0.12, y: 0.72, route: 'post', color: '#38BDF8' },
    { id: 'H', label: 'H', x: 0.26, y: 0.75, route: 'drag', color: '#50E39A' },
    { id: 'LT', label: 'LT', x: 0.4, y: 0.72, route: 'block', color: '#94A3B8' },
    { id: 'LG', label: 'LG', x: 0.45, y: 0.72, route: 'pull_r', color: '#94A3B8' },
    { id: 'C', label: 'C', x: 0.5, y: 0.72, route: 'block', color: '#94A3B8' },
    { id: 'RG', label: 'RG', x: 0.55, y: 0.72, route: 'block', color: '#94A3B8' },
    { id: 'RT', label: 'RT', x: 0.6, y: 0.72, route: 'block', color: '#94A3B8' },
    { id: 'Y', label: 'Y', x: 0.74, y: 0.75, route: 'corner', color: '#FCC934' },
    { id: 'Z', label: 'Z', x: 0.88, y: 0.72, route: 'streak', color: '#38BDF8' },
    { id: 'RB', label: 'RB', x: 0.43, y: 0.85, route: 'wheel', color: '#FF5C6C' },
    { id: 'QB', label: 'QB', x: 0.5, y: 0.85, route: 'qb_drop', color: '#FFFFFF' },
  ];
}

function getRouteWaypoints(tok) {
  const vecs = ROUTE_VECTORS[tok.route] || ROUTE_VECTORS.streak;
  const flipX = tok.x > 0.5 ? -1 : 1;
  const pts = [{ x: tok.x, y: tok.y }];
  for (const [dx, dy] of vecs) {
    const useFlip = ['slant', 'post', 'corner', 'out', 'wheel'].includes(tok.route) ? flipX : 1;
    pts.push({
      x: Math.max(0.06, Math.min(0.94, tok.x + dx * useFlip)),
      y: Math.max(0.1, Math.min(0.94, tok.y + dy)),
    });
  }
  return pts;
}

function interpolateAlongPath(pts, progress) {
  if (!pts || pts.length < 2) return pts?.[0] || { x: 0.5, y: 0.5 };
  const t = Math.max(0, Math.min(1, progress));
  const segCount = pts.length - 1;
  const scaled = t * segCount;
  const idx = Math.min(segCount - 1, Math.floor(scaled));
  const localT = scaled - idx;
  const a = pts[idx];
  const b = pts[idx + 1];
  return {
    x: a.x + (b.x - a.x) * localT,
    y: a.y + (b.y - a.y) * localT,
  };
}

function loadSavedAnimatedPlays() {
  try {
    const arr = JSON.parse(localStorage.getItem(V7_PLAYBOOK_KEY) || '[]');
    return Array.isArray(arr) ? arr : [];
  } catch {
    return [];
  }
}

function saveAnimatedPlays(list) {
  try {
    localStorage.setItem(V7_PLAYBOOK_KEY, JSON.stringify((list || []).slice(-30)));
  } catch {
    // ignore
  }
}

export function openAnimatedPlaybookModal(game, openModal, opts = {}) {
  let preset = game?.levelId?.includes('flag') ? '5v5_flag' : '11v11_gun';
  let tokens = buildFormationTokens(preset);
  let activeIdx = 0;
  let playName = 'Mesh Post Wheel';
  let wristbandCode = '218';
  let animId = 0;
  let animProgress = 0;
  let isAnimating = false;

  const render = () => {
    cancelAnimationFrame(animId);
    isAnimating = false;
    const saved = loadSavedAnimatedPlays();
    const selTok = tokens[activeIdx] || tokens[0];

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:flex;gap:6px;flex-wrap:wrap;align-items:center;justify-content:space-between;">
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <button type="button" data-v7-form="5v5_flag" class="${preset === '5v5_flag' ? 'primary-btn' : 'secondary-btn'}">5v5 Flag</button>
            <button type="button" data-v7-form="7v7_trips" class="${preset === '7v7_trips' ? 'primary-btn' : 'secondary-btn'}">7v7 Trips</button>
            <button type="button" data-v7-form="11v11_gun" class="${preset === '11v11_gun' ? 'primary-btn' : 'secondary-btn'}">11v11 Gun</button>
          </div>
          <div style="display:flex;gap:6px;">
            <button id="btn-v7-anim-snap" type="button" class="primary-btn" style="background:#50e39a;color:#08131c;font-weight:900;">&#9654; Animate Snap</button>
            <button id="btn-v7-beam-watch" type="button" class="secondary-btn" style="border-color:#fcc934;color:#fcc934;">Beam to Watch 4</button>
          </div>
        </div>

        <canvas id="v7-playbook-canvas" width="760" height="420" style="width:100%;height:auto;border-radius:14px;border:1px solid rgba(252,201,52,0.32);background:#0a1c14;cursor:pointer;"></canvas>

        <div style="padding:10px 12px;border-radius:12px;background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);display:flex;flex-direction:column;gap:8px;">
          <div style="display:flex;gap:6px;flex-wrap:wrap;align-items:center;">
            <span style="font-size:0.74rem;font-weight:800;color:#fcc934;">PLAYER:</span>
            ${tokens
              .map(
                (t, idx) => `
                <button type="button" data-v7-tok="${idx}" style="padding:4px 10px;border-radius:999px;font-weight:800;font-size:0.76rem;border:1px solid ${
                  idx === activeIdx ? '#fcc934' : 'rgba(255,255,255,0.15)'
                };background:${idx === activeIdx ? '#fcc934' : 'rgba(255,255,255,0.06)'};color:${
                  idx === activeIdx ? '#0c131d' : '#fff'
                };">${esc(t.label)}</button>`
              )
              .join('')}
          </div>
          <div style="display:flex;gap:5px;flex-wrap:wrap;align-items:center;">
            <span style="font-size:0.74rem;font-weight:800;color:#38bdf8;">ROUTE (${esc(selTok?.label)}):</span>
            ${['streak', 'slant', 'post', 'corner', 'out', 'drag', 'wheel', 'orbit', 'pull_r', 'block']
              .map(
                (rt) => `
                <button type="button" data-v7-route="${rt}" class="photo-glass-btn" style="padding:4px 9px;font-size:0.73rem;border-color:${
                  selTok?.route === rt ? '#38bdf8' : 'rgba(255,255,255,0.14)'
                };">${esc(rt.toUpperCase())}</button>`
              )
              .join('')}
          </div>
        </div>

        <div style="display:grid;grid-template-columns:120px 1fr auto auto;gap:8px;align-items:center;">
          <input id="v7-pb-code" type="text" value="${esc(wristbandCode)}" placeholder="#218" class="text-input" />
          <input id="v7-pb-name" type="text" value="${esc(playName)}" placeholder="Play Concept Name" class="text-input" />
          <button id="btn-v7-pb-save" type="button" class="secondary-btn">Save Play</button>
          <button id="btn-v7-pb-png" type="button" class="primary-btn">Card .PNG</button>
        </div>

        ${
          saved.length > 0
            ? `<div style="display:flex;gap:6px;flex-wrap:wrap;align-items:center;">
                <span style="font-size:0.73rem;color:var(--text-muted);font-weight:700;">SAVED PLAYS:</span>
                ${saved
                  .map(
                    (sp, sIdx) =>
                      `<button type="button" data-v7-load-play="${sIdx}" class="photo-glass-btn" style="font-size:0.73rem;padding:4px 9px;">#${esc(
                        sp.code
                      )} ${esc(sp.name)}</button>`
                  )
                  .join('')}
              </div>`
            : ''
        }
      </div>
    `;

    openModal('Animated Playbook & Route-Tree Studio', 'Chalkboard-to-Motion Turf Simulator & Watch 4 Beam', html);

    const canvas = document.getElementById('v7-playbook-canvas');
    const drawField = (prog = 0) => {
      if (!canvas) return;
      const ctx = canvas.getContext('2d');
      const W = canvas.width;
      const H = canvas.height;
      ctx.fillStyle = '#091E15';
      ctx.fillRect(0, 0, W, H);

      // Yard lines + hash marks
      ctx.strokeStyle = 'rgba(255,255,255,0.14)';
      ctx.lineWidth = 1.5;
      for (let y = 50; y < H; y += 52) {
        ctx.beginPath();
        ctx.moveTo(0, y);
        ctx.lineTo(W, y);
        ctx.stroke();
      }
      // Line of scrimmage
      const losY = H * 0.72;
      ctx.strokeStyle = '#38BDF8';
      ctx.lineWidth = 2.5;
      ctx.setLineDash([8, 6]);
      ctx.beginPath();
      ctx.moveTo(0, losY);
      ctx.lineTo(W, losY);
      ctx.stroke();
      ctx.setLineDash([]);

      // Draw route stems & animated tokens
      tokens.forEach((tok, idx) => {
        const pts = getRouteWaypoints(tok);
        ctx.strokeStyle = tok.color || '#FCC934';
        ctx.lineWidth = idx === activeIdx ? 3.8 : 2.6;
        ctx.beginPath();
        pts.forEach((pt, pIdx) => {
          const px = pt.x * W;
          const py = pt.y * H;
          if (pIdx === 0) ctx.moveTo(px, py);
          else ctx.lineTo(px, py);
        });
        ctx.stroke();

        // Arrowhead at end
        const last = pts[pts.length - 1];
        const prev = pts[pts.length - 2] || pts[0];
        const ang = Math.atan2((last.y - prev.y) * H, (last.x - prev.x) * W);
        ctx.fillStyle = tok.color || '#FCC934';
        ctx.beginPath();
        ctx.moveTo(last.x * W, last.y * H);
        ctx.lineTo(last.x * W - 11 * Math.cos(ang - 0.45), last.y * H - 11 * Math.sin(ang - 0.45));
        ctx.lineTo(last.x * W - 11 * Math.cos(ang + 0.45), last.y * H - 11 * Math.sin(ang + 0.45));
        ctx.closePath();
        ctx.fill();

        const pos = interpolateAlongPath(pts, prog);
        const cx = pos.x * W;
        const cy = pos.y * H;
        ctx.beginPath();
        ctx.arc(cx, cy, idx === activeIdx ? 17 : 14, 0, Math.PI * 2);
        ctx.fillStyle = '#0B131E';
        ctx.fill();
        ctx.lineWidth = idx === activeIdx ? 3.5 : 2.2;
        ctx.strokeStyle = idx === activeIdx ? '#FCC934' : tok.color;
        ctx.stroke();

        ctx.fillStyle = '#FFFFFF';
        ctx.font = 'bold 12px sans-serif';
        ctx.textAlign = 'center';
        ctx.textBaseline = 'middle';
        ctx.fillText(tok.label, cx, cy);
      });

      // Title plate
      ctx.fillStyle = 'rgba(7, 11, 16, 0.84)';
      ctx.fillRect(14, 12, 310, 34);
      ctx.fillStyle = '#FCC934';
      ctx.font = 'bold 15px sans-serif';
      ctx.textAlign = 'left';
      ctx.fillText(`#${wristbandCode} • ${playName.toUpperCase()}`, 24, 30);
    };

    drawField(0);

    canvas?.addEventListener('click', (ev) => {
      const rect = canvas.getBoundingClientRect();
      const clickX = (ev.clientX - rect.left) / rect.width;
      const clickY = (ev.clientY - rect.top) / rect.height;
      let nearest = -1;
      let bestDist = 0.08;
      tokens.forEach((t, i) => {
        const d = Math.hypot(t.x - clickX, t.y - clickY);
        if (d < bestDist) {
          bestDist = d;
          nearest = i;
        }
      });
      if (nearest >= 0) {
        activeIdx = nearest;
        render();
      }
    });

    document.querySelectorAll('[data-v7-form]').forEach((btn) => {
      btn.addEventListener('click', () => {
        preset = btn.getAttribute('data-v7-form') || '11v11_gun';
        tokens = buildFormationTokens(preset);
        activeIdx = 0;
        render();
      });
    });

    document.querySelectorAll('[data-v7-tok]').forEach((btn) => {
      btn.addEventListener('click', () => {
        activeIdx = Number(btn.getAttribute('data-v7-tok') || 0);
        render();
      });
    });

    document.querySelectorAll('[data-v7-route]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const rt = btn.getAttribute('data-v7-route') || 'streak';
        if (tokens[activeIdx]) tokens[activeIdx].route = rt;
        render();
      });
    });

    document.getElementById('btn-v7-anim-snap')?.addEventListener('click', () => {
      wristbandCode = document.getElementById('v7-pb-code')?.value?.trim() || wristbandCode;
      playName = document.getElementById('v7-pb-name')?.value?.trim() || playName;
      cancelAnimationFrame(animId);
      isAnimating = true;
      const start = performance.now();
      const duration = 2100;
      const step = (now) => {
        if (!isAnimating) return;
        animProgress = Math.min(1, (now - start) / duration);
        drawField(animProgress);
        if (animProgress < 1) {
          animId = requestAnimationFrame(step);
        } else {
          isAnimating = false;
        }
      };
      animId = requestAnimationFrame(step);
    });

    document.getElementById('btn-v7-pb-save')?.addEventListener('click', () => {
      wristbandCode = document.getElementById('v7-pb-code')?.value?.trim() || '101';
      playName = document.getElementById('v7-pb-name')?.value?.trim() || 'Custom Play';
      const list = loadSavedAnimatedPlays();
      list.push({
        code: wristbandCode,
        name: playName,
        preset,
        tokens: JSON.parse(JSON.stringify(tokens)),
      });
      saveAnimatedPlays(list);
      opts.onNotify?.(`Saved #${wristbandCode} ${playName} to Animated Playbook.`);
      render();
    });

    document.querySelectorAll('[data-v7-load-play]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const s = saved[Number(btn.getAttribute('data-v7-load-play') || 0)];
        if (!s) return;
        wristbandCode = s.code;
        playName = s.name;
        preset = s.preset || preset;
        tokens = JSON.parse(JSON.stringify(s.tokens || tokens));
        activeIdx = 0;
        render();
      });
    });

    document.getElementById('btn-v7-pb-png')?.addEventListener('click', () => {
      wristbandCode = document.getElementById('v7-pb-code')?.value?.trim() || wristbandCode;
      playName = document.getElementById('v7-pb-name')?.value?.trim() || playName;
      drawField(0);
      if (canvas) {
        downloadCanvasPng(canvas, `Sideline_PlayCard_${wristbandCode}.png`, () =>
          opts.onNotify?.('Exported Wristband Play Card .PNG!')
        );
      }
    });

    document.getElementById('btn-v7-beam-watch')?.addEventListener('click', () => {
      wristbandCode = document.getElementById('v7-pb-code')?.value?.trim() || wristbandCode;
      playName = document.getElementById('v7-pb-name')?.value?.trim() || playName;
      openSilentWristPlayCallerModal(game, openModal, {
        ...opts,
        prefillCode: wristbandCode,
        prefillPlayName: playName,
        prefillFormation: preset.replace('_', ' ').toUpperCase(),
      });
    });
  };

  render();
}

// ============================================================================
// 2. PRE-GAME WEIGH-IN, BALL-CARRIER STRIPER & JERSEY CHECK-IN INSPECTOR
// ============================================================================

function loadWeighInMap() {
  try {
    return JSON.parse(localStorage.getItem(V7_WEIGHIN_KEY) || '{}') || {};
  } catch {
    return {};
  }
}

function saveWeighInMap(obj) {
  try {
    localStorage.setItem(V7_WEIGHIN_KEY, JSON.stringify(obj || {}));
  } catch {
    // ignore
  }
}

export function openPreGameWeighInInspectorModal(game, familyRoster, openModal, opts = {}) {
  const roster = Array.isArray(familyRoster) ? familyRoster : [];
  const lvl = getLevelById(game?.levelId || 'youth_flag');
  const store = loadWeighInMap();
  if (!store._meta) {
    store._meta = { maxBallCarrierLbs: '', homeCoachSig: '', awayWitnessSig: '' };
  }

  const render = () => {
    const maxLbs = Number(store._meta?.maxBallCarrierLbs || 0);
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:11px 13px;border-radius:12px;background:rgba(15,23,34,0.92);border:1px solid rgba(252,201,52,0.32);display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
          <div>
            <div style="font-size:0.73rem;font-weight:800;color:#fcc934;">OFFICIAL SIDELINE CHECK-IN &bull; ${esc(
              lvl.name || game?.levelId
            )}</div>
            <div style="font-size:0.84rem;color:#cbd5e1;">Verify attendance, jersey #, helmet/mouthguard &amp; optional ball-carrier scale weight.</div>
          </div>
          <div style="display:flex;gap:8px;align-items:center;">
            <input id="v7-wi-maxlbs" type="number" placeholder="Ball-Carrier Cap lbs (opt)" value="${esc(
              store._meta.maxBallCarrierLbs || ''
            )}" class="text-input" style="width:185px;" />
            <button id="btn-v7-wi-export" type="button" class="primary-btn">Export Check-In .PNG</button>
          </div>
        </div>

        ${
          roster.length === 0
            ? `<div style="padding:14px;border-radius:12px;background:rgba(255,255,255,0.04);font-size:0.84rem;color:var(--text-muted);">No Family Roster athletes added yet. Add players on the Players tab — Weigh-In Inspector never pre-populates fake athletes or weights.</div>`
            : `<div style="display:flex;flex-direction:column;gap:7px;">
                ${roster
                  .map((p, idx) => {
                    const key = `${p.name}_${p.jersey || idx}`;
                    const rec = store[key] || { present: false, jerseyOk: false, gearOk: false, weightLbs: '' };
                    const wNum = Number(rec.weightLbs || 0);
                    const isStriper = maxLbs > 0 && wNum > maxLbs;
                    return `
                      <div style="padding:9px 12px;border-radius:11px;background:rgba(15,23,34,0.88);border:1px solid ${
                        isStriper ? '#fcc934' : rec.present && rec.gearOk ? '#50e39a' : 'rgba(255,255,255,0.1)'
                      };display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
                        <div>
                          <strong style="color:#fff;">#${esc(p.jersey || '—')} ${esc(p.name)}</strong>
                          <span style="font-size:0.76rem;color:#94a3b8;margin-left:6px;">${esc(p.position || 'ATH')}</span>
                          ${
                            wNum > 0 && maxLbs > 0
                              ? `<span style="margin-left:8px;padding:2px 7px;border-radius:999px;font-size:0.7rem;font-weight:800;background:${
                                  isStriper ? 'rgba(252,201,52,0.2)' : 'rgba(80,227,154,0.18)'
                                };color:${isStriper ? '#fcc934' : '#50e39a'};">${
                                  isStriper ? 'STRIPER / LINE-ONLY' : 'BALL-CARRIER ELIGIBLE'
                                }</span>`
                              : ''
                          }
                        </div>
                        <div style="display:flex;gap:10px;align-items:center;flex-wrap:wrap;">
                          <label style="font-size:0.76rem;color:#dce6f2;"><input type="checkbox" data-wi-k="${esc(
                            key
                          )}" data-wi-f="present" ${rec.present ? 'checked' : ''}/> Present</label>
                          <label style="font-size:0.76rem;color:#dce6f2;"><input type="checkbox" data-wi-k="${esc(
                            key
                          )}" data-wi-f="jerseyOk" ${rec.jerseyOk ? 'checked' : ''}/> Jersey #</label>
                          <label style="font-size:0.76rem;color:#dce6f2;"><input type="checkbox" data-wi-k="${esc(
                            key
                          )}" data-wi-f="gearOk" ${rec.gearOk ? 'checked' : ''}/> Mouthguard/Pads</label>
                          <input type="number" step="0.1" placeholder="lbs" data-wi-wt="${esc(
                            key
                          )}" value="${esc(rec.weightLbs || '')}" class="text-input" style="width:76px;padding:4px 7px;" />
                        </div>
                      </div>
                    `;
                  })
                  .join('')}
              </div>`
        }

        <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
          <input id="v7-wi-sig1" type="text" placeholder="Head Coach Verification Name" value="${esc(
            store._meta.homeCoachSig || ''
          )}" class="text-input" />
          <input id="v7-wi-sig2" type="text" placeholder="Opponent Coach / League Official Witness" value="${esc(
            store._meta.awayWitnessSig || ''
          )}" class="text-input" />
        </div>
      </div>
    `;

    openModal('Pre-Game Weigh-In & Jersey Inspector', 'Official Youth / Tackle / Flag Sideline Verification Sheet', html);

    document.getElementById('v7-wi-maxlbs')?.addEventListener('change', (e) => {
      store._meta.maxBallCarrierLbs = e.target.value.trim();
      saveWeighInMap(store);
      render();
    });

    document.querySelectorAll('[data-wi-k]').forEach((cb) => {
      cb.addEventListener('change', () => {
        const k = cb.getAttribute('data-wi-k');
        const f = cb.getAttribute('data-wi-f');
        if (!store[k]) store[k] = { present: false, jerseyOk: false, gearOk: false, weightLbs: '' };
        store[k][f] = cb.checked;
        saveWeighInMap(store);
        render();
      });
    });

    document.querySelectorAll('[data-wi-wt]').forEach((inp) => {
      inp.addEventListener('change', () => {
        const k = inp.getAttribute('data-wi-wt');
        if (!store[k]) store[k] = { present: false, jerseyOk: false, gearOk: false, weightLbs: '' };
        store[k].weightLbs = inp.value.trim();
        saveWeighInMap(store);
        render();
      });
    });

    ['v7-wi-sig1', 'v7-wi-sig2'].forEach((id, idx) => {
      document.getElementById(id)?.addEventListener('change', (e) => {
        if (idx === 0) store._meta.homeCoachSig = e.target.value.trim();
        else store._meta.awayWitnessSig = e.target.value.trim();
        saveWeighInMap(store);
      });
    });

    document.getElementById('btn-v7-wi-export')?.addEventListener('click', () => {
      const c = document.createElement('canvas');
      c.width = 1080;
      c.height = 1350;
      const ctx = c.getContext('2d');
      ctx.fillStyle = '#070B10';
      ctx.fillRect(0, 0, 1080, 1350);
      ctx.fillStyle = '#FCC934';
      ctx.font = 'bold 34px sans-serif';
      ctx.fillText(`PRE-GAME WEIGH-IN & JERSEY CHECK • ${(lvl.name || '').toUpperCase()}`, 56, 82);
      ctx.fillStyle = '#38BDF8';
      ctx.font = 'bold 26px sans-serif';
      ctx.fillText(`${game?.awayName || 'Away'} vs ${game?.homeName || 'Home'} • ${new Date().toLocaleDateString()}`, 56, 124);

      roster.slice(0, 18).forEach((p, idx) => {
        const key = `${p.name}_${p.jersey || idx}`;
        const rec = store[key] || {};
        const y = 185 + idx * 54;
        ctx.fillStyle = '#111B28';
        ctx.fillRect(56, y - 34, 968, 46);
        ctx.fillStyle = '#FFFFFF';
        ctx.font = 'bold 22px sans-serif';
        ctx.fillText(`#${p.jersey || '—'} ${p.name} (${p.position || 'ATH'})`, 74, y - 4);
        ctx.fillStyle = rec.present && rec.gearOk ? '#50E39A' : '#FCC934';
        const status = `${rec.present ? 'PRESENT' : 'ABSENT'} | ${rec.jerseyOk ? 'JERSEY OK' : 'UNVERIFIED'} | ${
          rec.weightLbs ? `${rec.weightLbs} lbs` : '—'
        }`;
        ctx.fillText(status, 520, y - 4);
      });

      ctx.fillStyle = '#94A3B8';
      ctx.font = 'bold 22px sans-serif';
      ctx.fillText(
        `Coach: ${store._meta.homeCoachSig || '________________'}   Witness: ${store._meta.awayWitnessSig || '________________'}`,
        56,
        1280
      );
      downloadCanvasPng(c, 'Sideline_PreGame_CheckIn.png', () =>
        opts.onNotify?.('Exported Pre-Game Weigh-In Verification .PNG!')
      );
    });
  };

  render();
}

// ============================================================================
// 3. LIVE DRIVE LEDGER, RED-ZONE EFFICIENCY & OFFICIAL NFL / NCAA PASSER RATING
// ============================================================================

export function computeOfficialNflPasserRating(comp, att, yds, td, intCount) {
  if (!att || att <= 0) return null;
  const clampC = (x) => Math.max(0, Math.min(2.375, x));
  const a = clampC((comp / att - 0.3) * 5);
  const b = clampC((yds / att - 3) * 0.25);
  const c = clampC((td / att) * 20);
  const d = clampC(2.375 - (intCount / att) * 25);
  return (((a + b + c + d) / 6) * 100).toFixed(1);
}

export function computeOfficialNcaaPasserRating(comp, att, yds, td, intCount) {
  if (!att || att <= 0) return null;
  return ((8.4 * yds + 330 * td + 100 * comp - 200 * intCount) / att).toFixed(1);
}

function loadDriveQbrState() {
  try {
    const d = JSON.parse(localStorage.getItem(V7_DRIVE_QBR_KEY) || 'null');
    if (d && typeof d === 'object') return d;
  } catch {
    // ignore
  }
  return {
    away: { comp: 0, att: 0, yds: 0, td: 0, int: 0, thirdConv: 0, thirdAtt: 0, rzTd: 0, rzTrips: 0, exp15: 0 },
    home: { comp: 0, att: 0, yds: 0, td: 0, int: 0, thirdConv: 0, thirdAtt: 0, rzTd: 0, rzTrips: 0, exp15: 0 },
    drives: [],
  };
}

function saveDriveQbrState(st) {
  try {
    localStorage.setItem(V7_DRIVE_QBR_KEY, JSON.stringify(st));
  } catch {
    // ignore
  }
}

export function openDriveLedgerAndPasserRatingModal(game, openModal, opts = {}) {
  const st = loadDriveQbrState();
  let activeSide = game?.possession === 'home' ? 'home' : 'away';

  const render = () => {
    const cur = st[activeSide] || st.away;
    const teamName = activeSide === 'home' ? game?.homeName || 'Home' : game?.awayName || 'Away';
    const nflRtg = computeOfficialNflPasserRating(cur.comp, cur.att, cur.yds, cur.td, cur.int);
    const ncaaRtg = computeOfficialNcaaPasserRating(cur.comp, cur.att, cur.yds, cur.td, cur.int);
    const thirdPct = cur.thirdAtt > 0 ? `${Math.round((cur.thirdConv / cur.thirdAtt) * 100)}% (${cur.thirdConv}/${cur.thirdAtt})` : '—';
    const rzPct = cur.rzTrips > 0 ? `${Math.round((cur.rzTd / cur.rzTrips) * 100)}% (${cur.rzTd}/${cur.rzTrips})` : '—';

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
          <div style="display:flex;gap:6px;">
            <button type="button" data-qbr-side="away" class="${activeSide === 'away' ? 'primary-btn' : 'secondary-btn'}">${esc(
              game?.awayName || 'Away'
            )}</button>
            <button type="button" data-qbr-side="home" class="${activeSide === 'home' ? 'primary-btn' : 'secondary-btn'}">${esc(
              game?.homeName || 'Home'
            )}</button>
          </div>
          <button id="btn-v7-qbr-reset" type="button" class="secondary-btn">Reset Game Telemetry</button>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(135px,1fr));gap:8px;">
          <div style="padding:10px;border-radius:11px;background:rgba(15,23,34,0.92);border:1px solid rgba(252,201,52,0.3);">
            <div style="font-size:0.7rem;color:#94a3b8;font-weight:800;">NFL PASSER RATING</div>
            <div style="font-size:1.45rem;font-weight:900;color:#fcc934;">${nflRtg ?? '—'}</div>
            <div style="font-size:0.72rem;color:#cbd5e1;">${cur.comp}/${cur.att} &bull; ${cur.yds} yds &bull; ${cur.td} TD / ${cur.int} INT</div>
          </div>
          <div style="padding:10px;border-radius:11px;background:rgba(15,23,34,0.92);border:1px solid rgba(56,189,248,0.3);">
            <div style="font-size:0.7rem;color:#94a3b8;font-weight:800;">NCAA PASS EFFICIENCY</div>
            <div style="font-size:1.45rem;font-weight:900;color:#38bdf8;">${ncaaRtg ?? '—'}</div>
            <div style="font-size:0.72rem;color:#cbd5e1;">Official FBS/FCS/D2/D3 Formula</div>
          </div>
          <div style="padding:10px;border-radius:11px;background:rgba(15,23,34,0.92);border:1px solid rgba(80,227,154,0.3);">
            <div style="font-size:0.7rem;color:#94a3b8;font-weight:800;">3RD-DOWN CONV %</div>
            <div style="font-size:1.35rem;font-weight:900;color:#50e39a;">${thirdPct}</div>
            <div style="font-size:0.72rem;color:#cbd5e1;">Explosive 15+ yd: ${cur.exp15}</div>
          </div>
          <div style="padding:10px;border-radius:11px;background:rgba(15,23,34,0.92);border:1px solid rgba(255,92,108,0.3);">
            <div style="font-size:0.7rem;color:#94a3b8;font-weight:800;">RED-ZONE TD %</div>
            <div style="font-size:1.35rem;font-weight:900;color:#ff5c6c;">${rzPct}</div>
            <div style="font-size:0.72rem;color:#cbd5e1;">Inside Opp 20-Yd Line</div>
          </div>
        </div>

        <div style="padding:11px;border-radius:12px;background:rgba(255,255,255,0.04);display:flex;flex-direction:column;gap:8px;">
          <div style="font-size:0.74rem;font-weight:800;color:#fcc934;">LOG VERIFIED PASS / SITUATION FOR ${esc(
            teamName.toUpperCase()
          )}</div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;align-items:center;">
            <input id="v7-pass-yds" type="number" placeholder="Pass Yds" class="text-input" style="width:96px;" />
            <button id="btn-v7-comp" type="button" class="primary-btn">+ Complete</button>
            <button id="btn-v7-tdpass" type="button" class="primary-btn" style="background:#50e39a;color:#08131c;">+ TD Pass</button>
            <button id="btn-v7-inc" type="button" class="secondary-btn">+ Incomplete</button>
            <button id="btn-v7-int" type="button" class="secondary-btn" style="color:#ff5c6c;">+ INT</button>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <button id="btn-v7-3conv" type="button" class="photo-glass-btn">3rd Down Converted</button>
            <button id="btn-v7-3stop" type="button" class="photo-glass-btn">3rd Down Stopped</button>
            <button id="btn-v7-rztd" type="button" class="photo-glass-btn">Red-Zone TD</button>
            <button id="btn-v7-rzstop" type="button" class="photo-glass-btn">Red-Zone FG / Stop</button>
          </div>
        </div>

        <div style="padding:11px;border-radius:12px;background:rgba(15,23,34,0.88);display:flex;flex-direction:column;gap:8px;">
          <div style="font-size:0.74rem;font-weight:800;color:#38bdf8;">LOG COMPLETED DRIVE RESULT (${esc(teamName)})</div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            ${['TOUCHDOWN', 'FIELD GOAL', 'PUNT', 'TURNOVER ON DOWNS', 'TURNOVER', 'END OF HALF']
              .map(
                (res) =>
                  `<button type="button" data-v7-drv="${res}" class="photo-glass-btn" style="font-size:0.74rem;">${res}</button>`
              )
              .join('')}
          </div>
          ${
            st.drives.length === 0
              ? `<div style="font-size:0.8rem;color:var(--text-muted);">0 drives logged yet — tap a drive outcome above as possessions finish.</div>`
              : st.drives
                  .slice()
                  .reverse()
                  .slice(0, 8)
                  .map(
                    (d, idx) =>
                      `<div style="font-size:0.8rem;color:#e2e8f0;padding:5px 8px;border-radius:7px;background:rgba(255,255,255,0.04);">#${
                        st.drives.length - idx
                      } &bull; <strong>${esc(d.team)}</strong> (${esc(d.period)}) &rarr; <span style="color:#fcc934;font-weight:800;">${esc(
                        d.result
                      )}</span></div>`
                  )
                  .join('')
          }
        </div>
      </div>
    `;

    openModal('Drive Ledger, Red-Zone & Passer Rating', '100% Real Logged NFL (0–158.3) & NCAA Efficiency Engine', html);

    document.querySelectorAll('[data-qbr-side]').forEach((b) => {
      b.addEventListener('click', () => {
        activeSide = b.getAttribute('data-qbr-side') || 'away';
        render();
      });
    });

    const getPassYds = () => Number(document.getElementById('v7-pass-yds')?.value || 0);
    document.getElementById('btn-v7-comp')?.addEventListener('click', () => {
      const y = getPassYds();
      cur.att += 1;
      cur.comp += 1;
      cur.yds += y;
      if (y >= 15) cur.exp15 += 1;
      saveDriveQbrState(st);
      render();
    });
    document.getElementById('btn-v7-tdpass')?.addEventListener('click', () => {
      const y = getPassYds();
      cur.att += 1;
      cur.comp += 1;
      cur.yds += y;
      cur.td += 1;
      if (y >= 15) cur.exp15 += 1;
      saveDriveQbrState(st);
      render();
    });
    document.getElementById('btn-v7-inc')?.addEventListener('click', () => {
      cur.att += 1;
      saveDriveQbrState(st);
      render();
    });
    document.getElementById('btn-v7-int')?.addEventListener('click', () => {
      cur.att += 1;
      cur.int += 1;
      saveDriveQbrState(st);
      render();
    });
    document.getElementById('btn-v7-3conv')?.addEventListener('click', () => {
      cur.thirdAtt += 1;
      cur.thirdConv += 1;
      saveDriveQbrState(st);
      render();
    });
    document.getElementById('btn-v7-3stop')?.addEventListener('click', () => {
      cur.thirdAtt += 1;
      saveDriveQbrState(st);
      render();
    });
    document.getElementById('btn-v7-rztd')?.addEventListener('click', () => {
      cur.rzTrips += 1;
      cur.rzTd += 1;
      saveDriveQbrState(st);
      render();
    });
    document.getElementById('btn-v7-rzstop')?.addEventListener('click', () => {
      cur.rzTrips += 1;
      saveDriveQbrState(st);
      render();
    });
    document.querySelectorAll('[data-v7-drv]').forEach((b) => {
      b.addEventListener('click', () => {
        st.drives.push({
          team: teamName,
          period: `P${game?.period || 1}`,
          result: b.getAttribute('data-v7-drv') || 'PUNT',
        });
        saveDriveQbrState(st);
        render();
      });
    });
    document.getElementById('btn-v7-qbr-reset')?.addEventListener('click', () => {
      localStorage.removeItem(V7_DRIVE_QBR_KEY);
      openDriveLedgerAndPasserRatingModal(game, openModal, opts);
    });
  };

  render();
}

// ============================================================================
// 4. PIXEL WATCH 4 "SILENT HUDDLE PLAY-CALLER" (/api/wrist-playcall)
// ============================================================================

export function openSilentWristPlayCallerModal(game, openModal, opts = {}) {
  let cfg;
  try {
    cfg = JSON.parse(localStorage.getItem(V7_WRIST_PIN_KEY) || 'null') || {};
  } catch {
    cfg = {};
  }
  if (!cfg.pin || String(cfg.pin).length !== 6) {
    cfg.pin = randomPin6();
    cfg.coachName = 'Offensive Coord';
    localStorage.setItem(V7_WRIST_PIN_KEY, JSON.stringify(cfg));
  }

  const codeInit = opts.prefillCode || '218';
  const playInit = opts.prefillPlayName || 'Trips Right Mesh Rail';
  const formInit = opts.prefillFormation || 'TRIPS RIGHT';

  const html = `
    <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
      <div style="padding:12px;border-radius:12px;background:rgba(15,23,34,0.94);border:1px solid #fcc934;">
        <div style="font-size:0.73rem;font-weight:800;color:#fcc934;">6-DIGIT WATCH 4 HUDDLE PIN (ENTER ON PIXEL WATCH 4)</div>
        <div style="display:flex;gap:8px;margin-top:6px;flex-wrap:wrap;">
          <input id="v7-wp-pin" type="text" maxlength="6" value="${esc(cfg.pin)}" class="text-input" style="width:140px;font-weight:900;font-size:1.1rem;letter-spacing:0.14em;" />
          <input id="v7-wp-coach" type="text" value="${esc(cfg.coachName || 'Coach')}" placeholder="Sender Role" class="text-input" style="flex:1;" />
        </div>
      </div>

      <div style="padding:12px;border-radius:12px;background:rgba(255,255,255,0.04);display:flex;flex-direction:column;gap:8px;">
        <div style="font-size:0.75rem;font-weight:800;color:#50e39a;">BEAM SILENT WRISTBAND CALL TO PIXEL WATCH 4</div>
        <div style="display:grid;grid-template-columns:100px 140px 1fr;gap:8px;">
          <input id="v7-wp-code" type="text" value="${esc(codeInit)}" placeholder="#218" class="text-input" />
          <select id="v7-wp-color" class="text-input">
            <option value="GOLD">GOLD CARD</option>
            <option value="SKY">SKY CARD</option>
            <option value="TURF">TURF CARD</option>
            <option value="CRIMSON">CRIMSON CARD</option>
          </select>
          <input id="v7-wp-word" type="text" value="FALCON" placeholder="Code Word" class="text-input" />
        </div>
        <div style="display:grid;grid-template-columns:160px 1fr;gap:8px;">
          <input id="v7-wp-form" type="text" value="${esc(formInit)}" placeholder="Formation" class="text-input" />
          <input id="v7-wp-play" type="text" value="${esc(playInit)}" placeholder="Play Concept Name" class="text-input" />
        </div>
        <button id="btn-v7-wp-send" type="button" class="primary-btn" style="font-weight:900;">Beam Silent Haptic Play-Call to Watch 4</button>
        <div id="v7-wp-status" style="font-size:0.8rem;color:#38bdf8;">Ready — linked Pixel Watch 4 wrists will vibrate discreetly and flash the wristband card.</div>
      </div>
    </div>
  `;

  openModal('Pixel Watch 4 Silent Huddle Play-Caller', 'Phone/Web-to-Wrist Encrypted 6-Digit Playbook Beam', html);

  document.getElementById('btn-v7-wp-send')?.addEventListener('click', async () => {
    const pin = (document.getElementById('v7-wp-pin')?.value || '').replace(/\D/g, '');
    const coachName = document.getElementById('v7-wp-coach')?.value?.trim() || 'Coach';
    if (pin.length !== 6) {
      opts.onNotify?.('Enter a 6-digit numeric Huddle PIN.');
      return;
    }
    localStorage.setItem(V7_WRIST_PIN_KEY, JSON.stringify({ pin, coachName }));
    const payload = {
      pin,
      coachName,
      code: document.getElementById('v7-wp-code')?.value?.trim() || '101',
      color: document.getElementById('v7-wp-color')?.value || 'GOLD',
      word: document.getElementById('v7-wp-word')?.value?.trim() || 'HUDDLE',
      formation: document.getElementById('v7-wp-form')?.value?.trim() || '',
      playName: document.getElementById('v7-wp-play')?.value?.trim() || 'Play Call',
    };
    const statusEl = document.getElementById('v7-wp-status');
    if (statusEl) statusEl.textContent = 'Beaming play-call to Watch 4 wrist...';
    const res = await postWithDeadZoneQueue('/api/wrist-playcall', payload, `Wrist Play-Call #${payload.code}`);
    if (statusEl) {
      statusEl.textContent = res.ok
        ? `Beamed #${payload.code} ${payload.word} (${payload.playName}) to PIN ${pin}!`
        : `Offline: Queued #${payload.code} in Stadium Dead-Zone Sync Queue.`;
    }
  });
}

// ============================================================================
// 5. LIVE NFL PLAYOFF PICTURE & NCAA CONFERENCE STANDINGS CENTER
// ============================================================================

export function openLiveStandingsCenterModal(openModal) {
  let activeLeague = 'nfl';
  let activeGroupIdx = 0;
  let cachedGroups = [];

  const loadFavSet = () => {
    try {
      const raw = JSON.parse(localStorage.getItem('sideline_wave7_fav_teams_v1') || '[]');
      return new Set((Array.isArray(raw) ? raw : []).map((x) => String(x).toUpperCase()));
    } catch {
      return new Set();
    }
  };

  const renderUI = (loading = false, errMsg = '') => {
    const favs = loadFavSet();
    const grp = cachedGroups[activeGroupIdx] || null;
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:10px;">
        <div style="display:flex;gap:8px;flex-wrap:wrap;justify-content:space-between;align-items:center;">
          <div style="display:flex;gap:6px;">
            <button type="button" data-v7-st-lg="nfl" class="${activeLeague === 'nfl' ? 'primary-btn' : 'secondary-btn'}">NFL Playoff &amp; Conf</button>
            <button type="button" data-v7-st-lg="college-football" class="${
              activeLeague === 'college-football' ? 'primary-btn' : 'secondary-btn'
            }">NCAA Conferences</button>
          </div>
          <button id="btn-v7-st-refresh" type="button" class="photo-glass-btn">Refresh Live</button>
        </div>

        ${
          cachedGroups.length > 0
            ? `<div style="display:flex;gap:5px;flex-wrap:wrap;">
                ${cachedGroups
                  .map(
                    (g, i) => `
                    <button type="button" data-v7-st-grp="${i}" class="photo-glass-btn" style="padding:4px 10px;font-size:0.74rem;border-color:${
                      i === activeGroupIdx ? '#fcc934' : 'rgba(255,255,255,0.14)'
                    };color:${i === activeGroupIdx ? '#fcc934' : '#fff'};">${esc(g.groupName)}</button>`
                  )
                  .join('')}
              </div>`
            : ''
        }

        ${
          loading
            ? `<div style="padding:18px;text-align:center;color:#38bdf8;font-weight:700;">Loading live official standings...</div>`
            : errMsg
              ? `<div style="padding:14px;border-radius:10px;background:rgba(255,92,108,0.14);color:#ff8a96;">${esc(errMsg)}</div>`
              : !grp
                ? `<div style="padding:14px;color:var(--text-muted);">No standings returned yet.</div>`
                : `<div style="display:flex;flex-direction:column;gap:5px;max-height:46vh;overflow-y:auto;">
                    ${(grp.teams || [])
                      .map((t, idx) => {
                        const isFav =
                          favs.has(`${activeLeague.toUpperCase()}:${String(t.abbrev).toUpperCase()}`) ||
                          favs.has(String(t.abbrev).toUpperCase());
                        const rec = t.record || t.overallRecord || `${t.wins}-${t.losses}`;
                        const sub =
                          activeLeague === 'nfl'
                            ? `${t.seed > 0 ? `Seed #${t.seed} • ` : ''}${t.division || ''} • PF ${t.pf} / PA ${t.pa} (${t.diff})`
                            : `Conf ${t.confRecord || '—'} • PF ${t.pf} / PA ${t.pa} (${t.diff})`;
                        return `
                          <div style="padding:8px 11px;border-radius:10px;background:${
                            isFav ? 'rgba(252,201,52,0.16)' : 'rgba(15,23,34,0.88)'
                          };border:1px solid ${
                            isFav ? '#fcc934' : 'rgba(255,255,255,0.08)'
                          };display:flex;justify-content:space-between;align-items:center;gap:8px;">
                            <div style="display:flex;align-items:center;gap:9px;">
                              <span style="font-weight:900;color:#94a3b8;width:22px;">${idx + 1}</span>
                              ${
                                t.logo
                                  ? `<img src="${esc(t.logo)}" alt="" width="24" height="24" style="border-radius:50%;object-fit:contain;" />`
                                  : ''
                              }
                              <div>
                                <div style="font-weight:800;font-size:0.86rem;color:#fff;">${isFav ? '★ ' : ''}${esc(t.name)}</div>
                                <div style="font-size:0.72rem;color:#94a3b8;">${esc(sub)}</div>
                              </div>
                            </div>
                            <div style="font-family:var(--font-display);font-size:0.98rem;font-weight:900;color:#50e39a;">${esc(
                              rec
                            )}</div>
                          </div>
                        `;
                      })
                      .join('')}
                  </div>`
        }
      </div>
    `;

    openModal('Live NFL Playoff & NCAA Standings Center', '100% Real-Time Official Records & ★ My Teams Highlights', html);

    document.querySelectorAll('[data-v7-st-lg]').forEach((b) => {
      b.addEventListener('click', () => {
        activeLeague = b.getAttribute('data-v7-st-lg') || 'nfl';
        activeGroupIdx = 0;
        fetchData();
      });
    });
    document.querySelectorAll('[data-v7-st-grp]').forEach((b) => {
      b.addEventListener('click', () => {
        activeGroupIdx = Number(b.getAttribute('data-v7-st-grp') || 0);
        renderUI(false, '');
      });
    });
    document.getElementById('btn-v7-st-refresh')?.addEventListener('click', () => fetchData());
  };

  const fetchData = async () => {
    renderUI(true, '');
    try {
      const resp = await fetch(`/api/live-standings?league=${encodeURIComponent(activeLeague)}`);
      const data = await resp.json();
      if (!resp.ok) throw new Error(data?.error || `HTTP ${resp.status}`);
      cachedGroups = Array.isArray(data.groups) ? data.groups : [];
      activeGroupIdx = 0;
      renderUI(false, '');
    } catch (err) {
      renderUI(false, err instanceof Error ? err.message : 'Unable to reach live standings feed.');
    }
  };

  fetchData();
}

// ============================================================================
// 6. HANDS-FREE WINTER-GLOVE VOICE SCOREKEEPER
// ============================================================================

export function parseSidelineSpokenCommand(phrase, game) {
  const raw = String(phrase || '').trim();
  const s = raw.toLowerCase();
  if (!s) return null;

  const awayName = String(game?.awayName || 'away').toLowerCase();
  const homeName = String(game?.homeName || 'home').toLowerCase();
  let side = game?.possession === 'home' ? 'home' : 'away';
  if (s.includes('home') || (homeName && s.includes(homeName))) side = 'home';
  else if (s.includes('away') || (awayName && s.includes(awayName))) side = 'away';

  const jerseyMatch = s.match(/(?:number|#|jersey)\s*(\d{1,2})\b/);
  const playerTag = jerseyMatch ? `#${jerseyMatch[1]}` : '';

  if (s.includes('touchdown')) {
    return { kind: 'score', side, points: 6, label: 'Touchdown', playerTag, summary: `Touchdown (${side.toUpperCase()}) ${playerTag}` };
  }
  if (s.includes('field goal')) {
    return { kind: 'score', side, points: 3, label: 'Field Goal', playerTag, summary: `Field Goal +3 (${side.toUpperCase()})` };
  }
  if (s.includes('safety')) {
    return { kind: 'score', side, points: 2, label: 'Safety', playerTag, summary: `Safety +2 (${side.toUpperCase()})` };
  }
  if (s.includes('timeout')) {
    return { kind: 'timeout', side, summary: `Charged Timeout (${side.toUpperCase()})` };
  }
  if (s.includes('start clock') || s.includes('clock on') || s.includes('resume clock')) {
    return { kind: 'clock', running: true, summary: 'Start Game Clock' };
  }
  if (s.includes('stop clock') || s.includes('pause clock') || s.includes('kill clock')) {
    return { kind: 'clock', running: false, summary: 'Stop Game Clock' };
  }
  const ballOnMatch = s.match(/(?:ball on|spot at|at the)\s*(\d{1,2})\b/);
  if (s.includes('first down') || ballOnMatch) {
    const yard = ballOnMatch ? Math.max(1, Math.min(99, Number(ballOnMatch[1]))) : game?.ballOn || 25;
    return {
      kind: 'chains',
      down: s.includes('second down') ? 2 : s.includes('third down') ? 3 : s.includes('fourth down') ? 4 : 1,
      yardsToGo: 10,
      ballOn: yard,
      summary: `Spot Ball on ${yard} • 1st & 10`,
    };
  }
  const gainMatch = s.match(/(?:gain of|for)\s*(-?\d{1,2})\b/);
  if (gainMatch) {
    const delta = Number(gainMatch[1]);
    return { kind: 'gain', yards: delta, summary: `Gain of ${delta} yds` };
  }
  return null;
}

export function openWinterGloveVoiceScorekeeperModal(game, openModal, callbacks = {}) {
  const history = [];
  let autoApply = true;
  let pendingCmd = null;
  let recInstance = null;
  let listening = false;

  const SpeechRec =
    typeof window !== 'undefined' ? window.SpeechRecognition || window.webkitSpeechRecognition : null;

  const handleTranscript = (text) => {
    const parsed = parseSidelineSpokenCommand(text, game);
    if (!parsed) {
      history.unshift(`Heard "${text}" (No matching football action)`);
      render();
      return;
    }
    if (autoApply) {
      callbacks.onApplyVoiceAction?.(parsed);
      history.unshift(`APPLIED: ${parsed.summary}  ["${text}"]`);
      pendingCmd = null;
    } else {
      pendingCmd = { text, parsed };
    }
    render();
  };

  const render = () => {
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <button id="btn-v7-glove-mic" type="button" style="padding:24px 18px;border-radius:18px;border:2px solid ${
          listening ? '#ff5c6c' : '#fcc934'
        };background:${
          listening ? 'rgba(255,92,108,0.2)' : 'rgba(252,201,52,0.16)'
        };color:#fff;font-size:1.15rem;font-weight:900;cursor:pointer;">
          ${listening ? '● LISTENING HANDS-FREE... TAP TO STOP' : 'TAP GIANT GLOVE PAD TO SPEAK PLAY'}
        </button>

        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <label style="font-size:0.82rem;color:#dce6f2;font-weight:700;">
            <input id="cb-v7-voice-auto" type="checkbox" ${autoApply ? 'checked' : ''} />
            Auto-Apply Spoken Commands Hands-Free
          </label>
          <span style="font-size:0.75rem;color:#94a3b8;">Say: "Touchdown Home #12", "Timeout Away", "First down ball on 38", "Stop clock"</span>
        </div>

        ${
          pendingCmd
            ? `<div style="padding:11px;border-radius:11px;background:rgba(80,227,154,0.14);border:1px solid #50e39a;display:flex;justify-content:space-between;align-items:center;">
                <div>
                  <div style="font-size:0.74rem;color:#50e39a;font-weight:800;">CONFIRM SPOKEN ACTION</div>
                  <div style="font-weight:800;color:#fff;">${esc(pendingCmd.parsed.summary)} ("${esc(pendingCmd.text)}")</div>
                </div>
                <button id="btn-v7-voice-confirm" type="button" class="primary-btn">Apply Now</button>
              </div>`
            : ''
        }

        <div style="display:flex;gap:8px;">
          <input id="v7-voice-manual" type="text" placeholder="Or type/dictate phrase: e.g. First down ball on 35" class="text-input" style="flex:1;" />
          <button id="btn-v7-voice-run" type="button" class="secondary-btn">Run Phrase</button>
        </div>

        <div style="display:flex;flex-direction:column;gap:5px;">
          ${history
            .slice(0, 6)
            .map(
              (h) =>
                `<div style="font-size:0.79rem;padding:6px 10px;border-radius:8px;background:rgba(255,255,255,0.04);color:#cbd5e1;">${esc(
                  h
                )}</div>`
            )
            .join('')}
        </div>
      </div>
    `;

    openModal('Hands-Free Winter-Glove Voice Scorekeeper', 'Natural Speech Control for Score, Clocks, Timeouts & Chains', html);

    document.getElementById('cb-v7-voice-auto')?.addEventListener('change', (e) => {
      autoApply = e.target.checked;
    });

    document.getElementById('btn-v7-voice-confirm')?.addEventListener('click', () => {
      if (pendingCmd) {
        callbacks.onApplyVoiceAction?.(pendingCmd.parsed);
        history.unshift(`APPLIED: ${pendingCmd.parsed.summary}`);
        pendingCmd = null;
        render();
      }
    });

    document.getElementById('btn-v7-voice-run')?.addEventListener('click', () => {
      const txt = document.getElementById('v7-voice-manual')?.value?.trim();
      if (txt) handleTranscript(txt);
    });

    document.getElementById('btn-v7-glove-mic')?.addEventListener('click', () => {
      if (!SpeechRec) {
        callbacks.onNotify?.('Browser Speech API unavailable — use Gboard mic in the phrase box below.');
        return;
      }
      if (listening && recInstance) {
        listening = false;
        try {
          recInstance.stop();
        } catch {
          // ignore
        }
        render();
        return;
      }
      recInstance = new SpeechRec();
      recInstance.lang = 'en-US';
      recInstance.interimResults = false;
      recInstance.maxAlternatives = 1;
      listening = true;
      render();
      recInstance.onresult = (ev) => {
        const transcript = ev?.results?.[0]?.[0]?.transcript || '';
        listening = false;
        if (transcript) handleTranscript(transcript);
        else render();
      };
      recInstance.onerror = () => {
        listening = false;
        render();
      };
      recInstance.onend = () => {
        if (listening) {
          listening = false;
          render();
        }
      };
      recInstance.start();
    });
  };

  render();
}

// ============================================================================
// 7. TEAM HELMET, UNIFORM & LOANER GEAR INVENTORY VAULT
// ============================================================================

function loadGearVault() {
  try {
    const arr = JSON.parse(localStorage.getItem(V7_GEAR_VAULT_KEY) || '[]');
    return Array.isArray(arr) ? arr : [];
  } catch {
    return [];
  }
}

function saveGearVault(list) {
  try {
    localStorage.setItem(V7_GEAR_VAULT_KEY, JSON.stringify(list || []));
  } catch {
    // ignore
  }
}

export function openEquipmentInventoryVaultModal(familyRoster, openModal, opts = {}) {
  let filter = 'all';

  const render = () => {
    const items = loadGearVault();
    const shown = items.filter((it) => {
      if (filter === 'out') return !it.returned;
      if (filter === 'returned') return Boolean(it.returned);
      return true;
    });
    const outCount = items.filter((it) => !it.returned).length;

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div style="display:flex;gap:6px;">
            <button type="button" data-gear-flt="all" class="${filter === 'all' ? 'primary-btn' : 'secondary-btn'}">All (${items.length})</button>
            <button type="button" data-gear-flt="out" class="${filter === 'out' ? 'primary-btn' : 'secondary-btn'}">Checked Out (${outCount})</button>
            <button type="button" data-gear-flt="returned" class="${filter === 'returned' ? 'primary-btn' : 'secondary-btn'}">Returned (${
              items.length - outCount
            })</button>
          </div>
          <button id="btn-v7-gear-csv" type="button" class="photo-glass-btn">Export .CSV</button>
        </div>

        <div style="padding:11px;border-radius:12px;background:rgba(15,23,34,0.9);border:1px solid rgba(255,255,255,0.1);display:flex;flex-direction:column;gap:8px;">
          <div style="font-size:0.74rem;font-weight:800;color:#fcc934;">ASSIGN HELMET / PADS / LOANER UNIFORM</div>
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
            <input id="v7-gr-player" list="v7-roster-datalist" type="text" placeholder="Athlete Name & Jersey #" class="text-input" />
            <datalist id="v7-roster-datalist">
              ${(familyRoster || []).map((p) => `<option value="${esc(p.name)} #${esc(p.jersey || '')}"></option>`).join('')}
            </datalist>
            <input id="v7-gr-helmet" type="text" placeholder="Helmet Serial & NOCSAE Year (e.g. SpeedFlex #44 • 2026)" class="text-input" />
          </div>
          <div style="display:grid;grid-template-columns:1fr 1fr auto;gap:8px;">
            <input id="v7-gr-pads" type="text" placeholder="Shoulder Pads Size (e.g. Youth M)" class="text-input" />
            <input id="v7-gr-jersey" type="text" placeholder="Loaner Jersey / Pants Set" class="text-input" />
            <button id="btn-v7-gr-add" type="button" class="primary-btn">+ Issue Gear</button>
          </div>
        </div>

        ${
          shown.length === 0
            ? `<div style="padding:12px;font-size:0.82rem;color:var(--text-muted);">0 equipment items in this view — starts 100% clean with zero synthetic inventory.</div>`
            : `<div style="display:flex;flex-direction:column;gap:6px;max-height:36vh;overflow-y:auto;">
                ${shown
                  .map(
                    (it) => `
                    <div style="padding:9px 12px;border-radius:10px;background:rgba(255,255,255,0.04);border:1px solid ${
                      it.returned ? '#50e39a' : 'rgba(252,201,52,0.35)'
                    };display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
                      <div>
                        <div style="font-weight:800;color:#fff;">${esc(it.player)}</div>
                        <div style="font-size:0.75rem;color:#94a3b8;">Helmet: ${esc(it.helmet || '—')} &bull; Pads: ${esc(
                          it.pads || '—'
                        )} &bull; Uniform: ${esc(it.jersey || '—')}</div>
                      </div>
                      <div style="display:flex;gap:8px;align-items:center;">
                        <button type="button" data-gear-toggle="${esc(it.id)}" class="photo-glass-btn" style="color:${
                          it.returned ? '#50e39a' : '#fcc934'
                        };">${it.returned ? 'Returned ✓' : 'Mark Returned'}</button>
                        <button type="button" data-gear-del="${esc(it.id)}" class="photo-glass-btn" style="color:#ff5c6c;">✕</button>
                      </div>
                    </div>`
                  )
                  .join('')}
              </div>`
        }
      </div>
    `;

    openModal('Team Helmet, Uniform & Gear Vault', 'NOCSAE Helmet Serial, Pad Size & End-of-Season Return Ledger', html);

    document.querySelectorAll('[data-gear-flt]').forEach((b) => {
      b.addEventListener('click', () => {
        filter = b.getAttribute('data-gear-flt') || 'all';
        render();
      });
    });

    document.getElementById('btn-v7-gr-add')?.addEventListener('click', () => {
      const player = document.getElementById('v7-gr-player')?.value?.trim();
      if (!player) {
        opts.onNotify?.('Enter athlete name.');
        return;
      }
      const list = loadGearVault();
      list.push({
        id: `gr_${Date.now()}`,
        player,
        helmet: document.getElementById('v7-gr-helmet')?.value?.trim() || '',
        pads: document.getElementById('v7-gr-pads')?.value?.trim() || '',
        jersey: document.getElementById('v7-gr-jersey')?.value?.trim() || '',
        returned: false,
      });
      saveGearVault(list);
      render();
    });

    document.querySelectorAll('[data-gear-toggle]').forEach((b) => {
      b.addEventListener('click', () => {
        const id = b.getAttribute('data-gear-toggle');
        const list = loadGearVault().map((it) => (it.id === id ? { ...it, returned: !it.returned } : it));
        saveGearVault(list);
        render();
      });
    });

    document.querySelectorAll('[data-gear-del]').forEach((b) => {
      b.addEventListener('click', () => {
        const id = b.getAttribute('data-gear-del');
        saveGearVault(loadGearVault().filter((it) => it.id !== id));
        render();
      });
    });

    document.getElementById('btn-v7-gear-csv')?.addEventListener('click', () => {
      const rows = [['Athlete', 'Helmet_NOCSAE', 'Shoulder_Pads', 'Uniform_Set', 'Status']];
      for (const it of loadGearVault()) {
        rows.push([it.player, it.helmet, it.pads, it.jersey, it.returned ? 'Returned' : 'Checked Out']);
      }
      const csv = rows.map((r) => r.map((v) => `"${String(v ?? '').replace(/"/g, '""')}"`).join(',')).join('\n');
      const blob = new Blob([csv], { type: 'text/csv' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'Sideline_Equipment_Inventory.csv';
      a.click();
      setTimeout(() => URL.revokeObjectURL(url), 1500);
    });
  };

  render();
}
