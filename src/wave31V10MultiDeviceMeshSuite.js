/**
 * Sideline Family — Wave 5 of 100 (v10.0.0 MAJOR UPGRADE #1):
 * V10 Multi-Device Sideline Mesh, Read-Only Family Play-by-Play Ticker,
 * Cross-Device Profile & Studio Favorites Sync, V10 Split-Pane Cockpit + Global Spotlight Search,
 * Full-Game Visual Play Timeline Scrubber (Undo/Redo), and V10 Portable Full-Season Archive Bundle.
 *
 * Styled to the Android 18 Beta • Google Pixel 10 Pro XL (6.8" Super Actua OLED) design standard.
 * Zero pre-filled fake stats: all peer lists, spotter logs, MPR snaps & timelines start at 0 / empty.
 */

const STORAGE_KEY_V10_MESH_CFG = 'sideline_v10_mesh_config_v1';
const STORAGE_KEY_V10_TIMELINE = 'sideline_v10_play_timeline_v1';
const STORAGE_KEY_V10_SPLIT_MODE = 'sideline_v10_split_cockpit_v1';
const STORAGE_KEY_TOP8_FAVS = 'sideline_v90_top8_favorites_v1';

let v10MeshPollInterval = null;
let v10TickerPollInterval = null;

function esc(str) {
  return String(str ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function loadJson(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : fallback;
  } catch (_e) {
    return fallback;
  }
}

function saveJson(key, val) {
  try {
    localStorage.setItem(key, JSON.stringify(val));
  } catch (_e) {
    // ignore storage quota errors
  }
}

function formatClockSec(sec) {
  const s = Math.max(0, Math.trunc(Number(sec) || 0));
  const m = Math.floor(s / 60);
  const r = s % 60;
  return `${m}:${String(r).padStart(2, '0')}`;
}

function formatSpotLabel(fieldLength, ballOn, possession) {
  const fl = Math.max(40, Number(fieldLength) || 100);
  const mid = fl / 2;
  const b = Math.max(1, Math.min(fl - 1, Number(ballOn) || 25));
  if (b === mid) return `${mid} YD`;
  const awayHas = possession !== 'home';
  if (b < mid) {
    return `${awayHas ? 'OWN' : 'OPP'} ${b}`;
  }
  return `${awayHas ? 'OPP' : 'OWN'} ${fl - b}`;
}

function getPeerId() {
  let cfg = loadJson(STORAGE_KEY_V10_MESH_CFG, null);
  if (!cfg || !cfg.peerId) {
    cfg = {
      ...(cfg || {}),
      peerId: `web_${Math.random().toString(36).slice(2, 10)}`,
      pin: '',
      tickerId: '',
      role: 'Primary Scorekeeper',
      autoSync: false,
    };
    saveJson(STORAGE_KEY_V10_MESH_CFG, cfg);
  }
  return cfg;
}

export function getV10MeshConfig() {
  return getPeerId();
}

function downloadBlobFile(filename, mimeType, content) {
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  setTimeout(() => URL.revokeObjectURL(url), 1800);
}

function csvEscape(raw) {
  const s = String(raw ?? '').replace(/"/g, '""');
  return /[",\n]/.test(s) ? `"${s}"` : s;
}

// ============================================================================
// 1 & 2. V10 MULTI-COACH ROLE MESH + LIVE READ-ONLY FAMILY TICKER LINK
// ============================================================================
export async function pushPrimaryStateToV10MeshIfActive(game, clockRunning = false) {
  const cfg = getPeerId();
  if (!cfg.autoSync || !/^[0-9]{6}$/.test(cfg.pin || '')) return null;
  if (cfg.role !== 'Primary Scorekeeper') return null;
  try {
    const resp = await fetch('/api/v10-mesh', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        pin: cfg.pin,
        peerId: cfg.peerId,
        role: cfg.role,
        platform: 'Web / PWA',
        label: cfg.role,
        action: 'sync_primary',
        clockRunning: Boolean(clockRunning),
        gameState: game,
      }),
    });
    if (!resp.ok) return null;
    const data = await resp.json();
    if (data.tickerId && data.tickerId !== cfg.tickerId) {
      cfg.tickerId = data.tickerId;
      saveJson(STORAGE_KEY_V10_MESH_CFG, cfg);
    }
    return data;
  } catch (_e) {
    return null;
  }
}

export function startV10BackgroundMeshLoop(getGameFn, isClockRunningFn, onMprMergedFn) {
  if (v10MeshPollInterval) clearInterval(v10MeshPollInterval);
  v10MeshPollInterval = setInterval(async () => {
    const cfg = getPeerId();
    if (!cfg.autoSync || !/^[0-9]{6}$/.test(cfg.pin || '')) return;
    const g = typeof getGameFn === 'function' ? getGameFn() : null;
    if (!g) return;
    if (cfg.role === 'Primary Scorekeeper') {
      const res = await pushPrimaryStateToV10MeshIfActive(
        g,
        typeof isClockRunningFn === 'function' ? isClockRunningFn() : false
      );
      if (res && res.mprSnaps && typeof onMprMergedFn === 'function') {
        onMprMergedFn(res.mprSnaps);
      }
    }
  }, 4500);
}

export function openV10MultiDeviceMeshModal(game, familyRoster, openModal, opts = {}) {
  const body = openModal(
    'V10 Multi-Device Sideline Mesh',
    'Connect Primary Scorekeeper + Stat Spotter + MPR Sub Tracker + Pixel Watch 4 via 6-digit PIN'
  );
  if (!body) return;

  let cfg = getPeerId();
  let lastRoomSnapshot = null;
  let statusMsg = 'Ready — generate or enter a 6-digit Coach Mesh PIN.';

  const roles = ['Primary Scorekeeper', 'Stat Spotter', 'MPR Sub Tracker'];

  async function refreshRoomFromServer() {
    if (!/^[0-9]{6}$/.test(cfg.pin || '')) {
      statusMsg = 'Enter or generate a 6-digit numeric PIN first.';
      render();
      return;
    }
    try {
      const qs = new URLSearchParams({
        pin: cfg.pin,
        peerId: cfg.peerId,
        role: cfg.role,
        platform: 'Web / PWA',
        label: cfg.role,
      });
      const resp = await fetch(`/api/v10-mesh?${qs.toString()}`);
      if (resp.status === 404) {
        // Initialize room immediately if Primary Scorekeeper
        const initResp = await fetch('/api/v10-mesh', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            pin: cfg.pin,
            peerId: cfg.peerId,
            role: cfg.role,
            platform: 'Web / PWA',
            label: cfg.role,
            action: 'sync_primary',
            clockRunning: Boolean(opts.isClockRunning && opts.isClockRunning()),
            gameState: game,
          }),
        });
        const initJson = await initResp.json();
        if (initJson.ok) {
          cfg.tickerId = initJson.tickerId || '';
          saveJson(STORAGE_KEY_V10_MESH_CFG, cfg);
          return refreshRoomFromServer();
        }
      }
      const data = await resp.json();
      if (!resp.ok || !data.ok) {
        statusMsg = data.error || 'Could not reach V10 Mesh room.';
      } else {
        lastRoomSnapshot = data;
        if (data.tickerId) {
          cfg.tickerId = data.tickerId;
          saveJson(STORAGE_KEY_V10_MESH_CFG, cfg);
        }
        if (cfg.role !== 'Primary Scorekeeper' && data.gameState && opts.onPullRemoteGame) {
          opts.onPullRemoteGame(data.gameState);
        } else if (cfg.role === 'Primary Scorekeeper' && data.mprSnaps && opts.onMergeMprSnaps) {
          opts.onMergeMprSnaps(data.mprSnaps);
        }
        statusMsg = `Mesh seq #${data.seq} synced • ${data.peers?.length || 0} active device(s)`;
      }
    } catch (_err) {
      statusMsg = 'Offline — mesh changes will sync once network returns.';
    }
    render();
  }

  function buildTickerUrl() {
    if (!cfg.tickerId) return '';
    return `${window.location.origin}/?v10ticker=${encodeURIComponent(cfg.tickerId)}`;
  }

  function render() {
    const peers = Array.isArray(lastRoomSnapshot?.peers) ? lastRoomSnapshot.peers : [];
    const spotterRows = Array.isArray(lastRoomSnapshot?.spotterSummary)
      ? lastRoomSnapshot.spotterSummary
      : [];
    const mprMap = lastRoomSnapshot?.mprSnaps || game.playerSnaps || {};
    const tickerUrl = buildTickerUrl();

    const rosterTags = (Array.isArray(familyRoster) ? familyRoster : [])
      .map((p) => `#${p.jersey || '0'} ${p.name || 'Player'}`.trim())
      .slice(0, 24);

    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:14px 16px;border-radius:22px;background:rgba(16,25,38,0.86);border:1px solid rgba(255,255,255,0.12);">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
            <span style="font-size:0.72rem;font-weight:800;letter-spacing:0.08em;color:#fcc934;text-transform:uppercase;">V10 6-DIGIT COACH MESH PIN</span>
            <span style="font-size:0.75rem;font-weight:700;color:#50e39a;">${esc(statusMsg)}</span>
          </div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:10px;align-items:center;">
            <input id="v10-mesh-pin-inp" type="text" inputmode="numeric" maxlength="6" placeholder="6-Digit PIN (e.g. 482910)" value="${esc(cfg.pin || '')}" style="flex:1;min-width:150px;padding:10px 14px;background:#0a111a;color:#fff;border:1px solid rgba(255,255,255,0.2);font-family:var(--font-mono);font-size:1.05rem;font-weight:800;letter-spacing:0.14em;" />
            <button type="button" id="v10-btn-gen-pin" class="secondary-btn" style="padding:10px 14px;font-weight:800;">New PIN</button>
            <button type="button" id="v10-btn-sync-now" class="primary-btn" style="padding:10px 16px;font-weight:800;">Connect / Sync</button>
          </div>

          <div style="display:flex;gap:6px;flex-wrap:wrap;margin-top:10px;">
            ${roles
              .map(
                (r) => `
              <button type="button" data-v10-role="${esc(r)}" style="padding:7px 13px;font-size:0.77rem;font-weight:800;background:${cfg.role === r ? '#fcc934' : 'rgba(255,255,255,0.08)'};color:${cfg.role === r ? '#0c131d' : '#f1f5f9'};border:1px solid rgba(255,255,255,0.14);">
                ${esc(r)}
              </button>`
              )
              .join('')}
            <button type="button" id="v10-btn-toggle-autosync" style="padding:7px 13px;font-size:0.77rem;font-weight:800;background:${cfg.autoSync ? 'rgba(80,227,154,0.2)' : 'rgba(255,255,255,0.07)'};color:${cfg.autoSync ? '#50e39a' : '#cbd5e1'};border:1px solid ${cfg.autoSync ? 'rgba(80,227,154,0.45)' : 'rgba(255,255,255,0.14)'};">
              Live 4.5s Auto-Mesh: ${cfg.autoSync ? 'ON' : 'OFF'}
            </button>
          </div>
        </div>

        <!-- Pillar 2: Read-Only Family Play-by-Play Web Ticker Link -->
        <div style="padding:14px 16px;border-radius:22px;background:rgba(14,26,34,0.88);border:1px solid rgba(56,189,248,0.3);">
          <div style="font-size:0.72rem;font-weight:800;letter-spacing:0.08em;color:#38bdf8;text-transform:uppercase;">READ-ONLY FAMILY PLAY-BY-PLAY WEB TICKER (ZERO WRITE ACCESS)</div>
          <p style="margin:4px 0 8px;font-size:0.8rem;color:#cbd5e1;">Share this safe spectator link with grandparents &amp; traveling parents — never exposes your 6-digit coach PIN.</p>
          ${
            tickerUrl
              ? `<div style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;">
                  <input type="text" readonly value="${esc(tickerUrl)}" style="flex:1;min-width:200px;padding:9px 12px;background:#071019;color:#e2e8f0;border:1px solid rgba(56,189,248,0.3);font-size:0.78rem;" />
                  <button type="button" id="v10-btn-copy-ticker" class="primary-btn" style="padding:9px 14px;font-size:0.78rem;font-weight:800;">Copy Family Link</button>
                  <button type="button" id="v10-btn-preview-ticker" class="secondary-btn" style="padding:9px 13px;font-size:0.78rem;font-weight:800;">Preview Ticker</button>
                </div>`
              : `<div style="font-size:0.79rem;color:#94a3b8;">Connect a 6-digit Coach Mesh PIN above to mint your read-only Family Ticker link.</div>`
          }
        </div>

        <!-- Active Role Console -->
        ${
          cfg.role === 'Stat Spotter'
            ? `<div style="padding:14px 16px;border-radius:22px;background:rgba(18,26,38,0.9);border:1px solid rgba(252,201,52,0.3);">
                <div style="font-size:0.73rem;font-weight:800;color:#fcc934;letter-spacing:0.07em;text-transform:uppercase;">STAT SPOTTER RAPID PAD (BEAMS TO PRIMARY SCOREKEEPER)</div>
                <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:8px;">
                  <select id="v10-spot-side" style="padding:8px 11px;background:#0b131e;color:#fff;border:1px solid rgba(255,255,255,0.2);">
                    <option value="away">${esc(game.awayName || 'Away')}</option>
                    <option value="home">${esc(game.homeName || 'Home')}</option>
                  </select>
                  <input id="v10-spot-jersey" type="text" placeholder="#Jersey / Name (e.g. #12)" style="flex:1;min-width:130px;padding:8px 12px;background:#0b131e;color:#fff;border:1px solid rgba(255,255,255,0.2);" />
                  <input id="v10-spot-yds" type="number" value="0" placeholder="Yds" style="width:78px;padding:8px 10px;background:#0b131e;color:#fff;border:1px solid rgba(255,255,255,0.2);" />
                </div>
                <div style="display:flex;gap:6px;flex-wrap:wrap;margin-top:8px;">
                  ${[
                    ['rush', '+ Rush'],
                    ['rec', '+ Catch'],
                    ['tackle', '+ Tackle'],
                    ['tfl', '+ TFL'],
                    ['sack', '+ Sack'],
                    ['pbu', '+ PBU'],
                    ['int', '+ INT'],
                  ]
                    .map(
                      ([k, lbl]) =>
                        `<button type="button" data-v10-spot-stat="${k}" class="secondary-btn" style="padding:7px 12px;font-size:0.77rem;font-weight:800;">${lbl}</button>`
                    )
                    .join('')}
                </div>
              </div>`
            : ''
        }

        ${
          cfg.role === 'MPR Sub Tracker'
            ? `<div style="padding:14px 16px;border-radius:22px;background:rgba(16,30,25,0.9);border:1px solid rgba(80,227,154,0.32);">
                <div style="font-size:0.73rem;font-weight:800;color:#50e39a;letter-spacing:0.07em;text-transform:uppercase;">MPR SUB TRACKER (+1 SNAP BEAMS TO SCOREKEEPER)</div>
                <div style="display:flex;gap:8px;margin-top:8px;flex-wrap:wrap;">
                  <input id="v10-mpr-custom" type="text" placeholder="Add #Jersey (e.g. #24)" style="flex:1;min-width:140px;padding:8px 12px;background:#091410;color:#fff;border:1px solid rgba(255,255,255,0.2);" />
                  <button type="button" id="v10-btn-mpr-add" class="primary-btn" style="padding:8px 14px;font-size:0.78rem;font-weight:800;">+1 Snap</button>
                </div>
                <div style="display:flex;gap:6px;flex-wrap:wrap;margin-top:9px;">
                  ${
                    rosterTags.length > 0
                      ? rosterTags
                          .map((tag) => {
                            const cnt = Number(mprMap[tag] || 0);
                            return `<button type="button" data-v10-mpr-tag="${esc(tag)}" style="padding:7px 11px;font-size:0.76rem;font-weight:800;background:${cnt >= 6 ? 'rgba(80,227,154,0.2)' : 'rgba(255,255,255,0.08)'};color:${cnt >= 6 ? '#50e39a' : '#fff'};border:1px solid rgba(255,255,255,0.16);">${esc(tag)} (${cnt})</button>`;
                          })
                          .join('')
                      : `<span style="font-size:0.78rem;color:#94a3b8;">Type any #Jersey above or add athletes in the Players tab to tap +1 Snap.</span>`
                  }
                </div>
              </div>`
            : ''
        }

        <!-- Connected Devices & Spotter Feed (Starts cleanly at 0) -->
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(230px,1fr));gap:10px;">
          <div style="padding:12px 14px;border-radius:20px;background:rgba(12,19,29,0.84);border:1px solid rgba(255,255,255,0.1);">
            <div style="font-size:0.72rem;font-weight:800;color:#fcc934;text-transform:uppercase;">CONNECTED MESH DEVICES (${peers.length})</div>
            ${
              peers.length === 0
                ? `<div style="margin-top:6px;font-size:0.79rem;color:#94a3b8;">0 devices connected yet.</div>`
                : `<div style="display:flex;flex-direction:column;gap:5px;margin-top:7px;">
                    ${peers
                      .map(
                        (p) =>
                          `<div style="display:flex;justify-content:space-between;font-size:0.79rem;">
                            <strong style="color:#f8fafc;">${esc(p.role)}</strong>
                            <span style="color:#94a3b8;">${esc(p.platform || 'Device')}</span>
                          </div>`
                      )
                      .join('')}
                  </div>`
            }
          </div>

          <div style="padding:12px 14px;border-radius:20px;background:rgba(12,19,29,0.84);border:1px solid rgba(255,255,255,0.1);">
            <div style="font-size:0.72rem;font-weight:800;color:#50e39a;text-transform:uppercase;">MESH SPOTTER SUMMARY (${spotterRows.length})</div>
            ${
              spotterRows.length === 0
                ? `<div style="margin-top:6px;font-size:0.79rem;color:#94a3b8;">0 spotter stats logged yet.</div>`
                : `<div style="display:flex;flex-direction:column;gap:4px;margin-top:7px;max-height:130px;overflow-y:auto;">
                    ${spotterRows
                      .map(
                        (r) =>
                          `<div style="font-size:0.77rem;color:#e2e8f0;">
                            <strong>${esc(r.athlete)}</strong> (${esc(r.side)}):
                            ${r.rushCar ? `${r.rushCar} rush/${r.rushYds}y ` : ''}
                            ${r.rec ? `${r.rec} rec/${r.recYds}y ` : ''}
                            ${r.tackles ? `${r.tackles} tkl ` : ''}
                            ${r.sacks ? `${r.sacks} sk ` : ''}
                            ${r.ints ? `${r.ints} INT` : ''}
                          </div>`
                      )
                      .join('')}
                  </div>`
            }
          </div>
        </div>
      </div>
    `;

    body.querySelector('#v10-btn-gen-pin')?.addEventListener('click', () => {
      const randPin = String(Math.floor(100000 + Math.random() * 900000));
      cfg.pin = randPin;
      cfg.tickerId = '';
      saveJson(STORAGE_KEY_V10_MESH_CFG, cfg);
      refreshRoomFromServer();
    });

    body.querySelector('#v10-btn-sync-now')?.addEventListener('click', async () => {
      const raw = String(body.querySelector('#v10-mesh-pin-inp')?.value || '')
        .replace(/[^0-9]/g, '')
        .slice(0, 6);
      cfg.pin = raw;
      saveJson(STORAGE_KEY_V10_MESH_CFG, cfg);
      if (cfg.role === 'Primary Scorekeeper' && /^[0-9]{6}$/.test(raw)) {
        await fetch('/api/v10-mesh', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            pin: cfg.pin,
            peerId: cfg.peerId,
            role: cfg.role,
            platform: 'Web / PWA',
            label: cfg.role,
            action: 'sync_primary',
            clockRunning: Boolean(opts.isClockRunning && opts.isClockRunning()),
            gameState: game,
          }),
        }).catch(() => {});
      }
      await refreshRoomFromServer();
    });

    body.querySelectorAll('[data-v10-role]').forEach((btn) => {
      btn.addEventListener('click', () => {
        cfg.role = btn.getAttribute('data-v10-role') || 'Primary Scorekeeper';
        saveJson(STORAGE_KEY_V10_MESH_CFG, cfg);
        render();
      });
    });

    body.querySelector('#v10-btn-toggle-autosync')?.addEventListener('click', () => {
      cfg.autoSync = !cfg.autoSync;
      saveJson(STORAGE_KEY_V10_MESH_CFG, cfg);
      if (opts.onNotify) {
        opts.onNotify(
          cfg.autoSync
            ? `V10 Live Mesh Auto-Sync enabled (PIN ${cfg.pin || 'unset'})`
            : 'V10 Live Mesh Auto-Sync paused'
        );
      }
      render();
    });

    body.querySelector('#v10-btn-copy-ticker')?.addEventListener('click', async () => {
      const u = buildTickerUrl();
      if (!u) return;
      try {
        await navigator.clipboard.writeText(u);
      } catch (_e) {
        // ignore
      }
      if (opts.onNotify) opts.onNotify('Copied Read-Only Family Play-by-Play Ticker link!');
    });

    body.querySelector('#v10-btn-preview-ticker')?.addEventListener('click', () => {
      if (cfg.tickerId) {
        openV10ReadOnlyFamilyTickerModal(cfg.tickerId, openModal, opts);
      }
    });

    body.querySelectorAll('[data-v10-spot-stat]').forEach((btn) => {
      btn.addEventListener('click', async () => {
        if (!/^[0-9]{6}$/.test(cfg.pin || '')) {
          statusMsg = 'Connect a 6-digit Mesh PIN first.';
          render();
          return;
        }
        const side = body.querySelector('#v10-spot-side')?.value || 'home';
        const jersey = String(body.querySelector('#v10-spot-jersey')?.value || '#0').trim() || '#0';
        const yards = Number(body.querySelector('#v10-spot-yds')?.value || 0);
        const statType = btn.getAttribute('data-v10-spot-stat') || 'tackle';
        await fetch('/api/v10-mesh', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            pin: cfg.pin,
            peerId: cfg.peerId,
            role: cfg.role,
            platform: 'Web / PWA',
            action: 'push_spotter_stat',
            side,
            jersey,
            statType,
            yards,
          }),
        }).catch(() => {});
        await refreshRoomFromServer();
      });
    });

    async function pushMprTag(tag) {
      if (!tag) return;
      if (!game.playerSnaps || typeof game.playerSnaps !== 'object') game.playerSnaps = {};
      game.playerSnaps[tag] = Number(game.playerSnaps[tag] || 0) + 1;
      if (/^[0-9]{6}$/.test(cfg.pin || '')) {
        await fetch('/api/v10-mesh', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            pin: cfg.pin,
            peerId: cfg.peerId,
            role: cfg.role,
            platform: 'Web / PWA',
            action: 'push_mpr_snap',
            playerTag: tag,
            delta: 1,
          }),
        }).catch(() => {});
        await refreshRoomFromServer();
      } else {
        render();
      }
    }

    body.querySelector('#v10-btn-mpr-add')?.addEventListener('click', () => {
      const val = String(body.querySelector('#v10-mpr-custom')?.value || '').trim();
      if (val) pushMprTag(val);
    });

    body.querySelectorAll('[data-v10-mpr-tag]').forEach((btn) => {
      btn.addEventListener('click', () => pushMprTag(btn.getAttribute('data-v10-mpr-tag')));
    });
  }

  render();
  if (/^[0-9]{6}$/.test(cfg.pin || '')) {
    refreshRoomFromServer();
  }
}

export function openV10ReadOnlyFamilyTickerModal(tickerCode, openModal, opts = {}) {
  const cleanCode = String(tickerCode || '')
    .trim()
    .toUpperCase()
    .replace(/[^A-Z0-9]/g, '');
  const body = openModal(
    `Live Family Play-by-Play Ticker • ${cleanCode || 'LIVE'}`,
    'Read-Only Family Broadcast View — auto-refreshes every 5 seconds with zero accidental-edit risk'
  );
  if (!body) return;

  if (v10TickerPollInterval) {
    clearInterval(v10TickerPollInterval);
    v10TickerPollInterval = null;
  }

  async function loadAndRender() {
    if (!document.body.contains(body) || $('modal-overachiever')?.classList.contains('hidden')) {
      if (v10TickerPollInterval) {
        clearInterval(v10TickerPollInterval);
        v10TickerPollInterval = null;
      }
      return;
    }
    try {
      const resp = await fetch(`/api/v10-mesh?ticker=${encodeURIComponent(cleanCode)}`);
      const data = await resp.json();
      if (!resp.ok || !data.ok) {
        body.innerHTML = `<div style="padding:18px;border-radius:20px;background:rgba(30,16,22,0.85);color:#fecdd3;font-size:0.86rem;">${esc(data.error || 'Waiting for coach to start V10 Live Family Ticker...')}</div>`;
        return;
      }
      const g = data.game || {};
      const plays = Array.isArray(g.plays) ? g.plays : [];
      const spot = formatSpotLabel(g.fieldLength, g.ballOn, g.possession);
      const ord = ['1ST', '2ND', '3RD', '4TH'][Math.max(0, Math.min(3, (g.down || 1) - 1))];

      body.innerHTML = `
        <div style="display:flex;flex-direction:column;gap:12px;">
          <div style="padding:16px;border-radius:26px;background:linear-gradient(115deg,${esc(g.awayColor || '#C44D21')}33,#0a1019 52%,${esc(g.homeColor || '#1B5E3A')}33);border:1px solid rgba(255,255,255,0.16);">
            <div style="display:flex;justify-content:space-between;align-items:center;font-size:0.72rem;font-weight:800;color:#fcc934;letter-spacing:0.08em;">
              <span>${data.clockRunning ? '● LIVE CLOCK' : '◉ READ-ONLY SPECTATOR'} • Q${g.period || 1} ${formatClockSec(g.clockSeconds)}</span>
              <span>${ord} &amp; ${g.yardsToGo || 10} • ${esc(spot)}</span>
            </div>
            <div style="display:grid;grid-template-columns:1fr auto 1fr;align-items:center;gap:12px;margin-top:10px;">
              <div>
                <div style="font-size:0.82rem;font-weight:800;color:#cbd5e1;">${esc(g.awayName || 'Away')} ${g.possession !== 'home' ? '🏈' : ''}</div>
                <div style="font-family:var(--font-display);font-size:2.4rem;font-weight:800;line-height:1;">${Number(g.awayScore || 0)}</div>
              </div>
              <div style="font-size:0.78rem;font-weight:800;color:#94a3b8;">VS</div>
              <div style="text-align:right;">
                <div style="font-size:0.82rem;font-weight:800;color:#cbd5e1;">${g.possession === 'home' ? '🏈 ' : ''}${esc(g.homeName || 'Home')}</div>
                <div style="font-family:var(--font-display);font-size:2.4rem;font-weight:800;line-height:1;">${Number(g.homeScore || 0)}</div>
              </div>
            </div>
          </div>

          <div style="padding:13px 15px;border-radius:22px;background:rgba(12,19,29,0.88);border:1px solid rgba(255,255,255,0.1);">
            <div style="font-size:0.73rem;font-weight:800;color:#38bdf8;letter-spacing:0.07em;text-transform:uppercase;">LIVE PLAY-BY-PLAY FEED (${plays.length})</div>
            ${
              plays.length === 0
                ? `<div style="margin-top:8px;font-size:0.81rem;color:#94a3b8;">Kickoff ready — plays will stream here live as the scorekeeper logs them.</div>`
                : `<div style="display:flex;flex-direction:column;gap:6px;margin-top:8px;max-height:260px;overflow-y:auto;">
                    ${plays
                      .map(
                        (p) => `
                      <div style="padding:8px 11px;border-radius:14px;background:rgba(255,255,255,0.04);display:flex;justify-content:space-between;gap:8px;font-size:0.8rem;">
                        <span><strong>${esc(p.label || p.text || 'Play')}</strong></span>
                        <span style="color:#fcc934;font-family:var(--font-mono);white-space:nowrap;">${esc(p.clock || '')} ${p.points ? `+${p.points}` : ''}</span>
                      </div>`
                      )
                      .join('')}
                  </div>`
            }
          </div>
        </div>
      `;
    } catch (_e) {
      // keep existing frame on transient blip
    }
  }

  function $(id) {
    return document.getElementById(id);
  }

  loadAndRender();
  v10TickerPollInterval = setInterval(loadAndRender, 5000);
}

export function checkIncomingV10TickerUrl(openModal, opts = {}) {
  try {
    const params = new URLSearchParams(window.location.search);
    const code = (params.get('v10ticker') || '').trim();
    if (/^[A-Za-z0-9]{6,12}$/.test(code)) {
      openV10ReadOnlyFamilyTickerModal(code, openModal, opts);
      return true;
    }
  } catch (_e) {
    // ignore
  }
  return false;
}

// ============================================================================
// 3. UNIFIED CROSS-DEVICE PROFILE & STUDIO FAVORITES SYNC
// ============================================================================
export function openV10ProfileAndFavoritesSyncModal(game, openModal, opts = {}) {
  const body = openModal(
    'V10 Cross-Device Profile & Top-8 Sync',
    'Sync your ★ Top-8 Pinned Sideline Tools, division preset & team colors across Phone, Tablet & Web'
  );
  if (!body) return;

  const cfg = getPeerId();
  let statusText = 'Push or pull your Sideline Studio favorites & team identity via 6-digit PIN.';

  function render() {
    const favs = loadJson(STORAGE_KEY_TOP8_FAVS, []);
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:14px 16px;border-radius:22px;background:rgba(15,23,35,0.88);border:1px solid rgba(255,255,255,0.12);">
          <div style="font-size:0.72rem;font-weight:800;color:#fcc934;letter-spacing:0.08em;text-transform:uppercase;">CURRENT LOCAL PROFILE SNAPSHOT</div>
          <div style="margin-top:6px;font-size:0.82rem;color:#e2e8f0;">
            <strong>Matchup:</strong> ${esc(game.awayName)} (${esc(game.awayColor)}) @ ${esc(game.homeName)} (${esc(game.homeColor)}) • <code>${esc(game.levelId)}</code>
          </div>
          <div style="margin-top:5px;font-size:0.8rem;color:#94a3b8;">
            <strong>★ Top-8 Pinned Tools (${favs.length}):</strong> ${favs.length ? favs.map(esc).join(' • ') : 'Default Top-8'}
          </div>
        </div>

        <div style="padding:14px 16px;border-radius:22px;background:rgba(12,19,29,0.9);border:1px solid rgba(80,227,154,0.28);">
          <div style="font-size:0.73rem;font-weight:800;color:#50e39a;">${esc(statusText)}</div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:10px;">
            <input id="v10-prof-pin" type="text" inputmode="numeric" maxlength="6" placeholder="6-Digit PIN" value="${esc(cfg.pin || '')}" style="width:150px;padding:9px 13px;background:#09111b;color:#fff;border:1px solid rgba(255,255,255,0.2);font-family:var(--font-mono);font-weight:800;" />
            <button type="button" id="v10-btn-push-prof" class="primary-btn" style="padding:9px 15px;font-weight:800;">Push Profile to Cloud PIN</button>
            <button type="button" id="v10-btn-pull-prof" class="secondary-btn" style="padding:9px 15px;font-weight:800;">Pull Profile from PIN</button>
          </div>
        </div>
      </div>
    `;

    body.querySelector('#v10-btn-push-prof')?.addEventListener('click', async () => {
      const pin = String(body.querySelector('#v10-prof-pin')?.value || '')
        .replace(/[^0-9]/g, '')
        .slice(0, 6);
      if (!/^[0-9]{6}$/.test(pin)) {
        statusText = 'Enter a valid 6-digit numeric PIN first.';
        render();
        return;
      }
      cfg.pin = pin;
      saveJson(STORAGE_KEY_V10_MESH_CFG, cfg);
      const top8Pins = loadJson(STORAGE_KEY_TOP8_FAVS, []);
      try {
        const resp = await fetch('/api/v10-mesh', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            pin,
            peerId: cfg.peerId,
            role: cfg.role,
            platform: 'Web / PWA',
            action: 'sync_profile',
            profile: {
              top8Pins,
              levelId: game.levelId,
              awayName: game.awayName,
              homeName: game.homeName,
              awayColor: game.awayColor,
              homeColor: game.homeColor,
            },
          }),
        });
        const data = await resp.json();
        statusText = data.ok
          ? `Pushed ${top8Pins.length} pinned tools & team colors to PIN ${pin}!`
          : data.error || 'Push failed.';
      } catch (_e) {
        statusText = 'Network offline — could not push profile.';
      }
      render();
    });

    body.querySelector('#v10-btn-pull-prof')?.addEventListener('click', async () => {
      const pin = String(body.querySelector('#v10-prof-pin')?.value || '')
        .replace(/[^0-9]/g, '')
        .slice(0, 6);
      if (!/^[0-9]{6}$/.test(pin)) {
        statusText = 'Enter a valid 6-digit numeric PIN first.';
        render();
        return;
      }
      try {
        const resp = await fetch(`/api/v10-mesh?pin=${pin}`);
        const data = await resp.json();
        if (!resp.ok || !data.syncedProfile) {
          statusText = 'No pushed profile found on that 6-digit PIN yet.';
        } else {
          const p = data.syncedProfile;
          if (Array.isArray(p.top8Pins) && p.top8Pins.length > 0) {
            saveJson(STORAGE_KEY_TOP8_FAVS, p.top8Pins);
          }
          if (opts.onApplySyncedProfile) {
            opts.onApplySyncedProfile(p);
          }
          statusText = `Pulled profile & ${p.top8Pins?.length || 0} pinned tools from PIN ${pin}!`;
        }
      } catch (_e) {
        statusText = 'Network offline — could not pull profile.';
      }
      render();
    });
  }

  render();
}

// ============================================================================
// 4. V10 ADAPTIVE SPLIT-PANE COCKPIT & GLOBAL SPOTLIGHT SEARCH (⌘K / 🔍)
// ============================================================================
export function isV10SplitCockpitEnabled() {
  return localStorage.getItem(STORAGE_KEY_V10_SPLIT_MODE) === 'on';
}

export function applyV10SplitCockpitAttribute() {
  const on = isV10SplitCockpitEnabled();
  document.documentElement.setAttribute('data-v10-split', on ? 'on' : 'off');
  return on;
}

export function toggleV10SplitCockpitMode(onNotify) {
  const next = !isV10SplitCockpitEnabled();
  localStorage.setItem(STORAGE_KEY_V10_SPLIT_MODE, next ? 'on' : 'off');
  applyV10SplitCockpitAttribute();
  if (onNotify) {
    onNotify(
      next
        ? 'V10 Adaptive Split-Pane Scoreboard enabled on wide/landscape displays'
        : 'V10 Single-Column Focus Mode enabled'
    );
  }
  return next;
}

// ============================================================================
// 5. FULL-GAME VISUAL PLAY TIMELINE SCRUBBER (NON-DESTRUCTIVE UNDO / REDO)
// ============================================================================
const v10RedoStack = [];

export function recordV10TimelineCheckpoint(game, label = '') {
  if (!game) return;
  const list = loadJson(STORAGE_KEY_V10_TIMELINE, []);
  const snap = JSON.parse(JSON.stringify(game));
  const autoLabel =
    label ||
    (Array.isArray(game.plays) && game.plays[0]?.label
      ? game.plays[0].label
      : `Q${game.period || 1} ${formatClockSec(game.clockSeconds)} • ${game.awayScore}-${game.homeScore}`);
  list.push({
    ts: Date.now(),
    label: String(autoLabel).slice(0, 80),
    score: `${game.awayScore ?? 0} – ${game.homeScore ?? 0}`,
    periodClock: `Q${game.period || 1} ${formatClockSec(game.clockSeconds)}`,
    spot: formatSpotLabel(game.fieldLength, game.ballOn, game.possession),
    downDist: `${game.down || 1} & ${game.yardsToGo || 10}`,
    state: snap,
  });
  while (list.length > 75) list.shift();
  saveJson(STORAGE_KEY_V10_TIMELINE, list);
}

export function openV10TimelineScrubberModal(game, openModal, opts = {}) {
  const body = openModal(
    'V10 Full-Game Play Timeline Scrubber',
    'Scrub across every checkpoint in the game to inspect state non-destructively or revert with Redo safety'
  );
  if (!body) return;

  let timeline = loadJson(STORAGE_KEY_V10_TIMELINE, []);
  if (timeline.length === 0) {
    recordV10TimelineCheckpoint(game, 'Current Live State');
    timeline = loadJson(STORAGE_KEY_V10_TIMELINE, []);
  }
  let scrubIdx = timeline.length - 1;

  function render() {
    const item = timeline[scrubIdx] || timeline[timeline.length - 1];
    const st = item?.state || game;

    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:15px 16px;border-radius:22px;background:rgba(15,24,36,0.9);border:1px solid rgba(252,201,52,0.3);">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
            <span style="font-size:0.72rem;font-weight:800;color:#fcc934;letter-spacing:0.08em;text-transform:uppercase;">CHECKPOINT ${scrubIdx + 1} OF ${timeline.length}</span>
            <span style="font-family:var(--font-mono);font-size:0.78rem;color:#50e39a;">${esc(item?.periodClock || '')} • ${esc(item?.downDist || '')} @ ${esc(item?.spot || '')}</span>
          </div>

          <input id="v10-timeline-range" type="range" min="0" max="${Math.max(0, timeline.length - 1)}" value="${scrubIdx}" style="width:100%;margin:12px 0 8px;accent-color:#fcc934;" />

          <div style="padding:12px 14px;border-radius:18px;background:rgba(7,12,20,0.85);border:1px solid rgba(255,255,255,0.1);">
            <div style="font-size:1.15rem;font-weight:800;font-family:var(--font-display);letter-spacing:0.02em;">
              ${esc(st.awayName || 'Away')} ${Number(st.awayScore || 0)} – ${Number(st.homeScore || 0)} ${esc(st.homeName || 'Home')}
            </div>
            <div style="margin-top:4px;font-size:0.82rem;color:#cbd5e1;">
              <strong>Event:</strong> ${esc(item?.label || 'Checkpoint')}
            </div>
          </div>

          <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:11px;">
            <button type="button" id="v10-btn-capture-now" class="secondary-btn" style="padding:8px 13px;font-size:0.78rem;font-weight:800;">+ Bookmark Current State</button>
            <button type="button" id="v10-btn-restore-snap" class="primary-btn" style="padding:8px 15px;font-size:0.78rem;font-weight:800;">Revert Scoreboard Here</button>
            ${
              v10RedoStack.length > 0
                ? `<button type="button" id="v10-btn-redo" class="secondary-btn" style="padding:8px 14px;font-size:0.78rem;font-weight:800;color:#50e39a;">Redo Forward (${v10RedoStack.length}) →</button>`
                : ''
            }
            <button type="button" id="v10-btn-clear-tl" class="secondary-btn" style="padding:8px 12px;font-size:0.76rem;">Clear Timeline</button>
          </div>
        </div>

        <div style="max-height:210px;overflow-y:auto;display:flex;flex-direction:column;gap:5px;">
          ${timeline
            .map(
              (cp, idx) => `
            <button type="button" data-v10-cp-idx="${idx}" style="text-align:left;padding:9px 13px;border-radius:16px;background:${idx === scrubIdx ? 'rgba(252,201,52,0.18)' : 'rgba(255,255,255,0.04)'};border:1px solid ${idx === scrubIdx ? 'rgba(252,201,52,0.5)' : 'rgba(255,255,255,0.08)'};color:#f1f5f9;display:flex;justify-content:space-between;gap:8px;font-size:0.79rem;">
              <span><strong>#${idx + 1}</strong> ${esc(cp.label)}</span>
              <span style="font-family:var(--font-mono);color:#fcc934;white-space:nowrap;">${esc(cp.score)} • ${esc(cp.periodClock)}</span>
            </button>`
            )
            .reverse()
            .join('')}
        </div>
      </div>
    `;

    body.querySelector('#v10-timeline-range')?.addEventListener('input', (e) => {
      scrubIdx = Number(e.target.value || 0);
      render();
    });

    body.querySelectorAll('[data-v10-cp-idx]').forEach((btn) => {
      btn.addEventListener('click', () => {
        scrubIdx = Number(btn.getAttribute('data-v10-cp-idx') || 0);
        render();
      });
    });

    body.querySelector('#v10-btn-capture-now')?.addEventListener('click', () => {
      recordV10TimelineCheckpoint(game, `Manual Bookmark • Q${game.period} ${formatClockSec(game.clockSeconds)}`);
      timeline = loadJson(STORAGE_KEY_V10_TIMELINE, []);
      scrubIdx = timeline.length - 1;
      render();
    });

    body.querySelector('#v10-btn-restore-snap')?.addEventListener('click', () => {
      const target = timeline[scrubIdx];
      if (!target?.state || !opts.onRestoreGameSnapshot) return;
      v10RedoStack.push(JSON.parse(JSON.stringify(game)));
      opts.onRestoreGameSnapshot(JSON.parse(JSON.stringify(target.state)));
      if (opts.onNotify) opts.onNotify(`Reverted to Checkpoint #${scrubIdx + 1} (Redo available)`);
      render();
    });

    body.querySelector('#v10-btn-redo')?.addEventListener('click', () => {
      if (v10RedoStack.length === 0 || !opts.onRestoreGameSnapshot) return;
      const forward = v10RedoStack.pop();
      opts.onRestoreGameSnapshot(forward);
      if (opts.onNotify) opts.onNotify('Restored forward state via V10 Redo!');
      render();
    });

    body.querySelector('#v10-btn-clear-tl')?.addEventListener('click', () => {
      saveJson(STORAGE_KEY_V10_TIMELINE, []);
      recordV10TimelineCheckpoint(game, 'Fresh Baseline');
      timeline = loadJson(STORAGE_KEY_V10_TIMELINE, []);
      scrubIdx = 0;
      render();
    });
  }

  render();
}

// ============================================================================
// 7. V10 PORTABLE FULL-SEASON ARCHIVE BUNDLE (.JSON + .CSV BACKUP & RESTORE)
// ============================================================================
export function openV10PortableArchiveModal(game, savedGames, familyRoster, openModal, opts = {}) {
  const body = openModal(
    'V10 Portable Full-Season Archive Bundle',
    'Lossless .JSON backup/restore + .CSV season summary across active game, saved games, roster & pinned tools'
  );
  if (!body) return;

  let previewBundle = null;
  let statusBanner = '';

  function buildCurrentBundle() {
    return {
      schema: 'sideline-family-v10-archive',
      version: '10.0.0',
      exportedAt: new Date().toISOString(),
      counts: {
        savedGames: Array.isArray(savedGames) ? savedGames.length : 0,
        familyRoster: Array.isArray(familyRoster) ? familyRoster.length : 0,
        playsInActiveGame: Array.isArray(game?.plays) ? game.plays.length : 0,
      },
      activeGame: game,
      savedGames: Array.isArray(savedGames) ? savedGames : [],
      familyRoster: Array.isArray(familyRoster) ? familyRoster : [],
      top8Favorites: loadJson(STORAGE_KEY_TOP8_FAVS, []),
      timeline: loadJson(STORAGE_KEY_V10_TIMELINE, []),
    };
  }

  function exportSeasonSummaryCsv() {
    const rows = [
      ['Game Title', 'Level', 'Status', 'Away Team', 'Away Score', 'Home Team', 'Home Score'],
    ];
    rows.push([
      game?.title || 'Active Game',
      game?.levelId || '',
      game?.status || 'live',
      game?.awayName || 'Away',
      game?.awayScore ?? 0,
      game?.homeName || 'Home',
      game?.homeScore ?? 0,
    ]);
    for (const g of savedGames || []) {
      rows.push([
        g.title || 'Saved Game',
        g.levelId || '',
        g.status || 'final',
        g.awayName || 'Away',
        g.awayScore ?? 0,
        g.homeName || 'Home',
        g.homeScore ?? 0,
      ]);
    }
    const csv = rows.map((r) => r.map(csvEscape).join(',')).join('\n');
    downloadBlobFile(
      `SidelineFamily_V10_Season_${new Date().toISOString().slice(0, 10)}.csv`,
      'text/csv',
      csv
    );
  }

  function render() {
    const cur = buildCurrentBundle();
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:14px 16px;border-radius:22px;background:rgba(15,24,36,0.9);border:1px solid rgba(255,255,255,0.12);">
          <div style="font-size:0.72rem;font-weight:800;color:#fcc934;letter-spacing:0.08em;text-transform:uppercase;">EXPORT PORTABLE V10 BUNDLE</div>
          <div style="margin-top:6px;font-size:0.82rem;color:#e2e8f0;">
            Active Game (${cur.counts.playsInActiveGame} plays) • <strong>${cur.counts.savedGames}</strong> Saved Games • <strong>${cur.counts.familyRoster}</strong> Roster Athletes • <strong>${cur.top8Favorites.length}</strong> Pinned Tools
          </div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:10px;">
            <button type="button" id="v10-btn-dl-json" class="primary-btn" style="padding:9px 15px;font-weight:800;">Download V10 .JSON Archive</button>
            <button type="button" id="v10-btn-dl-csv" class="secondary-btn" style="padding:9px 15px;font-weight:800;">Export Season .CSV</button>
          </div>
        </div>

        <div style="padding:14px 16px;border-radius:22px;background:rgba(12,21,30,0.9);border:1px solid rgba(56,189,248,0.28);">
          <div style="font-size:0.72rem;font-weight:800;color:#38bdf8;letter-spacing:0.08em;text-transform:uppercase;">RESTORE OR MERGE V10 .JSON BUNDLE</div>
          <input id="v10-inp-file" type="file" accept=".json,application/json" style="margin-top:8px;font-size:0.8rem;color:#cbd5e1;" />
          ${
            statusBanner
              ? `<div style="margin-top:8px;font-size:0.8rem;color:#50e39a;font-weight:700;">${esc(statusBanner)}</div>`
              : ''
          }
          ${
            previewBundle
              ? `<div style="margin-top:10px;padding:11px 13px;border-radius:16px;background:rgba(255,255,255,0.05);">
                  <div style="font-size:0.81rem;color:#f8fafc;">
                    Ready to restore: <strong>${previewBundle.savedGames?.length || 0}</strong> saved games, <strong>${previewBundle.familyRoster?.length || 0}</strong> athletes, active matchup <strong>${esc(previewBundle.activeGame?.awayName || 'Away')} @ ${esc(previewBundle.activeGame?.homeName || 'Home')}</strong>.
                  </div>
                  <button type="button" id="v10-btn-apply-restore" class="primary-btn" style="margin-top:8px;padding:8px 15px;font-weight:800;">Confirm Restore into App</button>
                </div>`
              : ''
          }
        </div>
      </div>
    `;

    body.querySelector('#v10-btn-dl-json')?.addEventListener('click', () => {
      const json = JSON.stringify(buildCurrentBundle(), null, 2);
      downloadBlobFile(
        `SidelineFamily_V10_Archive_${new Date().toISOString().slice(0, 10)}.json`,
        'application/json',
        json
      );
      if (opts.onNotify) opts.onNotify('Downloaded V10 Portable Season Archive .JSON!');
    });

    body.querySelector('#v10-btn-dl-csv')?.addEventListener('click', () => {
      exportSeasonSummaryCsv();
      if (opts.onNotify) opts.onNotify('Exported V10 Season Summary .CSV!');
    });

    body.querySelector('#v10-inp-file')?.addEventListener('change', (ev) => {
      const file = ev.target.files?.[0];
      if (!file) return;
      const reader = new FileReader();
      reader.onload = () => {
        try {
          const parsed = JSON.parse(String(reader.result || '{}'));
          if (!parsed || typeof parsed !== 'object' || (!parsed.activeGame && !parsed.savedGames)) {
            statusBanner = 'Invalid archive file — expected Sideline Family V10 .JSON bundle.';
            previewBundle = null;
          } else {
            previewBundle = parsed;
            statusBanner = `Validated V10 archive (${parsed.version || 'v10'})`;
          }
        } catch (_err) {
          statusBanner = 'Could not parse JSON file.';
          previewBundle = null;
        }
        render();
      };
      reader.readAsText(file);
    });

    body.querySelector('#v10-btn-apply-restore')?.addEventListener('click', () => {
      if (!previewBundle) return;
      if (Array.isArray(previewBundle.top8Favorites) && previewBundle.top8Favorites.length > 0) {
        saveJson(STORAGE_KEY_TOP8_FAVS, previewBundle.top8Favorites.slice(0, 8));
      }
      if (Array.isArray(previewBundle.timeline)) {
        saveJson(STORAGE_KEY_V10_TIMELINE, previewBundle.timeline.slice(-75));
      }
      if (opts.onApplyArchiveRestore) {
        opts.onApplyArchiveRestore(previewBundle);
      }
      statusBanner = 'Archive restored cleanly!';
      previewBundle = null;
      render();
    });
  }

  render();
}
