// Wave 12 (v4.8.0): 6-Pillar Flagship Pro Coaching, Officiating, Film & Tournament Suite
// 1. Hudl-Style Film Room, Slow-Mo Scrubber & Telestrator (Video <-> Play Log Timestamp Linking + Annotated PNG Export)
// 2. Next-Gen Stats 2D QB Pass Spray Chart (12 Turf Zones) & 7-Gap O-Line Run Heatmap (100% blank until charted)
// 3. Division-Aware 4th-Down Decision Bot (All 19 Divisions) & Live Play-by-Play Win-Probability Curve
// 4. Instant "What's the Ruling?" Situational Referee Casebook (Youth/BAYFL vs NFHS vs NCAA vs NFL)
// 5. Saturday Jamboree / 7-on-7 / Flag Multi-Field Tournament Director + Live Cloud QR (?tourney=XXXXXX)
// 6. Hands-Free "Drive Home" Car Audio Mode for ★ My Teams (25s Live ESPN Score & RedZone Voice Announcer)
// Strictly zero artificial/pre-filled fallback stats or automatic Google Calendar writes.

import { getLevelById } from './presets.js';
import { renderQrSvgMarkup } from './overachieverSuite.js';
import { isFavoriteTeam, loadFavoriteTeamKeys } from './wave7LiveHub.js';

const FILM_TAGS_STORAGE_KEY = 'sideline_w12_film_tags_v1';
const NGS_SPRAY_STORAGE_KEY = 'sideline_w12_ngs_chart_v1';
const TOURNEY_STORAGE_KEY = 'sideline_w12_tournament_v1';

function esc(val) {
  return String(val ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function clamp(v, lo, hi) {
  return Math.max(lo, Math.min(hi, v));
}

function formatFilmTimestamp(sec) {
  const s = Math.max(0, Number(sec) || 0);
  const mins = Math.floor(s / 60);
  const rem = s - mins * 60;
  const whole = Math.floor(rem);
  const tenths = Math.floor((rem - whole + 1e-6) * 10);
  return `${mins}:${String(whole).padStart(2, '0')}.${tenths}`;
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
// 1. HUDL-STYLE FILM ROOM, SLOW-MO SCRUBBER & TELESTRATOR (VIDEO <-> PLAY LOG)
// ============================================================================

function loadFilmPlayTags(gameId) {
  try {
    const all = JSON.parse(localStorage.getItem(FILM_TAGS_STORAGE_KEY) || '{}');
    return all[String(gameId || 'active_draft')] || {};
  } catch {
    return {};
  }
}

function saveFilmPlayTag(gameId, playKey, timeSec) {
  try {
    const key = String(gameId || 'active_draft');
    const all = JSON.parse(localStorage.getItem(FILM_TAGS_STORAGE_KEY) || '{}');
    if (!all[key]) all[key] = {};
    if (timeSec === null || timeSec === undefined) {
      delete all[key][playKey];
    } else {
      all[key][playKey] = Math.round(Number(timeSec) * 10) / 10;
    }
    localStorage.setItem(FILM_TAGS_STORAGE_KEY, JSON.stringify(all));
  } catch {
    // ignore storage quota
  }
}

function drawTelestratorStrokeList(ctx, strokes, width, height) {
  for (const st of strokes) {
    if (!st || !Array.isArray(st.pts) || st.pts.length === 0) continue;
    ctx.save();
    ctx.strokeStyle = st.color || '#FCC934';
    ctx.fillStyle = st.color || '#FCC934';
    ctx.lineWidth = Math.max(3, Math.round(width * 0.0055));
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';
    ctx.shadowColor = 'rgba(0,0,0,0.65)';
    ctx.shadowBlur = 6;

    if (st.tool === 'freehand') {
      ctx.beginPath();
      st.pts.forEach((pt, idx) => {
        const px = pt.x * width;
        const py = pt.y * height;
        if (idx === 0) ctx.moveTo(px, py);
        else ctx.lineTo(px, py);
      });
      ctx.stroke();
    } else if (st.tool === 'arrow' && st.pts.length >= 2) {
      const p0 = st.pts[0];
      const p1 = st.pts[st.pts.length - 1];
      const x0 = p0.x * width;
      const y0 = p0.y * height;
      const x1 = p1.x * width;
      const y1 = p1.y * height;
      ctx.beginPath();
      ctx.moveTo(x0, y0);
      ctx.lineTo(x1, y1);
      ctx.stroke();

      const angle = Math.atan2(y1 - y0, x1 - x0);
      const headLen = Math.max(14, width * 0.024);
      ctx.beginPath();
      ctx.moveTo(x1, y1);
      ctx.lineTo(x1 - headLen * Math.cos(angle - Math.PI / 6), y1 - headLen * Math.sin(angle - Math.PI / 6));
      ctx.lineTo(x1 - headLen * Math.cos(angle + Math.PI / 6), y1 - headLen * Math.sin(angle + Math.PI / 6));
      ctx.closePath();
      ctx.fill();
    } else if (st.tool === 'circle' && st.pts.length >= 2) {
      const p0 = st.pts[0];
      const p1 = st.pts[st.pts.length - 1];
      const cx = ((p0.x + p1.x) / 2) * width;
      const cy = ((p0.y + p1.y) / 2) * height;
      const rx = Math.max(10, (Math.abs(p1.x - p0.x) / 2) * width);
      const ry = Math.max(10, (Math.abs(p1.y - p0.y) / 2) * height);
      ctx.beginPath();
      ctx.ellipse(cx, cy, rx, ry, 0, 0, Math.PI * 2);
      ctx.stroke();
    }
    ctx.restore();
  }
}

export function openFilmRoomTelestratorModal(game, openModal, callbacks = {}) {
  const gameKey = game?.cloudId || game?.title || 'active_draft';
  let activeTool = 'arrow'; // 'arrow' | 'freehand' | 'circle'
  let activeColor = '#FCC934';
  let playbackSpeed = 1.0;
  let strokes = [];
  let drawingStroke = null;
  let currentObjectUrl = '';

  const html = `
    <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
      <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
        <div>
          <div style="font-size:0.73rem;font-weight:800;letter-spacing:0.1em;color:#fcc934;text-transform:uppercase;">
            HUDL-STYLE FILM ROOM &bull; SLOW-MO &bull; TELESTRATOR
          </div>
          <div style="font-size:0.82rem;color:var(--text-muted);">
            Load sideline clip, scrub at 0.25&times;&ndash;1.5&times;, telestrate routes/coverage, &amp; link snaps to real plays.
          </div>
        </div>
        <label class="primary-btn" style="cursor:pointer;display:inline-flex;align-items:center;gap:6px;">
          <span>Load Sideline Video</span>
          <input id="inp-w12-film-file" type="file" accept="video/*" style="display:none;" />
        </label>
      </div>

      <div id="w12-film-stage" style="position:relative;width:100%;aspect-ratio:16/9;background:#05080c;border:1px solid rgba(255,255,255,0.14);border-radius:14px;overflow:hidden;">
        <video id="w12-film-video" playsinline preload="metadata" style="width:100%;height:100%;object-fit:contain;display:block;"></video>
        <canvas id="w12-film-canvas" width="960" height="540" style="position:absolute;inset:0;width:100%;height:100%;touch-action:none;cursor:crosshair;"></canvas>
        <div id="w12-film-placeholder" style="position:absolute;inset:0;display:flex;flex-direction:column;align-items:center;justify-content:center;pointer-events:none;padding:18px;text-align:center;">
          <div style="font-weight:800;font-size:1rem;color:#e5eef8;">Load Any Game Clip or Draw Directly on Chalkboard</div>
          <div style="font-size:0.8rem;color:#93a5b8;margin-top:4px;">Supports MP4 / WebM / MOV phone clips &bull; Zero cloud upload required</div>
        </div>
      </div>

      <!-- Scrubber & Slow-Mo Transport -->
      <div style="background:rgba(15,23,34,0.88);border:1px solid rgba(255,255,255,0.09);border-radius:12px;padding:10px 12px;display:flex;flex-direction:column;gap:8px;">
        <div style="display:flex;align-items:center;gap:10px;">
          <button id="btn-w12-film-play" type="button" class="primary-btn" style="min-width:78px;">Play</button>
          <button id="btn-w12-film-prev-frame" type="button" class="secondary-btn" title="Step back 0.1s">&minus;0.1s</button>
          <button id="btn-w12-film-next-frame" type="button" class="secondary-btn" title="Step forward 0.1s">+0.1s</button>
          <input id="inp-w12-film-scrub" type="range" min="0" max="100" step="0.05" value="0" style="flex:1;" aria-label="Video timeline scrubber" />
          <span id="lbl-w12-film-time" style="font-family:var(--font-mono, monospace);font-size:0.84rem;font-weight:800;color:#fcc934;min-width:86px;text-align:right;">0:00.0 / 0:00.0</span>
        </div>
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div style="display:flex;gap:6px;align-items:center;flex-wrap:wrap;">
            <span style="font-size:0.74rem;font-weight:800;color:#93a5b8;text-transform:uppercase;">Speed:</span>
            <button type="button" class="secondary-btn" data-w12-speed="0.25">0.25&times;</button>
            <button type="button" class="secondary-btn" data-w12-speed="0.5">0.5&times;</button>
            <button type="button" class="primary-btn" data-w12-speed="1">1.0&times;</button>
            <button type="button" class="secondary-btn" data-w12-speed="1.5">1.5&times;</button>
          </div>
          <div style="display:flex;gap:6px;align-items:center;flex-wrap:wrap;">
            <button type="button" class="primary-btn" data-w12-tool="arrow">Arrow</button>
            <button type="button" class="secondary-btn" data-w12-tool="circle">Spotlight</button>
            <button type="button" class="secondary-btn" data-w12-tool="freehand">Freehand</button>
            <button type="button" class="secondary-btn" data-w12-color="#FCC934" style="border-bottom:3px solid #FCC934;">Gold</button>
            <button type="button" class="secondary-btn" data-w12-color="#FF5C5C" style="border-bottom:3px solid #FF5C5C;">Red</button>
            <button type="button" class="secondary-btn" data-w12-color="#4FC3F7" style="border-bottom:3px solid #4FC3F7;">Sky</button>
            <button id="btn-w12-film-undo" type="button" class="secondary-btn">Undo</button>
            <button id="btn-w12-film-clear" type="button" class="secondary-btn">Clear Ink</button>
            <button id="btn-w12-film-png" type="button" class="primary-btn">Export Frame .PNG</button>
          </div>
        </div>
      </div>

      <!-- Video <-> Play Log Timestamp Linker -->
      <div style="background:rgba(15,23,34,0.88);border:1px solid rgba(255,255,255,0.09);border-radius:12px;padding:12px;">
        <div style="font-size:0.76rem;font-weight:800;letter-spacing:0.08em;color:#50e39a;text-transform:uppercase;margin-bottom:8px;">
          PLAY-BY-PLAY TIMESTAMP INDEX (${Array.isArray(game?.plays) ? game.plays.length : 0} LOGGED PLAYS)
        </div>
        <div id="w12-film-playlog" style="display:flex;flex-direction:column;gap:6px;max-height:210px;overflow-y:auto;"></div>
      </div>
    </div>
  `;

  openModal('Hudl-Style Film Room & Telestrator', `${game?.awayName || 'Away'} vs ${game?.homeName || 'Home'}`, html);

  const video = document.getElementById('w12-film-video');
  const canvas = document.getElementById('w12-film-canvas');
  const placeholder = document.getElementById('w12-film-placeholder');
  const scrub = document.getElementById('inp-w12-film-scrub');
  const timeLbl = document.getElementById('lbl-w12-film-time');
  const playBtn = document.getElementById('btn-w12-film-play');
  const playLogHost = document.getElementById('w12-film-playlog');
  if (!video || !canvas) return;
  const ctx = canvas.getContext('2d');

  const redrawOverlay = () => {
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    if (!video.src) {
      // Dark gridiron chalkboard backdrop when no clip loaded yet
      ctx.fillStyle = '#09131c';
      ctx.fillRect(0, 0, canvas.width, canvas.height);
      ctx.strokeStyle = 'rgba(255,255,255,0.08)';
      ctx.lineWidth = 2;
      for (let x = 96; x < canvas.width; x += 96) {
        ctx.beginPath();
        ctx.moveTo(x, 0);
        ctx.lineTo(x, canvas.height);
        ctx.stroke();
      }
    }
    const all = drawingStroke ? [...strokes, drawingStroke] : strokes;
    drawTelestratorStrokeList(ctx, all, canvas.width, canvas.height);
  };

  const updateTimeReadout = () => {
    const cur = Number(video.currentTime || 0);
    const dur = Number.isFinite(video.duration) && video.duration > 0 ? video.duration : 0;
    if (scrub && dur > 0) {
      scrub.max = String(dur);
      scrub.value = String(cur);
    }
    if (timeLbl) {
      timeLbl.textContent = `${formatFilmTimestamp(cur)} / ${formatFilmTimestamp(dur)}`;
    }
    if (playBtn) {
      playBtn.textContent = video.paused ? 'Play' : 'Pause';
    }
  };

  const renderTaggedPlayList = () => {
    if (!playLogHost) return;
    const plays = Array.isArray(game?.plays) ? game.plays : [];
    if (plays.length === 0) {
      playLogHost.innerHTML = `<div style="font-size:0.82rem;color:var(--text-muted);padding:8px 0;">No plays logged in active game yet. Score or log snaps on the Scoreboard tab to link video timestamps here.</div>`;
      return;
    }
    const tags = loadFilmPlayTags(gameKey);
    playLogHost.innerHTML = plays
      .map((pl, idx) => {
        const pKey = String(pl.id || `idx_${idx}`);
        const taggedSec = tags[pKey];
        const hasTag = taggedSec !== undefined && taggedSec !== null;
        const label = pl.label || pl.type || `Play #${idx + 1}`;
        const meta = [pl.teamName || '', pl.player ? `(${pl.player})` : '', pl.clock || '']
          .filter(Boolean)
          .join(' • ');
        return `
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;padding:7px 10px;border-radius:9px;background:rgba(255,255,255,0.04);border:1px solid rgba(255,255,255,0.07);">
            <div style="min-width:0;flex:1;">
              <div style="font-size:0.83rem;font-weight:700;color:#fff;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${esc(label)}</div>
              <div style="font-size:0.73rem;color:#93a5b8;">${esc(meta || `Snap #${idx + 1}`)}</div>
            </div>
            <div style="display:flex;gap:6px;align-items:center;flex-shrink:0;">
              ${
                hasTag
                  ? `<button type="button" class="primary-btn" style="padding:4px 9px;font-size:0.75rem;" data-w12-seek="${esc(taggedSec)}">&#9654; ${esc(formatFilmTimestamp(taggedSec))}</button>`
                  : ''
              }
              <button type="button" class="secondary-btn" style="padding:4px 9px;font-size:0.75rem;" data-w12-tag-play="${esc(pKey)}">
                ${hasTag ? 'Re-Tag' : 'Tag Time'}
              </button>
            </div>
          </div>
        `;
      })
      .join('');

    playLogHost.querySelectorAll('[data-w12-tag-play]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const pKey = btn.getAttribute('data-w12-tag-play');
        const t = Number(video.currentTime || 0);
        saveFilmPlayTag(gameKey, pKey, t);
        renderTaggedPlayList();
        if (typeof callbacks.onNotify === 'function') {
          callbacks.onNotify(`Tagged play at video timestamp ${formatFilmTimestamp(t)}`);
        }
      });
    });

    playLogHost.querySelectorAll('[data-w12-seek]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const targetSec = Number(btn.getAttribute('data-w12-seek') || 0);
        video.pause();
        video.currentTime = Math.max(0, targetSec);
        updateTimeReadout();
      });
    });
  };

  const toNormPt = (ev) => {
    const rect = canvas.getBoundingClientRect();
    const clientX = ev.touches?.[0]?.clientX ?? ev.clientX;
    const clientY = ev.touches?.[0]?.clientY ?? ev.clientY;
    return {
      x: clamp((clientX - rect.left) / Math.max(1, rect.width), 0, 1),
      y: clamp((clientY - rect.top) / Math.max(1, rect.height), 0, 1),
    };
  };

  canvas.addEventListener('pointerdown', (ev) => {
    if (!video.paused) video.pause();
    if (placeholder) placeholder.style.display = 'none';
    canvas.setPointerCapture?.(ev.pointerId);
    drawingStroke = { tool: activeTool, color: activeColor, pts: [toNormPt(ev)] };
    redrawOverlay();
  });

  canvas.addEventListener('pointermove', (ev) => {
    if (!drawingStroke) return;
    const pt = toNormPt(ev);
    if (drawingStroke.tool === 'freehand') {
      drawingStroke.pts.push(pt);
    } else {
      drawingStroke.pts = [drawingStroke.pts[0], pt];
    }
    redrawOverlay();
  });

  const finishPointer = () => {
    if (!drawingStroke) return;
    if (drawingStroke.pts.length >= 2 || drawingStroke.tool === 'freehand') {
      strokes.push(drawingStroke);
    }
    drawingStroke = null;
    redrawOverlay();
  };
  canvas.addEventListener('pointerup', finishPointer);
  canvas.addEventListener('pointercancel', finishPointer);

  document.getElementById('inp-w12-film-file')?.addEventListener('change', (ev) => {
    const file = ev.target.files?.[0];
    if (!file) return;
    if (currentObjectUrl) URL.revokeObjectURL(currentObjectUrl);
    currentObjectUrl = URL.createObjectURL(file);
    video.src = currentObjectUrl;
    video.playbackRate = playbackSpeed;
    if (placeholder) placeholder.style.display = 'none';
    redrawOverlay();
  });

  video.addEventListener('loadedmetadata', updateTimeReadout);
  video.addEventListener('timeupdate', updateTimeReadout);
  video.addEventListener('play', updateTimeReadout);
  video.addEventListener('pause', updateTimeReadout);

  playBtn?.addEventListener('click', () => {
    if (!video.src) {
      if (typeof callbacks.onNotify === 'function') {
        callbacks.onNotify('Choose a sideline video clip first using "Load Sideline Video".');
      }
      return;
    }
    if (video.paused) {
      video.playbackRate = playbackSpeed;
      video.play().catch(() => {});
    } else {
      video.pause();
    }
  });

  document.getElementById('btn-w12-film-prev-frame')?.addEventListener('click', () => {
    video.pause();
    video.currentTime = Math.max(0, (video.currentTime || 0) - 0.1);
    updateTimeReadout();
  });

  document.getElementById('btn-w12-film-next-frame')?.addEventListener('click', () => {
    video.pause();
    const maxDur = Number.isFinite(video.duration) ? video.duration : 99999;
    video.currentTime = Math.min(maxDur, (video.currentTime || 0) + 0.1);
    updateTimeReadout();
  });

  scrub?.addEventListener('input', () => {
    video.pause();
    video.currentTime = Number(scrub.value || 0);
    updateTimeReadout();
  });

  document.querySelectorAll('[data-w12-speed]').forEach((btn) => {
    btn.addEventListener('click', () => {
      playbackSpeed = Number(btn.getAttribute('data-w12-speed') || 1);
      video.playbackRate = playbackSpeed;
      document.querySelectorAll('[data-w12-speed]').forEach((b) => {
        b.className = Number(b.getAttribute('data-w12-speed')) === playbackSpeed ? 'primary-btn' : 'secondary-btn';
      });
    });
  });

  document.querySelectorAll('[data-w12-tool]').forEach((btn) => {
    btn.addEventListener('click', () => {
      activeTool = btn.getAttribute('data-w12-tool') || 'arrow';
      document.querySelectorAll('[data-w12-tool]').forEach((b) => {
        b.className = b.getAttribute('data-w12-tool') === activeTool ? 'primary-btn' : 'secondary-btn';
      });
    });
  });

  document.querySelectorAll('[data-w12-color]').forEach((btn) => {
    btn.addEventListener('click', () => {
      activeColor = btn.getAttribute('data-w12-color') || '#FCC934';
    });
  });

  document.getElementById('btn-w12-film-undo')?.addEventListener('click', () => {
    strokes.pop();
    redrawOverlay();
  });

  document.getElementById('btn-w12-film-clear')?.addEventListener('click', () => {
    strokes = [];
    redrawOverlay();
  });

  document.getElementById('btn-w12-film-png')?.addEventListener('click', () => {
    const out = document.createElement('canvas');
    out.width = 1280;
    out.height = 720;
    const octx = out.getContext('2d');
    octx.fillStyle = '#070B10';
    octx.fillRect(0, 0, out.width, out.height);

    if (video.src && video.videoWidth > 0 && video.videoHeight > 0) {
      const scale = Math.min(out.width / video.videoWidth, out.height / video.videoHeight);
      const dw = video.videoWidth * scale;
      const dh = video.videoHeight * scale;
      octx.drawImage(video, (out.width - dw) / 2, (out.height - dh) / 2, dw, dh);
    } else {
      octx.drawImage(canvas, 0, 0, out.width, out.height);
    }
    drawTelestratorStrokeList(octx, strokes, out.width, out.height);

    // Lower-third broadcast film slate
    octx.fillStyle = 'rgba(7, 11, 16, 0.86)';
    octx.fillRect(28, out.height - 74, out.width - 56, 52);
    octx.fillStyle = '#FCC934';
    octx.fillRect(28, out.height - 74, 8, 52);
    octx.font = '800 22px system-ui, -apple-system, sans-serif';
    octx.fillText(
      `SIDELINE FILM ROOM  •  ${game?.awayName || 'AWAY'} ${game?.awayScore ?? 0} - ${game?.homeScore ?? 0} ${game?.homeName || 'HOME'}`,
      52,
      out.height - 41
    );
    octx.textAlign = 'right';
    octx.fillStyle = '#B6C4D4';
    octx.font = '700 19px monospace';
    octx.fillText(`STAMP ${formatFilmTimestamp(video.currentTime || 0)}`, out.width - 48, out.height - 41);
    octx.textAlign = 'left';

    downloadCanvasPng(out, `SidelineFamily-FilmRoom-${Date.now()}.png`, () => {
      if (typeof callbacks.onNotify === 'function') {
        callbacks.onNotify('Exported annotated Telestrator Film Frame PNG!');
      }
    });
  });

  redrawOverlay();
  renderTaggedPlayList();
}

// ============================================================================
// 2. NEXT-GEN STATS 2D QB PASS SPRAY CHART & 7-GAP O-LINE RUN HEATMAP
// ============================================================================

const PASS_DEPTH_BANDS = [
  { id: 'deep', label: 'Deep (20+ yds)', shortLabel: '20+ YDS' },
  { id: 'int', label: 'Intermediate (10-19 yds)', shortLabel: '10-19 YDS' },
  { id: 'short', label: 'Short (0-9 yds)', shortLabel: '0-9 YDS' },
  { id: 'behind', label: 'Behind LOS (<0 yds)', shortLabel: 'BEHIND LOS' },
];

const PASS_HORIZ_LANES = [
  { id: 'L', label: 'Left' },
  { id: 'M', label: 'Middle' },
  { id: 'R', label: 'Right' },
];

const RUN_GAPS = [
  { id: 'LE', label: 'L-Edge', sub: 'Outside LT' },
  { id: 'LC', label: 'L-C Gap', sub: 'LT / LG' },
  { id: 'LB', label: 'L-B Gap', sub: 'LG / C' },
  { id: 'A', label: 'A-Gap', sub: 'Center' },
  { id: 'RB', label: 'R-B Gap', sub: 'C / RG' },
  { id: 'RC', label: 'R-C Gap', sub: 'RG / RT' },
  { id: 'RE', label: 'R-Edge', sub: 'Outside RT' },
];

function loadNgsEvents() {
  try {
    const parsed = JSON.parse(localStorage.getItem(NGS_SPRAY_STORAGE_KEY) || '[]');
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function saveNgsEvents(list) {
  try {
    localStorage.setItem(NGS_SPRAY_STORAGE_KEY, JSON.stringify((list || []).slice(-400)));
  } catch {
    // ignore quota
  }
}

function drawNgsChartCanvas(canvas, events, teamName, teamHex) {
  if (!canvas) return;
  const ctx = canvas.getContext('2d');
  const W = canvas.width;
  const H = canvas.height;

  ctx.fillStyle = '#07111A';
  ctx.fillRect(0, 0, W, H);

  // Header bar
  const safeHex = /^#[0-9A-Fa-f]{6}$/.test(teamHex || '') ? teamHex : '#FCC934';
  ctx.fillStyle = '#0D1824';
  ctx.fillRect(0, 0, W, 68);
  ctx.fillStyle = safeHex;
  ctx.fillRect(0, 0, 12, 68);

  const passes = events.filter((e) => e.kind === 'pass');
  const rushes = events.filter((e) => e.kind === 'run');
  const comps = passes.filter((e) => e.outcome === 'comp' || e.outcome === 'td').length;
  const passYds = passes.reduce((s, e) => s + (e.outcome === 'comp' || e.outcome === 'td' ? Number(e.yards || 0) : 0), 0);
  const rushYds = rushes.reduce((s, e) => s + Number(e.yards || 0), 0);

  ctx.font = '800 22px system-ui, -apple-system, sans-serif';
  ctx.fillStyle = '#FFFFFF';
  ctx.fillText(`${String(teamName || 'OFFENSE').toUpperCase()}  •  NEXT-GEN 2D PASS SPRAY & RUN-GAP HEATMAP`, 26, 30);

  ctx.font = '700 15px system-ui, -apple-system, sans-serif';
  ctx.fillStyle = '#93A5B8';
  const passStat =
    passes.length > 0
      ? `PASS: ${comps}/${passes.length} (${Math.round((comps / passes.length) * 100)}%) • ${passYds} YDS`
      : 'PASS: — (0 snaps charted)';
  const runStat =
    rushes.length > 0
      ? `RUN: ${rushes.length} CAR • ${rushYds} YDS (${(rushYds / rushes.length).toFixed(1)} YPC)`
      : 'RUN: — (0 carries charted)';
  ctx.fillText(`${passStat}     |     ${runStat}`, 26, 54);

  // 12-Zone 2D Pass Turf Grid
  const turfX = 28;
  const turfY = 84;
  const turfW = W - 56;
  const turfH = 336;
  const colW = turfW / 3;
  const rowH = turfH / 4;

  PASS_DEPTH_BANDS.forEach((band, rIdx) => {
    PASS_HORIZ_LANES.forEach((lane, cIdx) => {
      const zoneId = `${band.id}_${lane.id}`;
      const zEvents = passes.filter((e) => e.zone === zoneId);
      const att = zEvents.length;
      const cmp = zEvents.filter((e) => e.outcome === 'comp' || e.outcome === 'td').length;
      const yds = zEvents.reduce((s, e) => s + (e.outcome === 'comp' || e.outcome === 'td' ? Number(e.yards || 0) : 0), 0);
      const tds = zEvents.filter((e) => e.outcome === 'td').length;
      const ints = zEvents.filter((e) => e.outcome === 'int').length;

      const x = turfX + cIdx * colW;
      const y = turfY + rIdx * rowH;

      let fill = 'rgba(18, 42, 30, 0.72)';
      if (att > 0) {
        const pct = cmp / att;
        if (pct >= 0.65) fill = 'rgba(46, 174, 110, 0.44)';
        else if (pct >= 0.4) fill = 'rgba(252, 201, 52, 0.34)';
        else fill = 'rgba(235, 87, 87, 0.34)';
      }
      ctx.fillStyle = fill;
      ctx.fillRect(x + 2, y + 2, colW - 4, rowH - 4);
      ctx.strokeStyle = 'rgba(255,255,255,0.14)';
      ctx.lineWidth = 1.5;
      ctx.strokeRect(x + 2, y + 2, colW - 4, rowH - 4);

      ctx.font = '700 12px system-ui, sans-serif';
      ctx.fillStyle = '#9DB2C7';
      ctx.fillText(`${lane.label.toUpperCase()} • ${band.shortLabel}`, x + 12, y + 20);

      ctx.textAlign = 'center';
      if (att === 0) {
        ctx.font = '700 18px system-ui, sans-serif';
        ctx.fillStyle = 'rgba(255,255,255,0.28)';
        ctx.fillText('—', x + colW / 2, y + 52);
      } else {
        ctx.font = '900 22px system-ui, sans-serif';
        ctx.fillStyle = '#FFFFFF';
        ctx.fillText(`${cmp}/${att} (${Math.round((cmp / att) * 100)}%)`, x + colW / 2, y + 48);
        ctx.font = '700 14px system-ui, sans-serif';
        ctx.fillStyle = '#FCC934';
        const extras = [
          `${yds} yds`,
          tds > 0 ? `${tds} TD` : '',
          ints > 0 ? `${ints} INT` : '',
        ]
          .filter(Boolean)
          .join(' • ');
        ctx.fillText(extras, x + colW / 2, y + 70);
      }
      ctx.textAlign = 'left';
    });
  });

  // Line of Scrimmage highlight line above Behind-LOS row
  const losY = turfY + rowH * 3;
  ctx.strokeStyle = '#4FC3F7';
  ctx.lineWidth = 3;
  ctx.beginPath();
  ctx.moveTo(turfX, losY);
  ctx.lineTo(turfX + turfW, losY);
  ctx.stroke();

  // 7-Gap O-Line Run Heatmap Strip
  const runY = 438;
  ctx.font = '800 14px system-ui, sans-serif';
  ctx.fillStyle = '#FCC934';
  ctx.fillText('OFFENSIVE LINE 7-GAP RUN EFFICIENCY', turfX, runY);

  const gapW = turfW / RUN_GAPS.length;
  RUN_GAPS.forEach((gap, idx) => {
    const gx = turfX + idx * gapW;
    const gy = runY + 12;
    const gh = 92;
    const gEvents = rushes.filter((e) => e.gap === gap.id);
    const car = gEvents.length;
    const yds = gEvents.reduce((s, e) => s + Number(e.yards || 0), 0);
    const ypc = car > 0 ? yds / car : 0;

    let gFill = 'rgba(20, 30, 44, 0.92)';
    if (car > 0) {
      if (ypc >= 5.0) gFill = 'rgba(46, 174, 110, 0.45)';
      else if (ypc >= 3.2) gFill = 'rgba(252, 201, 52, 0.34)';
      else gFill = 'rgba(235, 87, 87, 0.34)';
    }
    ctx.fillStyle = gFill;
    ctx.fillRect(gx + 2, gy, gapW - 4, gh);
    ctx.strokeStyle = 'rgba(255,255,255,0.16)';
    ctx.strokeRect(gx + 2, gy, gapW - 4, gh);

    ctx.textAlign = 'center';
    ctx.font = '800 13px system-ui, sans-serif';
    ctx.fillStyle = '#E5EEF8';
    ctx.fillText(gap.label, gx + gapW / 2, gy + 22);

    if (car === 0) {
      ctx.font = '700 16px system-ui, sans-serif';
      ctx.fillStyle = 'rgba(255,255,255,0.28)';
      ctx.fillText('—', gx + gapW / 2, gy + 54);
    } else {
      ctx.font = '900 18px system-ui, sans-serif';
      ctx.fillStyle = '#FFFFFF';
      ctx.fillText(`${ypc.toFixed(1)} YPC`, gx + gapW / 2, gy + 50);
      ctx.font = '700 12px system-ui, sans-serif';
      ctx.fillStyle = '#FCC934';
      ctx.fillText(`${car} car • ${yds}y`, gx + gapW / 2, gy + 72);
    }
    ctx.textAlign = 'left';
  });
}

export function openNextGenSprayAndRunGapModal(game, openModal, callbacks = {}) {
  let activeSide = game?.possession === 'away' ? 'away' : 'home';
  let selectedPassOutcome = 'comp'; // 'comp' | 'inc' | 'td' | 'int'

  const renderModal = () => {
    const allEvents = loadNgsEvents();
    const sideEvents = allEvents.filter((e) => e.side === activeSide);
    const teamName = activeSide === 'away' ? game?.awayName || 'Away' : game?.homeName || 'Home';
    const teamHex = activeSide === 'away' ? game?.awayColor || '#C44D21' : game?.homeColor || '#1B5E3A';

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            <button type="button" class="${activeSide === 'away' ? 'primary-btn' : 'secondary-btn'}" data-w12-ngs-side="away">
              ${esc(game?.awayName || 'Away')} Offense
            </button>
            <button type="button" class="${activeSide === 'home' ? 'primary-btn' : 'secondary-btn'}" data-w12-ngs-side="home">
              ${esc(game?.homeName || 'Home')} Offense
            </button>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <button id="btn-w12-ngs-undo" type="button" class="secondary-btn">Undo Last</button>
            <button id="btn-w12-ngs-clear" type="button" class="secondary-btn">Clear Side</button>
            <button id="btn-w12-ngs-export" type="button" class="primary-btn">Export Chart .PNG</button>
          </div>
        </div>

        <canvas id="w12-ngs-canvas" width="900" height="558" style="width:100%;height:auto;border-radius:14px;border:1px solid rgba(255,255,255,0.14);background:#07111a;"></canvas>

        <!-- Quick Charting Controls -->
        <div style="background:rgba(15,23,34,0.9);border:1px solid rgba(255,255,255,0.09);border-radius:12px;padding:12px;display:flex;flex-direction:column;gap:10px;">
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
            <div style="display:flex;gap:6px;align-items:center;flex-wrap:wrap;">
              <span style="font-size:0.75rem;font-weight:800;color:#fcc934;text-transform:uppercase;">Pass Result:</span>
              <button type="button" class="${selectedPassOutcome === 'comp' ? 'primary-btn' : 'secondary-btn'}" data-w12-pass-res="comp">Complete</button>
              <button type="button" class="${selectedPassOutcome === 'inc' ? 'primary-btn' : 'secondary-btn'}" data-w12-pass-res="inc">Incomplete</button>
              <button type="button" class="${selectedPassOutcome === 'td' ? 'primary-btn' : 'secondary-btn'}" data-w12-pass-res="td">Pass TD</button>
              <button type="button" class="${selectedPassOutcome === 'int' ? 'primary-btn' : 'secondary-btn'}" data-w12-pass-res="int">INT</button>
            </div>
            <label style="display:flex;align-items:center;gap:6px;font-size:0.8rem;font-weight:700;">
              <span>Yards Gained:</span>
              <input id="inp-w12-ngs-yards" type="number" min="-25" max="99" value="8" style="width:74px;padding:6px 8px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
            </label>
          </div>

          <div style="font-size:0.74rem;font-weight:800;color:#93a5b8;text-transform:uppercase;">Tap Target Pass Zone (12 Zones):</div>
          <div style="display:grid;grid-template-columns:repeat(3,1fr);gap:6px;">
            ${PASS_DEPTH_BANDS.map((band) =>
              PASS_HORIZ_LANES.map(
                (lane) => `
                  <button type="button" class="secondary-btn" style="padding:7px 6px;font-size:0.76rem;" data-w12-log-zone="${band.id}_${lane.id}">
                    ${esc(lane.label)} &bull; ${esc(band.shortLabel)}
                  </button>
                `
              ).join('')
            ).join('')}
          </div>

          <div style="font-size:0.74rem;font-weight:800;color:#93a5b8;text-transform:uppercase;margin-top:4px;">Or Tap Offensive Line Run Gap (7 Gaps):</div>
          <div style="display:grid;grid-template-columns:repeat(7,minmax(0,1fr));gap:5px;">
            ${RUN_GAPS.map(
              (gap) => `
                <button type="button" class="secondary-btn" style="padding:7px 4px;font-size:0.73rem;" data-w12-log-gap="${gap.id}">
                  ${esc(gap.label)}
                </button>
              `
            ).join('')}
          </div>
        </div>
      </div>
    `;

    openModal('Next-Gen 2D Pass Spray & Run-Gap Heatmap', `${teamName} Tendency Chart`, html);

    const canvas = document.getElementById('w12-ngs-canvas');
    drawNgsChartCanvas(canvas, sideEvents, teamName, teamHex);

    document.querySelectorAll('[data-w12-ngs-side]').forEach((btn) => {
      btn.addEventListener('click', () => {
        activeSide = btn.getAttribute('data-w12-ngs-side') === 'away' ? 'away' : 'home';
        renderModal();
      });
    });

    document.querySelectorAll('[data-w12-pass-res]').forEach((btn) => {
      btn.addEventListener('click', () => {
        selectedPassOutcome = btn.getAttribute('data-w12-pass-res') || 'comp';
        renderModal();
      });
    });

    document.querySelectorAll('[data-w12-log-zone]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const zone = btn.getAttribute('data-w12-log-zone');
        const rawYds = Number(document.getElementById('inp-w12-ngs-yards')?.value || 0);
        const yds = selectedPassOutcome === 'inc' || selectedPassOutcome === 'int' ? 0 : rawYds;
        const next = [
          ...loadNgsEvents(),
          { id: Date.now(), side: activeSide, kind: 'pass', zone, outcome: selectedPassOutcome, yards: yds },
        ];
        saveNgsEvents(next);
        renderModal();
      });
    });

    document.querySelectorAll('[data-w12-log-gap]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const gap = btn.getAttribute('data-w12-log-gap');
        const yds = Number(document.getElementById('inp-w12-ngs-yards')?.value || 0);
        const next = [
          ...loadNgsEvents(),
          { id: Date.now(), side: activeSide, kind: 'run', gap, yards: yds },
        ];
        saveNgsEvents(next);
        renderModal();
      });
    });

    document.getElementById('btn-w12-ngs-undo')?.addEventListener('click', () => {
      const all = loadNgsEvents();
      for (let i = all.length - 1; i >= 0; i--) {
        if (all[i].side === activeSide) {
          all.splice(i, 1);
          break;
        }
      }
      saveNgsEvents(all);
      renderModal();
    });

    document.getElementById('btn-w12-ngs-clear')?.addEventListener('click', () => {
      const remaining = loadNgsEvents().filter((e) => e.side !== activeSide);
      saveNgsEvents(remaining);
      renderModal();
    });

    document.getElementById('btn-w12-ngs-export')?.addEventListener('click', () => {
      const c = document.getElementById('w12-ngs-canvas');
      if (!c) return;
      downloadCanvasPng(c, `SidelineFamily-NextGenChart-${teamName.replace(/\s+/g, '')}.png`, () => {
        if (typeof callbacks.onNotify === 'function') {
          callbacks.onNotify('Exported Next-Gen 2D Pass Spray & Run-Gap Heatmap PNG!');
        }
      });
    });
  };

  renderModal();
}

// ============================================================================
// 3. DIVISION-AWARE 4TH-DOWN DECISION BOT & LIVE WIN-PROBABILITY CURVE
// ============================================================================

function classifyLevelKickingProfile(levelId = '') {
  const id = String(levelId || '').toLowerCase();
  if (id.includes('flag')) {
    return {
      tierLabel: 'Flag Football (No Kicking / No Live Punt)',
      canKickFg: false,
      walkOffPuntYds: 0,
      maxRealisticFgDist: 0,
      avgNetPuntYds: 0,
    };
  }
  if (id === 'bayfl_8u' || id === 'bayfl_9u' || id === 'bayfl_10u' || id.includes('peewee') || id.includes('8u') || id.includes('10u')) {
    return {
      tierLabel: 'Youth / BAYFL 8U–10U (20-Yd Walk-Off Punt, Rare Live FG)',
      canKickFg: false,
      walkOffPuntYds: 20,
      maxRealisticFgDist: 0,
      avgNetPuntYds: 20,
    };
  }
  if (id.startsWith('bayfl_') || id.includes('youth') || id.includes('middle') || id.includes('12u') || id.includes('14u')) {
    return {
      tierLabel: 'Youth Senior / Middle School (Short FG Range, ~27y Net Punt)',
      canKickFg: true,
      walkOffPuntYds: 0,
      maxRealisticFgDist: 36,
      avgNetPuntYds: 27,
    };
  }
  if (id.includes('hs') || id.includes('nfhs') || id.includes('high') || id.includes('8man') || id.includes('6man')) {
    return {
      tierLabel: 'NFHS High School (~47y Max FG Range, ~33y Net Punt)',
      canKickFg: true,
      walkOffPuntYds: 0,
      maxRealisticFgDist: 47,
      avgNetPuntYds: 33,
    };
  }
  if (id.includes('college') || id.includes('ncaa') || id.includes('juco') || id.includes('naia')) {
    return {
      tierLabel: 'NCAA College (~53y Max FG Range, ~40y Net Punt)',
      canKickFg: true,
      walkOffPuntYds: 0,
      maxRealisticFgDist: 53,
      avgNetPuntYds: 40,
    };
  }
  return {
    tierLabel: 'Pro NFL / UFL (~60y Max FG Range, ~43y Net Punt)',
    canKickFg: true,
    walkOffPuntYds: 0,
    maxRealisticFgDist: 60,
    avgNetPuntYds: 43,
  };
}

function estimateWinProb(scoreDiff, secondsRemaining, hasBall, yardsFromOppGoal) {
  const totalRegSec = 2880;
  const timeFrac = clamp(secondsRemaining / totalRegSec, 0.02, 1.0);
  const fieldEp = hasBall
    ? 4.4 - (clamp(yardsFromOppGoal, 1, 99) / 100) * 5.6
    : -(4.4 - (clamp(100 - yardsFromOppGoal, 1, 99) / 100) * 5.6);
  const effectiveLead = scoreDiff + fieldEp * 0.65;
  const stdDev = Math.max(2.1, 13.4 * Math.sqrt(timeFrac));
  const z = effectiveLead / stdDev;
  const wp = 1 / (1 + Math.exp(-1.68 * z));
  return clamp(wp, 0.01, 0.99);
}

export function evaluateDivisionFourthDownDecision({
  levelId = 'pro_nfl',
  scoreDiff = 0,
  secondsRemaining = 1200,
  yardsToGo = 4,
  yardsFromOppGoal = 42,
  windFgDeltaYds = 0,
}) {
  const profile = classifyLevelKickingProfile(levelId);
  const ytg = clamp(Number(yardsToGo) || 1, 1, 40);
  const yfog = clamp(Number(yardsFromOppGoal) || 50, 1, 99);

  // Conversion probability tailored by yards-to-go
  let convProb = 0.5;
  if (ytg <= 1) convProb = 0.71;
  else if (ytg === 2) convProb = 0.62;
  else if (ytg === 3) convProb = 0.55;
  else if (ytg === 4) convProb = 0.49;
  else if (ytg <= 6) convProb = 0.41;
  else if (ytg <= 9) convProb = 0.31;
  else if (ytg <= 14) convProb = 0.2;
  else convProb = 0.11;

  const newSpotIfConvert = Math.max(1, yfog - ytg);
  const isTouchdownOnConvert = yfog <= ytg;
  const wpIfConvert = isTouchdownOnConvert
    ? estimateWinProb(scoreDiff + 7, Math.max(0, secondsRemaining - 6), false, 75)
    : estimateWinProb(scoreDiff, Math.max(0, secondsRemaining - 6), true, newSpotIfConvert);
  const wpIfFail = estimateWinProb(scoreDiff, Math.max(0, secondsRemaining - 6), false, 100 - yfog);
  const goWp = convProb * wpIfConvert + (1 - convProb) * wpIfFail;

  // Punt expected WP
  let puntWp = null;
  if (profile.avgNetPuntYds > 0) {
    const oppYardsToGoAfterPunt = clamp(100 - Math.max(20, yfog - profile.avgNetPuntYds), 20, 95);
    // Note: opponent now has ball at (100 - oppYardsToGoAfterPunt) from our end zone
    puntWp = estimateWinProb(scoreDiff, Math.max(0, secondsRemaining - 8), false, oppYardsToGoAfterPunt);
  }

  // Field goal expected WP
  const fgDistance = yfog + 17;
  const effectiveMaxFg = Math.max(0, profile.maxRealisticFgDist + Number(windFgDeltaYds || 0));
  let fgWp = null;
  let fgMakeProb = 0;
  if (profile.canKickFg && fgDistance <= effectiveMaxFg + 5) {
    const margin = effectiveMaxFg - fgDistance;
    fgMakeProb = clamp(0.58 + margin * 0.022, 0.08, 0.97);
    const wpMake = estimateWinProb(scoreDiff + 3, Math.max(0, secondsRemaining - 5), false, 75);
    const missSpotForOpp = Math.max(20, 100 - Math.min(99, yfog + 7));
    const wpMiss = estimateWinProb(scoreDiff, Math.max(0, secondsRemaining - 5), false, 100 - missSpotForOpp);
    fgWp = fgMakeProb * wpMake + (1 - fgMakeProb) * wpMiss;
  }

  const candidates = [{ action: 'GO FOR IT', wp: goWp, detail: `${Math.round(convProb * 100)}% est. conversion` }];
  if (fgWp !== null) {
    candidates.push({
      action: 'FIELD GOAL',
      wp: fgWp,
      detail: `${fgDistance}-yd FG (${Math.round(fgMakeProb * 100)}% est. make)`,
    });
  }
  if (puntWp !== null) {
    candidates.push({
      action: profile.walkOffPuntYds > 0 ? `WALK-OFF PUNT (+${profile.walkOffPuntYds}Y)` : 'PUNT',
      wp: puntWp,
      detail: `~${profile.avgNetPuntYds}-yd net field flip`,
    });
  }
  candidates.sort((a, b) => b.wp - a.wp);

  const bestAltWp = Math.max(fgWp ?? -1, puntWp ?? -1);
  let breakEvenPct = null;
  if (bestAltWp >= 0 && wpIfConvert > wpIfFail + 0.005) {
    breakEvenPct = clamp(((bestAltWp - wpIfFail) / (wpIfConvert - wpIfFail)) * 100, 1, 99);
  }

  return {
    profile,
    recommended: candidates[0],
    runnerUp: candidates[1] || null,
    candidates,
    convProbPct: Math.round(convProb * 100),
    fgDistance,
    fgMakeProbPct: Math.round(fgMakeProb * 100),
    breakEvenPct: breakEvenPct !== null ? Math.round(breakEvenPct) : null,
  };
}

function drawLiveWinProbChartCanvas(canvas, game) {
  if (!canvas) return;
  const ctx = canvas.getContext('2d');
  const W = canvas.width;
  const H = canvas.height;
  ctx.fillStyle = '#07111A';
  ctx.fillRect(0, 0, W, H);

  // Midline 50%
  const padL = 52;
  const padR = 22;
  const padT = 28;
  const padB = 32;
  const plotW = W - padL - padR;
  const plotH = H - padT - padB;

  ctx.strokeStyle = 'rgba(255,255,255,0.14)';
  ctx.setLineDash([5, 5]);
  ctx.beginPath();
  ctx.moveTo(padL, padT + plotH / 2);
  ctx.lineTo(padL + plotW, padT + plotH / 2);
  ctx.stroke();
  ctx.setLineDash([]);

  ctx.font = '700 11px system-ui, sans-serif';
  ctx.fillStyle = '#93A5B8';
  ctx.fillText(`100% ${game?.homeName || 'HOME'}`, 6, padT + 10);
  ctx.fillText('50%', 18, padT + plotH / 2 + 4);
  ctx.fillText(`100% ${game?.awayName || 'AWAY'}`, 6, padT + plotH);

  const plays = Array.isArray(game?.plays) ? game.plays : [];
  const points = [{ idx: 0, homeWp: 0.5, label: 'Kickoff (50.0%)' }];
  let runHome = 0;
  let runAway = 0;
  plays.forEach((pl, i) => {
    const pts = Number(pl?.points || 0);
    if (pts > 0) {
      if (pl.side === 'home') runHome += pts;
      else if (pl.side === 'away') runAway += pts;
    }
    const fracLeft = Math.max(0.05, 1 - (i + 1) / Math.max(plays.length + 4, 24));
    const wp = estimateWinProb(runHome - runAway, fracLeft * 2880, pl.side === 'home', 50);
    points.push({ idx: i + 1, homeWp: wp, label: pl.label || `Play ${i + 1}` });
  });

  const homeCol = /^#[0-9A-Fa-f]{6}$/.test(game?.homeColor || '') ? game.homeColor : '#50E39A';
  ctx.strokeStyle = homeCol;
  ctx.lineWidth = 3;
  ctx.beginPath();
  points.forEach((pt, i) => {
    const x = padL + (points.length === 1 ? 0 : (i / (points.length - 1)) * plotW);
    const y = padT + (1 - pt.homeWp) * plotH;
    if (i === 0) ctx.moveTo(x, y);
    else ctx.lineTo(x, y);
  });
  if (points.length === 1) {
    ctx.lineTo(padL + plotW, padT + plotH / 2);
  }
  ctx.stroke();

  const latest = points[points.length - 1];
  ctx.font = '800 13px system-ui, sans-serif';
  ctx.fillStyle = '#FCC934';
  ctx.textAlign = 'right';
  ctx.fillText(
    plays.length === 0
      ? '0 plays logged — neutral 50.0% baseline'
      : `Current ${game?.homeName || 'Home'} Win Prob: ${(latest.homeWp * 100).toFixed(1)}% (${plays.length} plays)`,
    W - 18,
    19
  );
  ctx.textAlign = 'left';
}

export function openDivisionFourthDownBotModal(game, openModal) {
  const lvl = getLevelById(game?.levelId || 'pro_nfl');
  const offIsHome = game?.possession !== 'away';
  const defaultScoreDiff = offIsHome
    ? Number(game?.homeScore || 0) - Number(game?.awayScore || 0)
    : Number(game?.awayScore || 0) - Number(game?.homeScore || 0);
  const rawBallOn = clamp(Number(game?.ballOn || 50), 1, 99);
  // Compute yards to opponent goal: ballOn in game is 1..99 from away->home or own side
  let stateYtg = clamp(Number(game?.toGo || 4), 1, 35);
  let stateYfog = clamp(100 - rawBallOn, 1, 99);
  let stateScoreDiff = defaultScoreDiff;
  let stateWindDelta = 0;

  const totalPeriods = Number(lvl?.periods || 4);
  const curPeriod = clamp(Number(game?.period || 1), 1, totalPeriods);
  const perSec = Number(lvl?.periodMinutes || 12) * 60;
  const remSec = Math.max(30, (totalPeriods - curPeriod) * perSec + Number(game?.clockSeconds ?? perSec));

  const renderModal = () => {
    const res = evaluateDivisionFourthDownDecision({
      levelId: game?.levelId || 'pro_nfl',
      scoreDiff: stateScoreDiff,
      secondsRemaining: remSec,
      yardsToGo: stateYtg,
      yardsFromOppGoal: stateYfog,
      windFgDeltaYds: stateWindDelta,
    });
    const offTeam = offIsHome ? game?.homeName || 'Home' : game?.awayName || 'Away';
    const edgePct = res.runnerUp ? ((res.recommended.wp - res.runnerUp.wp) * 100).toFixed(1) : '0.0';

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="background:linear-gradient(135deg,rgba(252,201,52,0.16),rgba(15,23,34,0.95));border:1px solid rgba(252,201,52,0.42);border-radius:14px;padding:14px;">
          <div style="font-size:0.73rem;font-weight:800;letter-spacing:0.1em;color:#fcc934;text-transform:uppercase;">
            ${esc(lvl?.name || 'Active Division')} &bull; ${esc(res.profile.tierLabel)}
          </div>
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;margin-top:8px;">
            <div>
              <div style="font-size:1.55rem;font-weight:900;color:#fff;letter-spacing:0.02em;">
                CALL: <span style="color:#50e39a;">${esc(res.recommended.action)}</span>
              </div>
              <div style="font-size:0.84rem;color:#c9d6e4;margin-top:2px;">
                ${esc(offTeam)} on 4th &amp; ${stateYtg} (${stateYfog} yds from end zone) &bull; +${edgePct}% WP edge${
                  res.breakEvenPct !== null ? ` &bull; Break-even conversion: <strong>${res.breakEvenPct}%</strong>` : ''
                }
              </div>
            </div>
            <div style="text-align:right;">
              <div style="font-size:1.7rem;font-weight:900;color:#fcc934;">${(res.recommended.wp * 100).toFixed(1)}%</div>
              <div style="font-size:0.72rem;color:#93a5b8;text-transform:uppercase;font-weight:800;">Expected Win Prob</div>
            </div>
          </div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(175px,1fr));gap:8px;">
          ${res.candidates
            .map(
              (c, idx) => `
              <div style="padding:11px 12px;border-radius:11px;background:rgba(15,23,34,0.9);border:1px solid ${
                idx === 0 ? '#50e39a' : 'rgba(255,255,255,0.1)'
              };">
                <div style="font-size:0.76rem;font-weight:800;color:${idx === 0 ? '#50e39a' : '#93a5b8'};">${esc(c.action)}</div>
                <div style="font-size:1.35rem;font-weight:900;color:#fff;margin:3px 0;">${(c.wp * 100).toFixed(1)}% WP</div>
                <div style="font-size:0.76rem;color:#b6c4d4;">${esc(c.detail)}</div>
              </div>
            `
            )
            .join('')}
        </div>

        <!-- Interactive Scenario Sliders -->
        <div style="background:rgba(15,23,34,0.88);border:1px solid rgba(255,255,255,0.09);border-radius:12px;padding:12px;display:grid;grid-template-columns:repeat(auto-fit,minmax(190px,1fr));gap:10px;">
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.78rem;font-weight:700;">
            <span>4th &amp; Yards To Go: <strong style="color:#fcc934;">${stateYtg} yds</strong></span>
            <input id="inp-w12-4d-ytg" type="range" min="1" max="25" value="${stateYtg}" />
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.78rem;font-weight:700;">
            <span>Yards to Opp End Zone: <strong style="color:#fcc934;">${stateYfog} yds</strong></span>
            <input id="inp-w12-4d-yfog" type="range" min="1" max="95" value="${stateYfog}" />
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.78rem;font-weight:700;">
            <span>Offense Score Margin: <strong style="color:#fcc934;">${stateScoreDiff >= 0 ? `+${stateScoreDiff}` : stateScoreDiff}</strong></span>
            <input id="inp-w12-4d-diff" type="range" min="-28" max="28" value="${clamp(stateScoreDiff, -28, 28)}" />
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.78rem;font-weight:700;">
            <span>Wind / Wet Turf FG Delta: <strong style="color:#fcc934;">${stateWindDelta >= 0 ? `+${stateWindDelta}` : stateWindDelta}y</strong></span>
            <input id="inp-w12-4d-wind" type="range" min="-15" max="10" value="${stateWindDelta}" />
          </label>
        </div>

        <!-- Live Play-by-Play Win Probability Curve -->
        <div style="background:rgba(15,23,34,0.88);border:1px solid rgba(255,255,255,0.09);border-radius:12px;padding:10px;">
          <div style="font-size:0.74rem;font-weight:800;letter-spacing:0.08em;color:#fcc934;text-transform:uppercase;margin-bottom:6px;">
            LIVE PLAY-BY-PLAY WIN-PROBABILITY CURVE
          </div>
          <canvas id="w12-wp-curve-canvas" width="840" height="220" style="width:100%;height:auto;border-radius:10px;"></canvas>
        </div>
      </div>
    `;

    openModal('Division-Aware 4th-Down Bot & Win-Prob', `${game?.awayName || 'Away'} vs ${game?.homeName || 'Home'}`, html);
    drawLiveWinProbChartCanvas(document.getElementById('w12-wp-curve-canvas'), game);

    document.getElementById('inp-w12-4d-ytg')?.addEventListener('change', (e) => {
      stateYtg = Number(e.target.value || 4);
      renderModal();
    });
    document.getElementById('inp-w12-4d-yfog')?.addEventListener('change', (e) => {
      stateYfog = Number(e.target.value || 42);
      renderModal();
    });
    document.getElementById('inp-w12-4d-diff')?.addEventListener('change', (e) => {
      stateScoreDiff = Number(e.target.value || 0);
      renderModal();
    });
    document.getElementById('inp-w12-4d-wind')?.addEventListener('change', (e) => {
      stateWindDelta = Number(e.target.value || 0);
      renderModal();
    });
  };

  renderModal();
}

// ============================================================================
// 4. INSTANT "WHAT'S THE RULING?" SITUATIONAL REFEREE CASEBOOK (19 DIVISIONS)
// ============================================================================

export const REFEREE_CASEBOOK_RULINGS = [
  {
    id: 'muffed_kick_oob',
    cat: 'kick',
    title: 'Free Kick / Kickoff Muffed & Goes Out of Bounds Inside the 5',
    spot: 'Out-of-bounds spot (not a 25/35/40-yd free-kick OOB foul because receiving team touched it first)',
    down: '1st & 10 Receiving Team at OOB spot',
    clock: 'Starts on Snap',
    youthBayfl: 'No live kickoffs in Flag / BAYFL 8U–9U (ball placed at standard start line); 10U+ follows NFHS OOB spot.',
    nfhs: 'Receiving team ball 1st & 10 at the inbounds spot where ball crossed sideline.',
    ncaa: 'Receiving team ball 1st & 10 at OOB spot (unless forward muff penalty applies).',
    nfl: 'Receiving team ball 1st & 10 at OOB spot.',
  },
  {
    id: 'fumble_fwd_opp_ez',
    cat: 'scoring',
    title: 'Offense Fumbles Forward Into Opponent End Zone & Out of Bounds',
    spot: '20-yard line (Touchback) in NFHS / NCAA / NFL',
    down: '1st & 10 Defense (Turnover — Touchback)',
    clock: 'Starts on Snap',
    youthBayfl: 'Flag: ball is dead at spot fumble hits turf (no fumble advance/touchback loss). BAYFL Tackle: NFHS Touchback to defense at 20.',
    nfhs: 'Touchback! Defense takes over 1st & 10 at its own 20-yard line.',
    ncaa: 'Touchback! Defense takes over 1st & 10 at its own 20-yard line.',
    nfl: 'Touchback! Defense takes over 1st & 10 at its own 20-yard line.',
  },
  {
    id: 'inadvertent_whistle_pass',
    cat: 'clock',
    title: 'Inadvertent Whistle Blown While Forward Pass Is in Flight',
    spot: 'Previous Spot (Replay the Down)',
    down: 'Replay Previous Down (pass is incomplete/nullified)',
    clock: 'Starts on Ready-for-Play signal (or Snap if stopped prior)',
    youthBayfl: 'Replay the down from previous spot; game clock corrected if stopped in final 2 minutes.',
    nfhs: 'Ball is dead immediately; mandatory replay of the down from previous spot.',
    ncaa: 'Down MUST be replayed from previous spot; accepted live-ball fouls still enforced.',
    nfl: 'Replay the down from previous spot.',
  },
  {
    id: 'def_foul_two_point_try',
    cat: 'scoring',
    title: 'Defensive Pass Interference or Holding on a Successful 2-Point Try',
    spot: 'Declined for 2 points (or enforced on succeeding kickoff in NCAA/NFL for personal fouls)',
    down: 'Try Good (2 pts) -> Kickoff',
    clock: 'Untimed Down',
    youthBayfl: 'Offense keeps the 1-pt or 2-pt conversion points; unsportsmanlike/personal fouls carry to next series.',
    nfhs: 'Offense accepts points and declines live-ball DPI/holding; dead-ball/personal fouls carry to kickoff.',
    ncaa: 'Points stand; personal fouls may be enforced on succeeding kickoff.',
    nfl: 'Points stand; defensive foul declined unless personal/unsportsmanlike carries to kickoff.',
  },
  {
    id: 'grounding_in_endzone',
    cat: 'pass',
    title: 'QB Commits Intentional Grounding From Inside Own End Zone',
    spot: 'Spot of Foul is in Offense End Zone -> Safety (2 Points Defense)',
    down: 'Safety (2 pts) + Free Kick',
    clock: 'Starts on Free-Kick Touch',
    youthBayfl: 'BAYFL Tackle: Safety (2 pts). Youth 5v5 Flag: Loss of down at previous spot unless QB snapped in end zone.',
    nfhs: 'Penalty enforced from spot of foul (in end zone) = Safety (2 pts for defense).',
    ncaa: 'Spot of foul in end zone = Safety (2 pts for defense).',
    nfl: 'Spot of foul in end zone = Safety (2 pts for defense).',
  },
  {
    id: 'simultaneous_catch',
    cat: 'pass',
    title: 'Simultaneous Catch by Offensive Receiver and Defensive Back',
    spot: 'Spot of Catch (Awarded to Offense!)',
    down: '1st & 10 Offense (or TD if in End Zone)',
    clock: 'Depends on inbounds/OOB result',
    youthBayfl: 'Tie goes to the offensive receiver once control and turf contact are established.',
    nfhs: 'Completed pass awarded to the passing team (offense) at the spot.',
    ncaa: 'Completed catch awarded to the offensive player.',
    nfl: 'Simultaneous control with feet/body part down goes to the offense.',
  },
  {
    id: 'dpi_enforcement',
    cat: 'pass',
    title: 'Defensive Pass Interference (DPI) — 15-Yard Cap vs Spot Foul',
    spot: 'Varies sharply by Division (15-yd penalty vs Spot Foul)!',
    down: 'Automatic 1st Down (NFHS now includes Auto 1st Down)',
    clock: 'Starts on Snap (or Ready perNFHS clock status)',
    youthBayfl: 'Youth Flag: 10 yds + Auto 1st Down. BAYFL Tackle: NFHS 15 yds from previous spot + Auto 1st Down.',
    nfhs: '15 yards from previous spot + Automatic 1st Down (half-the-distance inside 30; NOT a spot foul).',
    ncaa: 'Spot foul up to 15 yards max; over 15 yards is capped at 15 yards + Auto 1st Down (2-yd line on EZ foul inside 17).',
    nfl: 'Spot foul at exact spot of interference + Auto 1st Down (ball placed at 1-yd line if foul in end zone).',
  },
  {
    id: 'ten_second_runoff',
    cat: 'clock',
    title: '10-Second Clock Runoff Inside Final Minute of Half/Game',
    spot: 'Previous or Succeeding Spot per foul',
    down: 'Per foul enforcement',
    clock: '10-Sec Runoff in NCAA & NFL ONLY (No Runoff in NFHS / Youth!)',
    youthBayfl: 'NO 10-second runoff in BAYFL or Youth football; offended team may choose clock start on snap.',
    nfhs: 'NO 10-second runoff rule in NFHS High School; offended captain chooses Ready or Snap under Rule 3-4-7.',
    ncaa: 'Under 1:00 in 2Q/4Q with running clock, foul that stops clock triggers 10-sec runoff (avoidable via timeout).',
    nfl: 'Inside 2-Minute Warning (or final 1:00 depending on foul/injury), triggers 10-sec runoff unless timeout spent.',
  },
  {
    id: 'bayfl_walkoff_punt_flag_cap',
    cat: 'bayfl',
    title: 'BAYFL 20-Yard Walk-Off Punt & Flag 2-TD-Per-Half Player Cap',
    spot: '+20 yards advanced from Line of Scrimmage (no rush/return)',
    down: '1st & 10 Receiving Team',
    clock: 'Running / Ready per division clock rule',
    youthBayfl: 'BAYFL 8U–10U: Coach declares walk-off punt (+20 yds, max to opp 20). BAYFL Flag: Athlete capped at 2 offensive TDs per half.',
    nfhs: 'Live scrimmage punt required in standard NFHS 11-man; no individual player TD cap.',
    ncaa: 'Live scrimmage punt; no player TD cap.',
    nfl: 'Live scrimmage punt; no player TD cap.',
  },
  {
    id: 'bayfl_coach_on_field_blitz',
    cat: 'bayfl',
    title: 'BAYFL Coach-on-Field Freeze at Snap & No-A-Gap Blitz Restrictions',
    spot: '5-yd Procedure / Illegal Defense from Previous Spot',
    down: 'Replay Down (+5 yds)',
    clock: 'Ready-for-Play',
    youthBayfl: 'BAYFL Flag & 8U: 1 coach permitted on field pre-snap, must back up 5+ yds & freeze silent before cadence; A-gap nose/blitz limits enforced in youngest divisions.',
    nfhs: 'No coaches permitted inside 9-yard marks/field during live ball (15-yd sideline/unsportsmanlike).',
    ncaa: 'Coaches restricted to team box outside sideline.',
    nfl: 'Coaches strictly restricted to bench area.',
  },
  {
    id: 'batting_ball_in_endzone',
    cat: 'scoring',
    title: 'Defender Bats Loose Fumble Out of Own End Zone',
    spot: 'Basic Spot / Previous Spot Foul',
    down: 'Illegal Batting Foul (10 yards — or Safety if by offense in own EZ)',
    clock: 'Starts on Snap',
    youthBayfl: 'Illegal batting of a loose ball: 10-yard penalty.',
    nfhs: 'Illegal batting in any direction in end zone: 10 yards + loss of down (if offense) or enforced from basic spot.',
    ncaa: 'Illegal batting in end zone: 10-yard penalty (Safety if offense bats ball in own end zone).',
    nfl: 'Illegal bat in end zone by defense = foul enforced from spot/previous spot (half distance / 1st down).',
  },
  {
    id: 'pylon_touch_ball',
    cat: 'scoring',
    title: 'Runner Extends Football Over/Touching Orange Goal-Line Pylon',
    spot: 'Goal Line (Pylon sits on Goal Line Out-of-Bounds Intersection)',
    down: 'TOUCHDOWN (6 Points) if ball breaks goal-line plane inside or over pylon!',
    clock: 'Stopped for Try',
    youthBayfl: 'Touchdown if runner has possession and ball touches or passes inside/over pylon before runner steps OOB.',
    nfhs: 'Touchdown if ball breaks plane inside pylon (note: touching pylon alone while ball is outside sideline plane is OOB short in NFHS).',
    ncaa: 'Pylon is out of bounds behind goal line; ball touching pylon with possession = Touchdown.',
    nfl: 'Ball touching or passing over pylon in runner control before runner touches OOB = Touchdown.',
  },
  {
    id: 'backward_vs_forward_pass',
    cat: 'pass',
    title: 'QB Arm Hit — Empty-Hand Forward Motion vs Backward Lateral',
    spot: 'Incomplete Pass (Previous Spot) vs Live Fumble/Backward Pass',
    down: 'Next Down if Forward; Live Ball Recoverable by Either Team if Backward',
    clock: 'Stops on Incomplete Forward Pass; Runs on Live Backward Pass',
    youthBayfl: 'Flag: fumbles/dropped backward passes are blown dead at ground contact spot (no defensive scoop-and-score).',
    nfhs: 'Hand moving forward with ball control = Incomplete Forward Pass; knocked loose before forward motion = Fumble.',
    ncaa: 'Forward hand motion with control = Incomplete Pass (reviewable where replay used); backward pass is live.',
    nfl: 'Hand moving forward with control = Incomplete Pass; loss of control prior to forward motion = Live Fumble.',
  },
  {
    id: 'ineligible_downfield',
    cat: 'pass',
    title: 'Offensive Lineman Downfield on Screen Pass Caught Behind LOS',
    spot: 'Legal in NCAA/NFL if caught behind LOS; check NFHS 2-yd buffer',
    down: 'No Foul if Forward Pass Crosses NOT Beyond Neutral Zone!',
    clock: 'Normal Play Clock',
    youthBayfl: 'Screen passes caught behind the Line of Scrimmage do NOT trigger ineligible-downfield fouls.',
    nfhs: 'Ineligible-downfield rule applies ONLY to legal forward passes that cross BEYOND the neutral zone!',
    ncaa: 'No foul if forward pass does not cross neutral zone (linemen may release downfield on behind-LOS screens).',
    nfl: 'Ineligible downfield (>1 yd) applies only when forward pass crosses beyond the line of scrimmage.',
  },
  {
    id: 'fair_catch_free_kick',
    cat: 'kick',
    title: 'Fair Catch Signal on Kickoff / Free Kick vs Pop-Up Onside Kick',
    spot: '25-yd line (NCAA) / Spot of Catch (NFHS/NFL) — Kick-Catch Interference if driven into ground',
    down: '1st & 10 Receiving Team',
    clock: 'Untimed Free-Kick FG option exists in NFHS & NFL!',
    youthBayfl: 'Fair catch spotted where caught (or division touchback line); pop-up kicks directly into turf cannot be fair-caught after bounce.',
    nfhs: 'Valid fair catch spotted at catch; NFHS also allows a Free-Kick Field Goal attempt after any fair catch!',
    ncaa: 'Fair catch on kickoff inside the 25 = Touchback to the 25-yard line! Once ball hits ground first, fair catch protection ends.',
    nfl: 'Fair catch at catch spot (Dynamic Kickoff rules apply inside landing zone); Free-Kick FG permitted after fair catch.',
  },
  {
    id: 'def_sub_matchup_clock',
    cat: 'clock',
    title: 'Offense Substitutes Late in Hurry-Up — Must Referee Hold Snap?',
    spot: 'Line of Scrimmage (Umpire stands over ball ~3 seconds)',
    down: 'Delay of Game on Offense if Play Clock Expires During Late Sub!',
    clock: 'Play Clock Continues Running',
    youthBayfl: 'Referee gives defense reasonable opportunity to match substitutions when offense subs.',
    nfhs: 'Defense gets prompt opportunity to react, though formal Umpire mechanics are sharpest in NCAA/NFL.',
    ncaa: 'Umpire stands over ball until defense has 3 seconds to match subs; if play clock expires due to late offense sub, Delay of Game on offense.',
    nfl: 'Umpire holds snap so defense can match offensive substitutions.',
  },
  {
    id: 'targeting_ejection',
    cat: 'bayfl',
    title: 'Helmet-to-Helmet / Targeting / Spearing Disqualification',
    spot: '15 Yards + Automatic 1st Down (if by Defense)',
    down: '1st & 10 (or Loss of 15 yds)',
    clock: 'Starts on Ready after Injury/Admin Timeout',
    youthBayfl: 'Zero tolerance head/neck contact: 15 yards + mandatory safety check / removal if concussion symptoms.',
    nfhs: 'Targeting / Spearing = 15 yards; flagrant foul requires immediate game ejection.',
    ncaa: 'Targeting = 15 yards + disqualification (for remainder of game, or 1st half of next game if in 2nd half/OT).',
    nfl: 'Impermissible Use of Helmet = 15 yards + automatic 1st down; ejection if flagrant.',
  },
  {
    id: 'overtime_possession_matrix',
    cat: 'ot',
    title: 'Overtime Possession, Start Yard Line & Mandatory 2-Point Try Rules',
    spot: 'Youth/NFHS: 10-yd line | NCAA: 25-yd line (2-pt shootout 3OT+) | NFL: Coin-Toss Kickoff',
    down: 'Alternating Possessions',
    clock: 'Untimed Series (Youth/NFHS/NCAA) vs Timed Period (NFL)',
    youthBayfl: 'Regular season games may end in tie or 10-yd Kansas Plan tiebreaker per BAYFL playoff bracket rules.',
    nfhs: 'Kansas Plan: Each team gets 1st & Goal at the 10-yard line (4 downs to score; no 1st downs possible except penalty).',
    ncaa: 'Start at 25-yd line. 1OT: normal PAT. 2OT: MUST go for 2 after TD. 3OT+: alternating 1-play 2-point conversion shootout!',
    nfl: 'Timed OT period starting with kickoff. Regular season & Playoffs: both teams guaranteed a possession even if 1st team scores a TD (except defensive score/safety).',
  },
];

export function openRefereeCasebookModal(game, openModal) {
  let activeCat = 'all';
  let queryText = '';

  const levelId = String(game?.levelId || 'youth_flag').toLowerCase();
  const activeCodeColumn = levelId.startsWith('bayfl_') || levelId.includes('flag') || levelId.includes('youth') || levelId.includes('peewee') || levelId.includes('middle')
    ? 'youthBayfl'
    : levelId.includes('hs') || levelId.includes('nfhs') || levelId.includes('8man') || levelId.includes('6man')
      ? 'nfhs'
      : levelId.includes('college') || levelId.includes('ncaa') || levelId.includes('juco') || levelId.includes('naia')
        ? 'ncaa'
        : 'nfl';

  const cats = [
    { id: 'all', label: `All (${REFEREE_CASEBOOK_RULINGS.length})` },
    { id: 'kick', label: 'Kick & Punt' },
    { id: 'scoring', label: 'Scoring & Try' },
    { id: 'pass', label: 'Pass & Catch' },
    { id: 'clock', label: 'Clock & Whistle' },
    { id: 'bayfl', label: 'BAYFL & Youth' },
    { id: 'ot', label: 'Overtime' },
  ];

  const renderModal = () => {
    const q = queryText.trim().toLowerCase();
    const filtered = REFEREE_CASEBOOK_RULINGS.filter((r) => {
      if (activeCat !== 'all' && r.cat !== activeCat) return false;
      if (!q) return true;
      return (
        r.title.toLowerCase().includes(q) ||
        r.spot.toLowerCase().includes(q) ||
        r.youthBayfl.toLowerCase().includes(q) ||
        r.nfhs.toLowerCase().includes(q) ||
        r.ncaa.toLowerCase().includes(q) ||
        r.nfl.toLowerCase().includes(q)
      );
    });

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:10px;">
        <input id="inp-w12-case-search" type="search" value="${esc(queryText)}" placeholder="Search sideline situation (e.g. pylon, fumble end zone, muffed kickoff, 10-sec runoff, DPI, walk-off punt)..." style="width:100%;padding:10px 12px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />

        <div style="display:flex;gap:6px;flex-wrap:wrap;">
          ${cats
            .map(
              (c) => `
                <button type="button" class="${activeCat === c.id ? 'primary-btn' : 'secondary-btn'}" style="padding:5px 10px;font-size:0.77rem;" data-w12-case-cat="${c.id}">
                  ${esc(c.label)}
                </button>
              `
            )
            .join('')}
        </div>

        <div style="display:flex;flex-direction:column;gap:10px;max-height:50vh;overflow-y:auto;padding-right:4px;">
          ${
            filtered.length === 0
              ? `<div style="padding:18px;text-align:center;color:var(--text-muted);">No matching casebook rulings found.</div>`
              : filtered
                  .map(
                    (r) => `
                    <div style="background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.11);border-radius:12px;padding:12px;">
                      <div style="font-size:0.95rem;font-weight:800;color:#fff;margin-bottom:6px;">${esc(r.title)}</div>
                      <div style="display:flex;flex-wrap:wrap;gap:6px;margin-bottom:10px;">
                        <span style="font-size:0.73rem;font-weight:800;padding:3px 8px;border-radius:6px;background:rgba(252,201,52,0.16);color:#fcc934;">SPOT: ${esc(r.spot)}</span>
                        <span style="font-size:0.73rem;font-weight:800;padding:3px 8px;border-radius:6px;background:rgba(80,227,154,0.15);color:#50e39a;">DOWN: ${esc(r.down)}</span>
                        <span style="font-size:0.73rem;font-weight:800;padding:3px 8px;border-radius:6px;background:rgba(79,195,247,0.16);color:#4fc3f7;">CLOCK: ${esc(r.clock)}</span>
                      </div>
                      <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(200px,1fr));gap:7px;font-size:0.78rem;">
                        ${[
                          ['youthBayfl', 'BAYFL / Youth'],
                          ['nfhs', 'NFHS High School'],
                          ['ncaa', 'NCAA College'],
                          ['nfl', 'Pro (NFL)'],
                        ]
                          .map(
                            ([colKey, colTitle]) => `
                              <div style="padding:8px 9px;border-radius:8px;background:${
                                activeCodeColumn === colKey ? 'rgba(252,201,52,0.12)' : 'rgba(255,255,255,0.03)'
                              };border:1px solid ${
                                activeCodeColumn === colKey ? 'rgba(252,201,52,0.5)' : 'rgba(255,255,255,0.07)'
                              };">
                                <div style="font-size:0.7rem;font-weight:800;color:${
                                  activeCodeColumn === colKey ? '#fcc934' : '#93a5b8'
                                };text-transform:uppercase;margin-bottom:3px;">
                                  ${esc(colTitle)}${activeCodeColumn === colKey ? ' ★ ACTIVE' : ''}
                                </div>
                                <div style="color:#dce6f2;line-height:1.36;">${esc(r[colKey])}</div>
                              </div>
                            `
                          )
                          .join('')}
                      </div>
                    </div>
                  `
                  )
                  .join('')
          }
        </div>
      </div>
    `;

    openModal("What's the Ruling? Situational Casebook", '19-Division Side-by-Side Referee Dispute Solver', html);

    const searchEl = document.getElementById('inp-w12-case-search');
    searchEl?.addEventListener('input', () => {
      queryText = searchEl.value;
      renderModal();
      const nextEl = document.getElementById('inp-w12-case-search');
      if (nextEl) {
        nextEl.focus();
        nextEl.setSelectionRange(queryText.length, queryText.length);
      }
    });

    document.querySelectorAll('[data-w12-case-cat]').forEach((btn) => {
      btn.addEventListener('click', () => {
        activeCat = btn.getAttribute('data-w12-case-cat') || 'all';
        renderModal();
      });
    });
  };

  renderModal();
}

// ============================================================================
// 5. SATURDAY JAMBOREE / 7-ON-7 / FLAG TOURNAMENT DIRECTOR + LIVE CLOUD QR
// ============================================================================

function generateRandomCode(len = 6) {
  const alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  let s = '';
  for (let i = 0; i < len; i++) {
    s += alphabet[Math.floor(Math.random() * alphabet.length)];
  }
  return s;
}

function loadLocalTournamentState() {
  try {
    const raw = localStorage.getItem(TOURNEY_STORAGE_KEY);
    if (raw) {
      const p = JSON.parse(raw);
      if (p && typeof p === 'object') return p;
    }
  } catch {
    // ignore
  }
  return {
    code: generateRandomCode(6),
    writeToken: `td_${generateRandomCode(14)}`,
    title: '',
    venue: '',
    divisionLabel: '',
    fieldCount: 2,
    teams: [],
    poolGames: [],
    bracketGames: [],
    lastPublishedUrl: '',
  };
}

function saveLocalTournamentState(st) {
  try {
    localStorage.setItem(TOURNEY_STORAGE_KEY, JSON.stringify(st));
  } catch {
    // ignore
  }
}

export function computeTournamentStandings(teams, poolGames) {
  const table = new Map();
  (teams || []).forEach((t) => {
    table.set(t, { team: t, w: 0, l: 0, t: 0, pf: 0, pa: 0, diff: 0, gp: 0 });
  });

  for (const g of poolGames || []) {
    if (g.awayScore === null || g.awayScore === undefined || g.awayScore === '') continue;
    if (g.homeScore === null || g.homeScore === undefined || g.homeScore === '') continue;
    const as = Number(g.awayScore);
    const hs = Number(g.homeScore);
    if (!Number.isFinite(as) || !Number.isFinite(hs)) continue;
    if (!table.has(g.away)) table.set(g.away, { team: g.away, w: 0, l: 0, t: 0, pf: 0, pa: 0, diff: 0, gp: 0 });
    if (!table.has(g.home)) table.set(g.home, { team: g.home, w: 0, l: 0, t: 0, pf: 0, pa: 0, diff: 0, gp: 0 });

    const aRow = table.get(g.away);
    const hRow = table.get(g.home);
    aRow.gp += 1;
    hRow.gp += 1;
    aRow.pf += as;
    aRow.pa += hs;
    aRow.diff = aRow.pf - aRow.pa;
    hRow.pf += hs;
    hRow.pa += as;
    hRow.diff = hRow.pf - hRow.pa;

    if (as > hs) {
      aRow.w += 1;
      hRow.l += 1;
    } else if (hs > as) {
      hRow.w += 1;
      aRow.l += 1;
    } else {
      aRow.t += 1;
      hRow.t += 1;
    }
  }

  return [...table.values()].sort((a, b) => {
    const ptsA = a.w * 2 + a.t;
    const ptsB = b.w * 2 + b.t;
    if (ptsB !== ptsA) return ptsB - ptsA;
    if (b.diff !== a.diff) return b.diff - a.diff;
    if (b.pf !== a.pf) return b.pf - a.pf;
    return a.team.localeCompare(b.team);
  });
}

function buildMultiFieldPoolSchedule(teams, fieldCount = 2) {
  const clean = (teams || []).filter(Boolean);
  if (clean.length < 2) return [];
  const games = [];
  const fields = Math.max(1, Math.min(8, Number(fieldCount) || 2));

  // Pair each team for 2 pool games (or full round-robin when <=4 teams)
  const pairs = [];
  if (clean.length <= 4) {
    for (let i = 0; i < clean.length; i++) {
      for (let j = i + 1; j < clean.length; j++) {
        pairs.push([clean[i], clean[j]]);
      }
    }
  } else {
    for (let i = 0; i < clean.length; i++) {
      pairs.push([clean[i], clean[(i + 1) % clean.length]]);
    }
    for (let i = 0; i < Math.floor(clean.length / 2); i++) {
      pairs.push([clean[i], clean[(i + 2) % clean.length]]);
    }
  }

  pairs.forEach(([away, home], idx) => {
    const slotIdx = Math.floor(idx / fields);
    const fieldNum = (idx % fields) + 1;
    const startMinutes = 9 * 60 + slotIdx * 45;
    const hr24 = Math.floor(startMinutes / 60);
    const mins = String(startMinutes % 60).padStart(2, '0');
    const ampm = hr24 >= 12 ? 'PM' : 'AM';
    const hr12 = ((hr24 + 11) % 12) + 1;
    games.push({
      id: `pool_${idx + 1}`,
      round: `Pool Slot ${slotIdx + 1}`,
      field: `Field ${fieldNum}`,
      kickoff: `${hr12}:${mins} ${ampm}`,
      away,
      home,
      awayScore: null,
      homeScore: null,
      status: 'Scheduled',
    });
  });

  return games;
}

function buildSeededEliminationBracket(standings, fieldCount = 2) {
  const seeds = standings.map((r) => r.team);
  if (seeds.length < 2) return [];
  const fields = Math.max(1, Math.min(8, Number(fieldCount) || 2));
  if (seeds.length >= 4) {
    return [
      {
        id: 'semi_1',
        round: 'Semifinal #1 (#1 vs #4)',
        field: 'Field 1',
        kickoff: '1:00 PM',
        away: `#4 ${seeds[3]}`,
        home: `#1 ${seeds[0]}`,
        awayScore: null,
        homeScore: null,
        status: 'Bracket',
      },
      {
        id: 'semi_2',
        round: 'Semifinal #2 (#2 vs #3)',
        field: `Field ${Math.min(2, fields)}`,
        kickoff: '1:00 PM',
        away: `#3 ${seeds[2]}`,
        home: `#2 ${seeds[1]}`,
        awayScore: null,
        homeScore: null,
        status: 'Bracket',
      },
      {
        id: 'champ_1',
        round: 'Championship Final',
        field: 'Field 1',
        kickoff: '2:00 PM',
        away: 'Winner SF #2',
        home: 'Winner SF #1',
        awayScore: null,
        homeScore: null,
        status: 'Championship',
      },
    ];
  }
  return [
    {
      id: 'champ_1',
      round: 'Championship Final (#1 vs #2)',
      field: 'Field 1',
      kickoff: '1:00 PM',
      away: `#2 ${seeds[1]}`,
      home: `#1 ${seeds[0]}`,
      awayScore: null,
      homeScore: null,
      status: 'Championship',
    },
  ];
}

export function openTournamentDirectorModal(game, openModal, callbacks = {}) {
  let st = loadLocalTournamentState();
  let activeTab = 'director'; // 'director' | 'qr' | 'lookup'
  let fetchedViewerTourney = null;
  let lookupCodeInput = '';

  const renderModal = () => {
    const standings = computeTournamentStandings(st.teams, st.poolGames);
    const shareUrl = `${window.location.origin}/?tourney=${encodeURIComponent(st.code)}`;

    const renderGameRow = (g, listType, idx) => `
      <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;padding:9px 10px;border-radius:10px;background:rgba(255,255,255,0.04);border:1px solid rgba(255,255,255,0.08);">
        <div style="min-width:150px;">
          <div style="font-size:0.71rem;font-weight:800;color:#fcc934;text-transform:uppercase;">${esc(g.field)} &bull; ${esc(g.kickoff || 'TBD')} &bull; ${esc(g.round)}</div>
          <div style="font-size:0.86rem;font-weight:800;color:#fff;margin-top:2px;">${esc(g.away)} vs ${esc(g.home)}</div>
        </div>
        <div style="display:flex;align-items:center;gap:6px;">
          <input type="number" min="0" max="200" placeholder="—" value="${g.awayScore ?? ''}" data-w12-tscore="${listType}:${idx}:away" aria-label="${esc(g.away)} score" style="width:56px;padding:5px 6px;border-radius:7px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);text-align:center;font-weight:800;" />
          <span style="color:#93a5b8;font-weight:800;">-</span>
          <input type="number" min="0" max="200" placeholder="—" value="${g.homeScore ?? ''}" data-w12-tscore="${listType}:${idx}:home" aria-label="${esc(g.home)} score" style="width:56px;padding:5px 6px;border-radius:7px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);text-align:center;font-weight:800;" />
          <button type="button" class="secondary-btn" style="padding:5px 8px;font-size:0.73rem;" data-w12-load-board="${listType}:${idx}" title="Load onto live Scoreboard">Score Live</button>
        </div>
      </div>
    `;

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <button type="button" class="${activeTab === 'director' ? 'primary-btn' : 'secondary-btn'}" data-w12-ttab="director">Director &amp; Standings</button>
            <button type="button" class="${activeTab === 'qr' ? 'primary-btn' : 'secondary-btn'}" data-w12-ttab="qr">Live QR Complex Board (${esc(st.code)})</button>
            <button type="button" class="${activeTab === 'lookup' ? 'primary-btn' : 'secondary-btn'}" data-w12-ttab="lookup">View Shared Code</button>
          </div>
          <button id="btn-w12-tourney-publish" type="button" class="primary-btn">Publish Live QR Update</button>
        </div>

        ${
          activeTab === 'director'
            ? `
          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(190px,1fr));gap:8px;background:rgba(15,23,34,0.9);border:1px solid rgba(255,255,255,0.09);border-radius:12px;padding:12px;">
            <input id="inp-w12-t-title" type="text" maxlength="70" value="${esc(st.title)}" placeholder="Event Name (e.g. Saturday 7v7 Jamboree)" style="padding:8px 10px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
            <input id="inp-w12-t-venue" type="text" maxlength="60" value="${esc(st.venue)}" placeholder="Complex / Park Name" style="padding:8px 10px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
            <label style="display:flex;align-items:center;gap:8px;font-size:0.8rem;font-weight:700;">
              <span>Fields:</span>
              <select id="sel-w12-t-fields" style="flex:1;padding:8px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.16);">
                ${[1, 2, 3, 4, 6, 8]
                  .map((n) => `<option value="${n}" ${Number(st.fieldCount) === n ? 'selected' : ''}>${n} Field${n > 1 ? 's' : ''}</option>`)
                  .join('')}
              </select>
            </label>
          </div>

          <!-- Team Registration (Starts 100% Empty) -->
          <div style="background:rgba(15,23,34,0.9);border:1px solid rgba(255,255,255,0.09);border-radius:12px;padding:12px;">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:8px;">
              <span style="font-size:0.75rem;font-weight:800;color:#fcc934;text-transform:uppercase;">REGISTERED TEAMS (${st.teams.length}/16)</span>
              <div style="display:flex;gap:6px;flex-wrap:wrap;">
                <button id="btn-w12-t-gen-pool" type="button" class="primary-btn" style="padding:5px 10px;font-size:0.76rem;">Generate Multi-Field Pool Play</button>
                <button id="btn-w12-t-gen-bracket" type="button" class="secondary-btn" style="padding:5px 10px;font-size:0.76rem;">Seed Elimination Bracket</button>
                <button id="btn-w12-t-reset" type="button" class="secondary-btn" style="padding:5px 10px;font-size:0.76rem;">Reset Event</button>
              </div>
            </div>
            <div style="display:flex;gap:8px;margin-bottom:8px;">
              <input id="inp-w12-t-addteam" type="text" maxlength="44" placeholder="Add real team name (or comma-separated list)..." style="flex:1;padding:8px 10px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
              <button id="btn-w12-t-addteam" type="button" class="primary-btn">+ Add Team</button>
            </div>
            ${
              st.teams.length === 0
                ? `<div style="font-size:0.8rem;color:var(--text-muted);">No teams entered yet — starts 100% blank with zero artificial teams or scores.</div>`
                : `<div style="display:flex;flex-wrap:wrap;gap:6px;">
                    ${st.teams
                      .map(
                        (t, idx) => `
                          <span style="display:inline-flex;align-items:center;gap:6px;padding:4px 9px;border-radius:999px;background:rgba(255,255,255,0.07);font-size:0.78rem;font-weight:700;">
                            ${esc(t)}
                            <button type="button" data-w12-rm-team="${idx}" style="background:none;border:none;color:#ff7b7b;cursor:pointer;font-weight:900;" aria-label="Remove ${esc(t)}">&times;</button>
                          </span>
                        `
                      )
                      .join('')}
                  </div>`
            }
          </div>

          <!-- Live Pool Standings Table -->
          ${
            standings.length > 0
              ? `
            <div style="background:rgba(15,23,34,0.9);border:1px solid rgba(255,255,255,0.09);border-radius:12px;padding:12px;overflow-x:auto;">
              <div style="font-size:0.75rem;font-weight:800;color:#50e39a;text-transform:uppercase;margin-bottom:6px;">LIVE POOL STANDINGS (COMPUTED FROM COMPLETED SCORES)</div>
              <table style="width:100%;border-collapse:collapse;font-size:0.8rem;">
                <thead>
                  <tr style="color:#93a5b8;text-align:left;border-bottom:1px solid rgba(255,255,255,0.1);">
                    <th style="padding:5px;">Seed</th>
                    <th style="padding:5px;">Team</th>
                    <th style="padding:5px;">W-L-T</th>
                    <th style="padding:5px;">PF</th>
                    <th style="padding:5px;">PA</th>
                    <th style="padding:5px;">Diff</th>
                  </tr>
                </thead>
                <tbody>
                  ${standings
                    .map(
                      (r, i) => `
                        <tr style="border-bottom:1px solid rgba(255,255,255,0.05);">
                          <td style="padding:5px;font-weight:800;color:#fcc934;">#${i + 1}</td>
                          <td style="padding:5px;font-weight:800;color:#fff;">${esc(r.team)}</td>
                          <td style="padding:5px;font-family:monospace;">${r.gp === 0 ? '—' : `${r.w}-${r.l}-${r.t}`}</td>
                          <td style="padding:5px;">${r.gp === 0 ? '—' : r.pf}</td>
                          <td style="padding:5px;">${r.gp === 0 ? '—' : r.pa}</td>
                          <td style="padding:5px;color:${r.diff > 0 ? '#50e39a' : r.diff < 0 ? '#ff7b7b' : '#b6c4d4'};">${
                            r.gp === 0 ? '—' : r.diff > 0 ? `+${r.diff}` : r.diff
                          }</td>
                        </tr>
                      `
                    )
                    .join('')}
                </tbody>
              </table>
            </div>
          `
              : ''
          }

          ${
            st.poolGames.length > 0
              ? `<div style="display:flex;flex-direction:column;gap:6px;">
                  <div style="font-size:0.75rem;font-weight:800;color:#fcc934;text-transform:uppercase;">MULTI-FIELD POOL SCHEDULE (${st.poolGames.length} GAMES)</div>
                  ${st.poolGames.map((g, idx) => renderGameRow(g, 'pool', idx)).join('')}
                </div>`
              : ''
          }

          ${
            st.bracketGames.length > 0
              ? `<div style="display:flex;flex-direction:column;gap:6px;">
                  <div style="font-size:0.75rem;font-weight:800;color:#4fc3f7;text-transform:uppercase;">SEEDED ELIMINATION BRACKET</div>
                  ${st.bracketGames.map((g, idx) => renderGameRow(g, 'bracket', idx)).join('')}
                </div>`
              : ''
          }
        `
            : activeTab === 'qr'
              ? `
          <div style="background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.12);border-radius:14px;padding:16px;display:flex;flex-direction:column;align-items:center;text-align:center;gap:10px;">
            <div style="font-size:0.76rem;font-weight:800;letter-spacing:0.1em;color:#fcc934;text-transform:uppercase;">COMPLEX FAMILY QR SCOREBOARD</div>
            <div style="background:#fff;padding:12px;border-radius:12px;width:196px;height:196px;display:flex;align-items:center;justify-content:center;">
              ${renderQrSvgMarkup(shareUrl, 172)}
            </div>
            <div style="font-size:1.25rem;font-weight:900;letter-spacing:0.12em;color:#fff;">CODE: ${esc(st.code)}</div>
            <div style="font-size:0.8rem;color:#b6c4d4;word-break:break-all;">${esc(shareUrl)}</div>
            <div style="display:flex;gap:8px;flex-wrap:wrap;justify-content:center;">
              <button id="btn-w12-copy-turl" type="button" class="primary-btn">Copy Live Complex Link</button>
              <button id="btn-w12-new-tcode" type="button" class="secondary-btn">Generate Fresh Code</button>
            </div>
          </div>
        `
              : `
          <div style="background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.12);border-radius:14px;padding:14px;display:flex;flex-direction:column;gap:10px;">
            <div style="display:flex;gap:8px;">
              <input id="inp-w12-lookup-code" type="text" maxlength="10" value="${esc(lookupCodeInput)}" placeholder="Enter 6-character Tournament Code..." style="flex:1;padding:9px 12px;border-radius:9px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);text-transform:uppercase;" />
              <button id="btn-w12-lookup-fetch" type="button" class="primary-btn">Load Live Board</button>
            </div>
            ${
              fetchedViewerTourney
                ? renderReadOnlyTournamentHtml(fetchedViewerTourney)
                : `<div style="font-size:0.82rem;color:var(--text-muted);">Enter any published tournament code to check live field assignments, standings, and bracket scores.</div>`
            }
          </div>
        `
        }
      </div>
    `;

    openModal('Tournament & Jamboree Director', st.title || 'Multi-Field Pool Play, Bracket & Family QR Hub', html);

    const syncInputsToState = () => {
      const titleEl = document.getElementById('inp-w12-t-title');
      const venueEl = document.getElementById('inp-w12-t-venue');
      const fieldsEl = document.getElementById('sel-w12-t-fields');
      if (titleEl) st.title = titleEl.value.trim();
      if (venueEl) st.venue = venueEl.value.trim();
      if (fieldsEl) st.fieldCount = Number(fieldsEl.value || 2);
      st.divisionLabel = getLevelById(game?.levelId)?.name || '';
      saveLocalTournamentState(st);
    };

    document.getElementById('inp-w12-t-title')?.addEventListener('change', syncInputsToState);
    document.getElementById('inp-w12-t-venue')?.addEventListener('change', syncInputsToState);
    document.getElementById('sel-w12-t-fields')?.addEventListener('change', syncInputsToState);

    document.querySelectorAll('[data-w12-ttab]').forEach((btn) => {
      btn.addEventListener('click', () => {
        syncInputsToState();
        activeTab = btn.getAttribute('data-w12-ttab') || 'director';
        renderModal();
      });
    });

    const addTeamsFromInput = () => {
      syncInputsToState();
      const raw = document.getElementById('inp-w12-t-addteam')?.value || '';
      const parts = raw
        .split(/[,\n]/)
        .map((x) => x.trim())
        .filter(Boolean);
      for (const name of parts) {
        if (st.teams.length >= 16) break;
        if (!st.teams.some((t) => t.toLowerCase() === name.toLowerCase())) {
          st.teams.push(name);
        }
      }
      saveLocalTournamentState(st);
      renderModal();
    };
    document.getElementById('btn-w12-t-addteam')?.addEventListener('click', addTeamsFromInput);
    document.getElementById('inp-w12-t-addteam')?.addEventListener('keydown', (e) => {
      if (e.key === 'Enter') {
        e.preventDefault();
        addTeamsFromInput();
      }
    });

    document.querySelectorAll('[data-w12-rm-team]').forEach((btn) => {
      btn.addEventListener('click', () => {
        syncInputsToState();
        const idx = Number(btn.getAttribute('data-w12-rm-team'));
        st.teams.splice(idx, 1);
        saveLocalTournamentState(st);
        renderModal();
      });
    });

    document.getElementById('btn-w12-t-gen-pool')?.addEventListener('click', () => {
      syncInputsToState();
      if (st.teams.length < 2) {
        callbacks.onNotify?.('Add at least 2 real teams before generating multi-field pool play.');
        return;
      }
      st.poolGames = buildMultiFieldPoolSchedule(st.teams, st.fieldCount);
      saveLocalTournamentState(st);
      renderModal();
    });

    document.getElementById('btn-w12-t-gen-bracket')?.addEventListener('click', () => {
      syncInputsToState();
      const curStandings = computeTournamentStandings(st.teams, st.poolGames);
      if (curStandings.length < 2) {
        callbacks.onNotify?.('Add at least 2 teams first to seed an elimination bracket.');
        return;
      }
      st.bracketGames = buildSeededEliminationBracket(curStandings, st.fieldCount);
      saveLocalTournamentState(st);
      renderModal();
    });

    document.getElementById('btn-w12-t-reset')?.addEventListener('click', () => {
      st = {
        code: st.code,
        writeToken: st.writeToken,
        title: '',
        venue: '',
        divisionLabel: '',
        fieldCount: 2,
        teams: [],
        poolGames: [],
        bracketGames: [],
        lastPublishedUrl: '',
      };
      saveLocalTournamentState(st);
      renderModal();
    });

    document.querySelectorAll('[data-w12-tscore]').forEach((inp) => {
      inp.addEventListener('change', () => {
        const [kind, idxStr, side] = (inp.getAttribute('data-w12-tscore') || '').split(':');
        const arr = kind === 'bracket' ? st.bracketGames : st.poolGames;
        const g = arr[Number(idxStr)];
        if (!g) return;
        const raw = inp.value.trim();
        const parsed = raw === '' ? null : clamp(Math.trunc(Number(raw) || 0), 0, 200);
        if (side === 'away') g.awayScore = parsed;
        else g.homeScore = parsed;
        g.status = g.awayScore !== null && g.homeScore !== null ? 'Final' : 'Scheduled';
        saveLocalTournamentState(st);
        renderModal();
      });
    });

    document.querySelectorAll('[data-w12-load-board]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const [kind, idxStr] = (btn.getAttribute('data-w12-load-board') || '').split(':');
        const arr = kind === 'bracket' ? st.bracketGames : st.poolGames;
        const g = arr[Number(idxStr)];
        if (!g) return;
        if (typeof callbacks.onLoadMatchupToScoreboard === 'function') {
          callbacks.onLoadMatchupToScoreboard({
            title: `${st.title || 'Tournament'} • ${g.field} (${g.round})`,
            awayName: g.away.replace(/^#\d+\s+/, ''),
            homeName: g.home.replace(/^#\d+\s+/, ''),
            awayScore: g.awayScore ?? 0,
            homeScore: g.homeScore ?? 0,
          });
        }
      });
    });

    document.getElementById('btn-w12-tourney-publish')?.addEventListener('click', async () => {
      syncInputsToState();
      try {
        const resp = await fetch('/api/tournament-hub', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            code: st.code,
            writeToken: st.writeToken,
            tournament: {
              title: st.title || 'Saturday Football Jamboree',
              divisionLabel: st.divisionLabel,
              venue: st.venue,
              fieldCount: st.fieldCount,
              teams: st.teams,
              poolGames: st.poolGames,
              bracketGames: st.bracketGames,
            },
          }),
        });
        const data = await resp.json();
        if (!resp.ok) throw new Error(data?.error || 'Publish failed');
        st.lastPublishedUrl = data.shareUrl || shareUrl;
        saveLocalTournamentState(st);
        activeTab = 'qr';
        renderModal();
        callbacks.onNotify?.(`Published live Tournament Hub (${st.code})!`);
      } catch (err) {
        callbacks.onNotify?.(err instanceof Error ? err.message : 'Unable to publish Tournament Hub');
      }
    });

    document.getElementById('btn-w12-copy-turl')?.addEventListener('click', async () => {
      try {
        await navigator.clipboard.writeText(shareUrl);
        callbacks.onNotify?.('Copied live Tournament QR link to clipboard!');
      } catch {
        callbacks.onNotify?.(shareUrl);
      }
    });

    document.getElementById('btn-w12-new-tcode')?.addEventListener('click', () => {
      st.code = generateRandomCode(6);
      st.writeToken = `td_${generateRandomCode(14)}`;
      saveLocalTournamentState(st);
      renderModal();
    });

    document.getElementById('btn-w12-lookup-fetch')?.addEventListener('click', async () => {
      const code = (document.getElementById('inp-w12-lookup-code')?.value || '').trim().toUpperCase();
      lookupCodeInput = code;
      if (!code) return;
      try {
        const r = await fetch(`/api/tournament-hub?code=${encodeURIComponent(code)}`);
        const d = await r.json();
        if (!r.ok) throw new Error(d?.error || 'Tournament code not found');
        fetchedViewerTourney = d;
        renderModal();
      } catch (err) {
        callbacks.onNotify?.(err instanceof Error ? err.message : 'Tournament code not found');
      }
    });
  };

  renderModal();
}

function renderReadOnlyTournamentHtml(payload) {
  const t = payload?.tournament || {};
  const standings = computeTournamentStandings(t.teams || [], t.poolGames || []);
  return `
    <div style="display:flex;flex-direction:column;gap:10px;">
      <div style="padding:10px 12px;border-radius:10px;background:rgba(252,201,52,0.12);border:1px solid rgba(252,201,52,0.4);">
        <div style="font-size:1.05rem;font-weight:900;color:#fff;">${esc(t.title || 'Live Football Tournament')}</div>
        <div style="font-size:0.78rem;color:#c9d6e4;">
          Code: <strong>${esc(payload.code || '')}</strong>
          ${t.venue ? ` &bull; ${esc(t.venue)}` : ''}
          ${t.divisionLabel ? ` &bull; ${esc(t.divisionLabel)}` : ''}
        </div>
      </div>
      ${
        standings.length > 0
          ? `<div style="font-size:0.8rem;">
              <div style="font-size:0.73rem;font-weight:800;color:#50e39a;margin-bottom:4px;">POOL STANDINGS</div>
              ${standings
                .map(
                  (r, i) =>
                    `<div style="display:flex;justify-content:space-between;padding:5px 8px;border-bottom:1px solid rgba(255,255,255,0.06);">
                      <span><strong>#${i + 1} ${esc(r.team)}</strong></span>
                      <span>${r.gp === 0 ? '—' : `${r.w}-${r.l}-${r.t} (PF ${r.pf} / PA ${r.pa})`}</span>
                    </div>`
                )
                .join('')}
            </div>`
          : ''
      }
      ${[...(t.poolGames || []), ...(t.bracketGames || [])]
        .map(
          (g) => `
            <div style="display:flex;justify-content:space-between;align-items:center;padding:7px 10px;border-radius:8px;background:rgba(255,255,255,0.04);">
              <div>
                <div style="font-size:0.7rem;color:#fcc934;font-weight:800;">${esc(g.field)} &bull; ${esc(g.kickoff || 'TBD')} &bull; ${esc(g.round)}</div>
                <div style="font-size:0.84rem;font-weight:800;color:#fff;">${esc(g.away)} vs ${esc(g.home)}</div>
              </div>
              <div style="font-size:0.95rem;font-weight:900;color:#50e39a;">
                ${g.awayScore !== null && g.homeScore !== null ? `${g.awayScore} - ${g.homeScore}` : 'Scheduled'}
              </div>
            </div>
          `
        )
        .join('')}
    </div>
  `;
}

export async function checkIncomingTournamentViewerUrl(openModal, onNotify) {
  if (typeof window === 'undefined') return;
  try {
    const params = new URLSearchParams(window.location.search);
    const code = (params.get('tourney') || '').trim().toUpperCase();
    if (!/^[A-Z0-9]{4,10}$/.test(code)) return;
    const resp = await fetch(`/api/tournament-hub?code=${encodeURIComponent(code)}`);
    if (!resp.ok) {
      onNotify?.(`Tournament Hub code ${code} not found or expired.`);
      return;
    }
    const payload = await resp.json();
    openModal(
      payload?.tournament?.title || 'Live Tournament Scoreboard',
      `Complex Board • Code ${code}`,
      `<div class="oa-modal-section">${renderReadOnlyTournamentHtml(payload)}</div>`
    );
  } catch {
    // ignore offline
  }
}

// ============================================================================
// 6. HANDS-FREE "DRIVE HOME" CAR AUDIO MODE FOR ★ MY TEAMS
// ============================================================================

let carAudioInterval = null;
let carWakeLock = null;

function stopCarAudioLoop() {
  if (carAudioInterval) {
    clearInterval(carAudioInterval);
    carAudioInterval = null;
  }
  if (carWakeLock) {
    carWakeLock.release?.().catch(() => {});
    carWakeLock = null;
  }
}

function speakCarBroadcast(text, muted = false) {
  if (muted || typeof window === 'undefined' || !('speechSynthesis' in window) || !text) return;
  try {
    const u = new SpeechSynthesisUtterance(text);
    u.rate = 1.02;
    u.pitch = 0.98;
    window.speechSynthesis.speak(u);
  } catch {
    // ignore browser speech block
  }
}

export function openCarAudioDriveHomeModal(openModal, callbacks = {}) {
  stopCarAudioLoop();
  let favsOnly = loadFavoriteTeamKeys().length > 0;
  let voiceMuted = false;
  let latestGames = [];
  let seenSnapshots = new Map();
  let spokenLog = [];
  let statusLine = 'Connecting to live NFL & NCAA scoreboard...';

  if (typeof navigator !== 'undefined' && navigator.wakeLock?.request) {
    navigator.wakeLock
      .request('screen')
      .then((wl) => {
        carWakeLock = wl;
      })
      .catch(() => {});
  }

  const filterWatchedGames = (games) => {
    if (!favsOnly) return games;
    return games.filter(
      (g) =>
        isFavoriteTeam(g.league, g.awayAbbrev) ||
        isFavoriteTeam(g.league, g.homeAbbrev) ||
        isFavoriteTeam(g.league, g.awayTeamId) ||
        isFavoriteTeam(g.league, g.homeTeamId)
    );
  };

  const renderDashboard = () => {
    const modalBackdrop = document.getElementById('modal-overachiever');
    if (modalBackdrop?.classList.contains('hidden')) {
      stopCarAudioLoop();
      return;
    }

    const watched = filterWatchedGames(latestGames);
    const html = `
      <div class="oa-modal-section" style="background:#05080c;border:1px solid rgba(252,201,52,0.28);border-radius:16px;padding:14px;display:flex;flex-direction:column;gap:12px;">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div>
            <div style="font-size:0.75rem;font-weight:900;letter-spacing:0.12em;color:#fcc934;text-transform:uppercase;">
              HANDS-FREE DRIVE HOME CAR AUDIO &bull; 25S AUTO-POLL
            </div>
            <div style="font-size:0.82rem;color:#93a5b8;margin-top:2px;">${esc(statusLine)}</div>
          </div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            <button id="btn-w12-car-speaknow" type="button" class="primary-btn" style="padding:10px 14px;font-size:0.9rem;">
              Speak Scores Now
            </button>
            <button id="btn-w12-car-mute" type="button" class="${voiceMuted ? 'secondary-btn' : 'primary-btn'}" style="padding:10px 14px;font-size:0.9rem;">
              Voice: ${voiceMuted ? 'MUTED' : 'ON'}
            </button>
            <button id="btn-w12-car-filter" type="button" class="secondary-btn" style="padding:10px 14px;font-size:0.9rem;">
              ${favsOnly ? '★ My Teams Only' : 'All Games'}
            </button>
          </div>
        </div>

        ${
          watched.length === 0
            ? `<div style="padding:22px;border-radius:12px;background:rgba(255,255,255,0.04);text-align:center;color:#b6c4d4;font-size:0.92rem;">
                ${
                  favsOnly
                    ? 'No ★ My Teams games on the active slate right now. Tap "★ My Teams Only" above to switch to All NFL & NCAA games, or star teams on the Live tab.'
                    : 'No NFL or NCAA games returned on the current live slate.'
                }
              </div>`
            : `<div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(240px,1fr));gap:10px;">
                ${watched
                  .slice(0, 8)
                  .map(
                    (g) => `
                    <div style="padding:14px;border-radius:14px;background:#0b121b;border:2px solid ${
                      g.isRedZone ? '#ff5c5c' : g.state === 'in' ? '#50e39a' : 'rgba(255,255,255,0.1)'
                    };">
                      <div style="display:flex;justify-content:space-between;font-size:0.75rem;font-weight:800;color:${
                        g.isRedZone ? '#ff5c5c' : '#fcc934'
                      };margin-bottom:6px;">
                        <span>${esc(String(g.league || 'NFL').toUpperCase())}</span>
                        <span>${esc(g.isRedZone ? 'RED ZONE' : g.statusDetail || g.state || '')}</span>
                      </div>
                      <div style="display:flex;justify-content:space-between;align-items:center;font-size:1.35rem;font-weight:900;color:#fff;">
                        <span>${esc(g.awayAbbrev || g.awayName)}</span>
                        <span style="font-family:monospace;color:#fcc934;">${g.state === 'pre' ? '—' : Number(g.awayScore ?? 0)}</span>
                      </div>
                      <div style="display:flex;justify-content:space-between;align-items:center;font-size:1.35rem;font-weight:900;color:#fff;margin-top:4px;">
                        <span>${esc(g.homeAbbrev || g.homeName)}</span>
                        <span style="font-family:monospace;color:#fcc934;">${g.state === 'pre' ? '—' : Number(g.homeScore ?? 0)}</span>
                      </div>
                    </div>
                  `
                  )
                  .join('')}
              </div>`
        }

        <div style="background:rgba(255,255,255,0.03);border-radius:10px;padding:10px;">
          <div style="font-size:0.72rem;font-weight:800;color:#50e39a;text-transform:uppercase;margin-bottom:4px;">AUTOMATIC VOICE CALLOUT LOG</div>
          ${
            spokenLog.length === 0
              ? `<div style="font-size:0.8rem;color:#93a5b8;">Monitoring live score deltas &amp; RedZone entries — voice callouts fire automatically when a real score changes.</div>`
              : spokenLog
                  .slice(0, 5)
                  .map((line) => `<div style="font-size:0.82rem;color:#e5eef8;padding:3px 0;">&bull; ${esc(line)}</div>`)
                  .join('')
          }
        </div>
      </div>
    `;

    openModal('Drive Home Car Audio Mode', 'Hands-Free Live Score & RedZone Bluetooth Announcer', html);

    document.getElementById('btn-w12-car-speaknow')?.addEventListener('click', () => {
      const list = filterWatchedGames(latestGames).slice(0, 5);
      if (list.length === 0) {
        speakCarBroadcast('No active watched games on the scoreboard right now.', false);
        return;
      }
      const summary = list
        .map((g) =>
          g.state === 'pre'
            ? `${g.awayName} at ${g.homeName}, ${g.statusDetail || 'upcoming'}`
            : `${g.awayName} ${g.awayScore}, ${g.homeName} ${g.homeScore}, ${g.statusDetail || g.state}`
        )
        .join('. ');
      spokenLog.unshift(`Readout: ${summary}`);
      speakCarBroadcast(summary, false);
      renderDashboard();
    });

    document.getElementById('btn-w12-car-mute')?.addEventListener('click', () => {
      voiceMuted = !voiceMuted;
      if (voiceMuted && typeof window !== 'undefined' && 'speechSynthesis' in window) {
        window.speechSynthesis.cancel();
      }
      renderDashboard();
    });

    document.getElementById('btn-w12-car-filter')?.addEventListener('click', () => {
      favsOnly = !favsOnly;
      renderDashboard();
    });
  };

  const pollLiveScores = async (isInitial = false) => {
    try {
      const r = await fetch('/api/live-scoreboard?league=all');
      if (!r.ok) throw new Error('Scoreboard unavailable');
      const data = await r.json();
      const games = Array.isArray(data?.games) ? data.games : [];
      latestGames = games;
      const watched = filterWatchedGames(games);
      statusLine = `Updated ${new Date().toLocaleTimeString([], { hour: 'numeric', minute: '2-digit', second: '2-digit' })} • Watching ${watched.length} game${watched.length === 1 ? '' : 's'}`;

      for (const g of watched) {
        const prev = seenSnapshots.get(g.eventId);
        if (prev && !isInitial) {
          if (g.awayScore !== prev.awayScore || g.homeScore !== prev.homeScore) {
            const callout = `Score update: ${g.awayName} ${g.awayScore}, ${g.homeName} ${g.homeScore}. ${g.statusDetail || ''}`;
            spokenLog.unshift(callout);
            speakCarBroadcast(callout, voiceMuted);
          } else if (g.isRedZone && !prev.isRedZone) {
            const rzCall = `Red Zone alert: ${g.awayName} at ${g.homeName}, ${g.possessionText || 'inside the 20'}.`;
            spokenLog.unshift(rzCall);
            speakCarBroadcast(rzCall, voiceMuted);
          } else if (g.state === 'post' && prev.state !== 'post') {
            const finalCall = `Final score: ${g.awayName} ${g.awayScore}, ${g.homeName} ${g.homeScore}.`;
            spokenLog.unshift(finalCall);
            speakCarBroadcast(finalCall, voiceMuted);
          }
        }
        seenSnapshots.set(g.eventId, {
          awayScore: g.awayScore,
          homeScore: g.homeScore,
          isRedZone: Boolean(g.isRedZone),
          state: g.state,
        });
      }
    } catch {
      statusLine = 'Live feed temporarily offline — retrying in 25s...';
    }
    if (!isInitial) {
      const modalBackdrop = document.getElementById('modal-overachiever');
      if (modalBackdrop && !modalBackdrop.classList.contains('hidden')) {
        const titleText = document.getElementById('overachiever-modal-title')?.textContent || '';
        if (titleText.includes('Drive Home Car Audio')) {
          renderDashboard();
        } else {
          stopCarAudioLoop();
        }
      } else {
        stopCarAudioLoop();
      }
    }
  };

  renderDashboard();
  pollLiveScores(true).then(() => renderDashboard());
  carAudioInterval = setInterval(() => pollLiveScores(false), 25000);

  document.getElementById('btn-close-overachiever')?.addEventListener('click', stopCarAudioLoop, { once: true });
  callbacks.onNotify?.('Drive Home Car Audio Mode active — hands-free score callouts enabled.');
}
