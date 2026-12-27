// Sideline Family V6.0 Next-Gen Major Architecture (Wave 14 — All 11 Pillars):
// 1. Role-Adaptive Persona Workspace Modes (All Pro | Family Fan | Head Coach | Referee Official)
// 2. Multi-Season Athlete Career & Recruiting Portfolio Vault (?athlete=XXXXXX + /api/athlete-vault)
// 3. Live Sideline Video Scorebug Broadcast Studio (Real-Time Burned-In ESPN Scorebug Camera Recorder)
// 4. Dual-WristWatch / Phone Referee Officiating Crew Sync Console (/api/ref-crew-sync)
// 5. Club / League Commissioner Portal (?league_hub=XXXXXX + /api/league-commissioner)
// 6. Smart Halftime Locker-Room Adjustment Assistant (1st-Half Self-Scout from 100% real data)
// 7. Full-Screen Sideline Signal Flash-Card & No-Huddle Code-Word Encoder + QB Legend PNG
// 8. "Tale of the Tape" Head-to-Head Player Comparison Lab (Live ESPN NFL/NCAA & Family Roster)
// 9. CDC HEADS UP Concussion Screener & Live Heat-Index Hydration Break Advisor
// 10. Individual Athlete Postgame "Ride-Home" Stat & Lineman Recognition Slip (1080x1350 PNG + SMS)
// 11. Stadium Dead-Zone Offline Sync Queue & Auto-Replay Engine
// Strictly zero artificial/pre-filled fallback stats or automatic Google Calendar writes.

import { getLevelById } from './presets.js';
import { loadWebWristbandPlaybook, renderQrSvgMarkup } from './overachieverSuite.js';
import { loadWebCombineRecords } from './wave6Suite.js';

const PERSONA_STORAGE_KEY = 'sideline_v6_persona_mode_v1';
const DEADZONE_QUEUE_KEY = 'sideline_v6_deadzone_queue_v1';
const ATHLETE_VAULT_CFG_KEY = 'sideline_v6_athlete_vault_cfg_v1';
const LEAGUE_PORTAL_CFG_KEY = 'sideline_v6_league_portal_cfg_v1';
const REF_SYNC_CFG_KEY = 'sideline_v6_ref_crew_cfg_v1';
const SIGNAL_CARDS_KEY = 'sideline_v6_signal_encoder_v1';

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

function randomAlphaCode(len = 6) {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  let out = '';
  for (let i = 0; i < len; i++) out += chars[Math.floor(Math.random() * chars.length)];
  return out;
}

function randomNumericPin6() {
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
// 11. STADIUM DEAD-ZONE OFFLINE SYNC QUEUE & AUTO-REPLAY ENGINE
// ============================================================================

export function getDeadZoneQueue() {
  try {
    const arr = JSON.parse(localStorage.getItem(DEADZONE_QUEUE_KEY) || '[]');
    return Array.isArray(arr) ? arr : [];
  } catch {
    return [];
  }
}

function saveDeadZoneQueue(list) {
  try {
    localStorage.setItem(DEADZONE_QUEUE_KEY, JSON.stringify((list || []).slice(-100)));
  } catch {
    // ignore quota
  }
  updateDeadZoneBadgeDom();
}

export function updateDeadZoneBadgeDom(justSynced = false) {
  if (typeof document === 'undefined') return;
  const pill = document.getElementById('btn-v6-deadzone-pill');
  if (!pill) return;
  const q = getDeadZoneQueue();
  if (q.length > 0) {
    pill.classList.remove('hidden');
    pill.textContent = `Offline Queue (${q.length})`;
    pill.style.borderColor = '#FCC934';
    pill.style.color = '#FCC934';
  } else if (justSynced) {
    pill.classList.remove('hidden');
    pill.textContent = 'Queue Synced';
    pill.style.borderColor = '#50E39A';
    pill.style.color = '#50E39A';
    setTimeout(() => updateDeadZoneBadgeDom(false), 3500);
  } else {
    pill.classList.add('hidden');
  }
}

export async function postWithDeadZoneQueue(url, payload, label = 'Sideline Sync') {
  try {
    const resp = await fetch(url, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    });
    if (!resp.ok) {
      const errData = await resp.json().catch(() => ({}));
      throw new Error(errData?.error || `HTTP ${resp.status}`);
    }
    return { ok: true, queued: false, data: await resp.json() };
  } catch (err) {
    // Network/offline error -> queue for automatic dead-zone replay
    const isHttp4xx = err instanceof Error && /HTTP 4\d\d|belongs to another|required/i.test(err.message);
    if (isHttp4xx) {
      throw err;
    }
    const next = [
      ...getDeadZoneQueue(),
      {
        id: `dz_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
        url,
        payload,
        label,
        queuedAt: new Date().toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' }),
      },
    ];
    saveDeadZoneQueue(next);
    return { ok: false, queued: true, data: null };
  }
}

export async function flushDeadZoneQueue(onNotify) {
  const q = getDeadZoneQueue();
  if (q.length === 0) return 0;
  const remaining = [];
  let flushed = 0;
  for (const item of q) {
    try {
      const r = await fetch(item.url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(item.payload),
      });
      if (r.ok || (r.status >= 400 && r.status < 500)) {
        flushed += 1;
      } else {
        remaining.push(item);
      }
    } catch {
      remaining.push(item);
    }
  }
  saveDeadZoneQueue(remaining);
  if (flushed > 0 && remaining.length === 0) {
    updateDeadZoneBadgeDom(true);
    onNotify?.(`Auto-synced ${flushed} queued dead-zone update${flushed === 1 ? '' : 's'}!`);
  }
  return flushed;
}

export function initDeadZoneAutoFlush(onNotify) {
  if (typeof window === 'undefined') return;
  updateDeadZoneBadgeDom();
  window.addEventListener('online', () => {
    flushDeadZoneQueue(onNotify);
  });
  setInterval(() => {
    if (typeof navigator === 'undefined' || navigator.onLine !== false) {
      flushDeadZoneQueue(onNotify);
    }
  }, 20000);
}

export function openDeadZoneQueueModal(openModal, onNotify) {
  const render = () => {
    const q = getDeadZoneQueue();
    const online = typeof navigator === 'undefined' || navigator.onLine !== false;
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:12px;border-radius:12px;background:rgba(15,23,34,0.92);border:1px solid ${
          q.length > 0 ? '#fcc934' : '#50e39a'
        };display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div>
            <div style="font-size:0.74rem;font-weight:800;color:#fcc934;text-transform:uppercase;">
              STADIUM DEAD-ZONE OFFLINE QUEUE &bull; ${online ? 'CONNECTION ONLINE' : 'OFFLINE MODE'}
            </div>
            <div style="font-size:0.95rem;font-weight:800;color:#fff;margin-top:2px;">
              ${q.length === 0 ? '0 pending items — all cloud updates synced' : `${q.length} update${q.length === 1 ? '' : 's'} queued safely on-device`}
            </div>
          </div>
          <div style="display:flex;gap:8px;">
            <button id="btn-v6-dz-flush" type="button" class="primary-btn">Replay Queue Now</button>
            ${q.length > 0 ? `<button id="btn-v6-dz-clear" type="button" class="secondary-btn">Clear</button>` : ''}
          </div>
        </div>
        ${
          q.length === 0
            ? `<div style="font-size:0.82rem;color:var(--text-muted);">Whenever cell signal drops in metal bleachers, League Portal scores, Athlete Vault updates, Press-Box taps, and Referee Crew signals queue here automatically and replay in order once LTE/Wi-Fi returns.</div>`
            : q
                .map(
                  (it) => `
                  <div style="padding:9px 11px;border-radius:9px;background:rgba(255,255,255,0.04);display:flex;justify-content:space-between;align-items:center;">
                    <span style="font-weight:700;font-size:0.83rem;color:#fff;">${esc(it.label)}</span>
                    <span style="font-size:0.75rem;color:#fcc934;">Queued ${esc(it.queuedAt)}</span>
                  </div>`
                )
                .join('')
        }
      </div>
    `;
    openModal('Stadium Dead-Zone Offline Sync Queue', 'Zero Lost Snaps in Packed Bleachers', html);
    document.getElementById('btn-v6-dz-flush')?.addEventListener('click', async () => {
      await flushDeadZoneQueue(onNotify);
      render();
    });
    document.getElementById('btn-v6-dz-clear')?.addEventListener('click', () => {
      saveDeadZoneQueue([]);
      render();
    });
  };
  render();
}

// ============================================================================
// 1. ROLE-ADAPTIVE PERSONA WORKSPACE MODES (ALL PRO | FAMILY | COACH | REFEREE)
// ============================================================================

export function getActivePersonaMode() {
  try {
    const v = localStorage.getItem(PERSONA_STORAGE_KEY) || 'all';
    return ['all', 'family', 'coach', 'referee'].includes(v) ? v : 'all';
  } catch {
    return 'all';
  }
}

export function setActivePersonaMode(mode) {
  const clean = ['all', 'family', 'coach', 'referee'].includes(mode) ? mode : 'all';
  try {
    localStorage.setItem(PERSONA_STORAGE_KEY, clean);
  } catch {
    // ignore
  }
  return clean;
}

export function renderV6PersonaQuickDock(handlers = {}) {
  const host = document.getElementById('v6-persona-dock-host');
  if (!host) return;
  const mode = getActivePersonaMode();

  const docks = {
    all: [
      { id: 'giant_downbox', label: 'Giant 1•2•3•4 Down-Box' },
      { id: 'sub_buzzer', label: 'Sub Rotation Buzzer' },
      { id: 'penalty_spot_calc', label: 'Penalty Spot Calc' },
      { id: 'practice_attendance', label: 'Practice Roll Call' },
      { id: 'marathon_battery', label: '⚡ Marathon OLED' },
      { id: 'aed_card', label: '🚨 AED & 911 Card' },
    ],
    family: [
      { id: 'fav_team_haptics', label: '★ Team Red-Zone Buzz' },
      { id: 'parent_carpool', label: 'Parent Carpool' },
      { id: 'friday_bulletin', label: 'Friday Bulletin' },
      { id: 'marathon_battery', label: '⚡ Marathon OLED' },
      { id: 'multi_kid', label: 'My Athletes Switcher' },
      { id: 'aed_card', label: '🚨 AED & 911 Card' },
    ],
    coach: [
      { id: 'sub_buzzer', label: 'Sub Rotation Buzzer' },
      { id: 'glove_rush_pass', label: 'Glove Rush/Pass' },
      { id: 'timeout_huddle', label: '60s/30s Timeout' },
      { id: 'practice_attendance', label: 'Practice Roll Call' },
      { id: 'medical_rtp', label: 'Medical RTP Holds' },
      { id: 'oline_trench', label: 'O-Line Trench Grade' },
    ],
    referee: [
      { id: 'giant_downbox', label: 'Giant 1•2•3•4 Down-Box' },
      { id: 'penalty_spot_calc', label: 'Penalty Spot Calc' },
      { id: 'timeout_huddle', label: '60s/30s Timeout' },
      { id: 'runoff_advisor', label: '10s Runoff & 0:00' },
      { id: 'mercy_clock', label: 'Mercy / Running Clock' },
      { id: 'lightning_delay', label: '⚡ 30m Delay Timer' },
    ],
  };

  const modes = [
    ['all', 'V8.3 All-Pro'],
    ['family', 'Family Fan'],
    ['coach', 'Head Coach'],
    ['referee', 'Referee'],
  ];

  host.innerHTML = `
    <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;padding:7px 10px;margin:0 0 8px;border-radius:12px;background:rgba(13,21,32,0.88);border:1px solid rgba(255,255,255,0.09);">
      <div style="display:flex;gap:5px;align-items:center;flex-wrap:wrap;">
        <span style="font-size:0.68rem;font-weight:900;letter-spacing:0.1em;color:#fcc934;text-transform:uppercase;margin-right:2px;">V8.3 MODE:</span>
        ${modes
          .map(
            ([mKey, mLbl]) => `
            <button type="button" data-v6-persona="${mKey}" style="padding:4px 9px;border-radius:999px;font-size:0.74rem;font-weight:800;cursor:pointer;border:1px solid ${
              mode === mKey ? '#fcc934' : 'rgba(255,255,255,0.14)'
            };background:${mode === mKey ? '#fcc934' : 'rgba(255,255,255,0.05)'};color:${
              mode === mKey ? '#10161e' : '#dce6f2'
            };">${esc(mLbl)}</button>`
          )
          .join('')}
      </div>
      <div style="display:flex;gap:6px;align-items:center;flex-wrap:wrap;">
        ${(docks[mode] || docks.all)
          .map(
            (act) => `
            <button type="button" data-v6-dock-act="${act.id}" class="photo-glass-btn" style="padding:4px 10px;font-size:0.74rem;">${esc(act.label)}</button>`
          )
          .join('')}
        <button id="btn-v6-deadzone-pill" type="button" class="photo-glass-btn hidden" style="padding:4px 10px;font-size:0.73rem;">Offline Queue</button>
      </div>
    </div>
  `;

  updateDeadZoneBadgeDom();

  host.querySelectorAll('[data-v6-persona]').forEach((btn) => {
    btn.addEventListener('click', () => {
      setActivePersonaMode(btn.getAttribute('data-v6-persona') || 'all');
      renderV6PersonaQuickDock(handlers);
    });
  });

  host.querySelectorAll('[data-v6-dock-act]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const act = btn.getAttribute('data-v6-dock-act');
      if (act && typeof handlers[act] === 'function') handlers[act]();
    });
  });

  document.getElementById('btn-v6-deadzone-pill')?.addEventListener('click', () => {
    handlers.deadzone?.();
  });
}

// ============================================================================
// 2. MULTI-SEASON ATHLETE CAREER & RECRUITING PORTFOLIO VAULT (?athlete=XXXXXX)
// ============================================================================

function computeRealCareerStatsForAthlete(athleteName, activeGame, savedGames = []) {
  const clean = String(athleteName || '').trim().toLowerCase();
  if (!clean) return { gamesLogged: 0, careerTouchdowns: 0, careerPoints: 0, careerPlaysInvolved: 0, seasons: [] };

  const allGames = [activeGame, ...(Array.isArray(savedGames) ? savedGames : [])].filter(Boolean);
  const seenIds = new Set();
  const byYear = new Map();
  let gamesLogged = 0;
  let careerTouchdowns = 0;
  let careerPoints = 0;
  let careerPlaysInvolved = 0;

  for (const g of allGames) {
    const gId = String(g.cloudId || g.id || g.title || Math.random());
    if (seenIds.has(gId)) continue;
    seenIds.add(gId);
    const plays = Array.isArray(g.plays) ? g.plays : [];
    const matching = plays.filter((pl) => String(pl?.player || '').toLowerCase().includes(clean));
    if (matching.length === 0) continue;

    gamesLogged += 1;
    const yr = String(g.updatedAt || g.createdAt || new Date().getFullYear()).slice(0, 4) || 'Current';
    if (!byYear.has(yr)) byYear.set(yr, { label: `${yr} Season`, games: 0, tds: 0, pts: 0 });
    const bucket = byYear.get(yr);
    bucket.games += 1;

    for (const pl of matching) {
      careerPlaysInvolved += 1;
      const pts = Number(pl.points || 0);
      if (pts > 0) {
        careerPoints += pts;
        bucket.pts += pts;
      }
      if (pts >= 6 || /touchdown|\btd\b/i.test(String(pl.label || ''))) {
        careerTouchdowns += 1;
        bucket.tds += 1;
      }
    }
  }

  // Real Combine 40-yard best
  let combineBest40 = '';
  try {
    const recs = loadWebCombineRecords() || [];
    const athleteCombines = recs
      .filter((r) => String(r?.athlete || r?.name || '').toLowerCase().includes(clean) && Number(r?.fortySec || r?.timeSec) > 0)
      .map((r) => Number(r.fortySec || r.timeSec));
    if (athleteCombines.length > 0) {
      combineBest40 = `${Math.min(...athleteCombines).toFixed(2)}s`;
    }
  } catch {
    // ignore
  }

  return {
    gamesLogged,
    careerTouchdowns,
    careerPoints,
    careerPlaysInvolved,
    combineBest40,
    seasons: [...byYear.values()],
  };
}

export function openAthleteCareerVaultModal(game, savedGames, familyRoster, openModal, callbacks = {}) {
  let cfg;
  try {
    cfg = JSON.parse(localStorage.getItem(ATHLETE_VAULT_CFG_KEY) || '{}');
  } catch {
    cfg = {};
  }
  if (!cfg.code) cfg.code = randomAlphaCode(6);
  if (!cfg.writeToken) cfg.writeToken = `av_${randomAlphaCode(14)}`;

  const roster = Array.isArray(familyRoster) ? familyRoster : [];
  let selectedName = cfg.name || roster[0]?.name || '';
  let lookupResult = null;

  const renderModal = () => {
    const matchedPlayer = roster.find((p) => p.name === selectedName);
    const stats = computeRealCareerStatsForAthlete(selectedName, game, savedGames);
    const shareUrl = `${window.location.origin}/?athlete=${encodeURIComponent(cfg.code)}`;

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(175px,1fr));gap:8px;background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);border-radius:12px;padding:12px;">
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.75rem;font-weight:800;color:#fcc934;">
            <span>SELECT ROSTER ATHLETE</span>
            <input id="inp-v6-av-name" type="text" list="dl-v6-av-roster" value="${esc(selectedName)}" placeholder="Athlete Full Name" style="padding:8px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);" />
            <datalist id="dl-v6-av-roster">
              ${roster.map((p) => `<option value="${esc(p.name)}"></option>`).join('')}
            </datalist>
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.75rem;font-weight:700;">
            <span>Jersey &amp; Position</span>
            <input id="inp-v6-av-pos" type="text" value="${esc(cfg.posOverride || (matchedPlayer ? `#${matchedPlayer.jersey || ''} ${matchedPlayer.position || 'ATH'}`.trim() : ''))}" placeholder="#12 QB / FS" style="padding:8px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);" />
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.75rem;font-weight:700;">
            <span>School / Club &amp; Class Year</span>
            <input id="inp-v6-av-school" type="text" value="${esc(cfg.schoolOrClub || '')}" placeholder="Class of 2029 • Varsity" style="padding:8px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);" />
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.75rem;font-weight:700;">
            <span>Ht / Wt &amp; GPA (Optional)</span>
            <input id="inp-v6-av-acad" type="text" value="${esc(cfg.acad || '')}" placeholder="5'11 175 lbs • 3.8 GPA" style="padding:8px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);" />
          </label>
        </div>

        <!-- Real Multi-Season Computed Career Totals -->
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(125px,1fr));gap:8px;">
          ${[
            ['GAMES LOGGED', stats.gamesLogged || '0'],
            ['CAREER TDS', stats.careerTouchdowns || '0'],
            ['CAREER PTS', stats.careerPoints || '0'],
            ['VERIFIED 40-YD', stats.combineBest40 || '—'],
          ]
            .map(
              ([k, v]) => `
              <div style="padding:11px;border-radius:11px;background:rgba(15,23,34,0.92);border:1px solid rgba(252,201,52,0.3);text-align:center;">
                <div style="font-size:0.7rem;font-weight:800;color:#93a5b8;">${esc(k)}</div>
                <div style="font-size:1.45rem;font-weight:900;color:#fcc934;margin-top:3px;">${esc(v)}</div>
              </div>`
            )
            .join('')}
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;justify-content:space-between;background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);border-radius:12px;padding:12px;">
          <div style="display:flex;align-items:center;gap:12px;flex-wrap:wrap;">
            <div style="background:#fff;padding:7px;border-radius:8px;">${renderQrSvgMarkup(shareUrl, 96)}</div>
            <div>
              <div style="font-size:0.74rem;font-weight:800;color:#50e39a;">PUBLIC RECRUITING / VARSITY VAULT LINK</div>
              <div style="font-size:0.82rem;color:#fff;font-weight:800;margin-top:2px;">Code: ${esc(cfg.code)}</div>
              <div style="font-size:0.75rem;color:#93a5b8;word-break:break-all;">${esc(shareUrl)}</div>
            </div>
          </div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            <button id="btn-v6-av-publish" type="button" class="primary-btn">Publish Profile Link</button>
            <button id="btn-v6-av-png" type="button" class="secondary-btn">Export Dossier .PNG</button>
          </div>
        </div>

        <!-- Lookup Any Athlete Vault Code -->
        <div style="display:flex;gap:8px;">
          <input id="inp-v6-av-lookup" type="text" maxlength="12" placeholder="View shared Athlete Vault code..." style="flex:1;padding:8px 10px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);text-transform:uppercase;" />
          <button id="btn-v6-av-lookup" type="button" class="secondary-btn">Load Profile</button>
        </div>
        ${
          lookupResult
            ? `<div style="padding:12px;border-radius:12px;background:rgba(80,227,154,0.1);border:1px solid #50e39a;font-size:0.83rem;color:#fff;">
                <strong>${esc(lookupResult.name)}</strong> (${esc(lookupResult.position)}) &bull; ${esc(lookupResult.schoolOrClub || 'Varsity Athlete')}<br/>
                Games: ${lookupResult.gamesLogged} &bull; Career TDs: ${lookupResult.careerTouchdowns} &bull; Career Pts: ${lookupResult.careerPoints} &bull; 40-Yd: ${esc(lookupResult.combineBest40 || '—')}
              </div>`
            : ''
        }
      </div>
    `;

    openModal('Multi-Season Athlete Career & Recruiting Vault', '100% Real Cumulative Saved-Game & Combine Portfolio', html);

    const syncCfg = () => {
      selectedName = (document.getElementById('inp-v6-av-name')?.value || '').trim();
      cfg.name = selectedName;
      cfg.posOverride = (document.getElementById('inp-v6-av-pos')?.value || '').trim();
      cfg.schoolOrClub = (document.getElementById('inp-v6-av-school')?.value || '').trim();
      cfg.acad = (document.getElementById('inp-v6-av-acad')?.value || '').trim();
      try {
        localStorage.setItem(ATHLETE_VAULT_CFG_KEY, JSON.stringify(cfg));
      } catch {
        // ignore
      }
    };

    document.getElementById('inp-v6-av-name')?.addEventListener('change', () => {
      syncCfg();
      renderModal();
    });

    document.getElementById('btn-v6-av-publish')?.addEventListener('click', async () => {
      syncCfg();
      if (!selectedName) {
        callbacks.onNotify?.('Enter or select an athlete name first.');
        return;
      }
      const curStats = computeRealCareerStatsForAthlete(selectedName, game, savedGames);
      try {
        const res = await postWithDeadZoneQueue(
          '/api/athlete-vault',
          {
            code: cfg.code,
            writeToken: cfg.writeToken,
            profile: {
              name: selectedName,
              position: cfg.posOverride || 'ATH',
              schoolOrClub: cfg.schoolOrClub,
              heightWeight: cfg.acad,
              combineBest40: curStats.combineBest40,
              gamesLogged: curStats.gamesLogged,
              careerTouchdowns: curStats.careerTouchdowns,
              careerPoints: curStats.careerPoints,
              careerPlaysInvolved: curStats.careerPlaysInvolved,
              seasons: curStats.seasons,
            },
          },
          `Athlete Vault (${selectedName})`
        );
        if (res.queued) {
          callbacks.onNotify?.('Offline in stadium — Athlete Vault queued for automatic sync!');
        } else {
          callbacks.onNotify?.(`Published Athlete Career Vault (${cfg.code})!`);
        }
      } catch (err) {
        callbacks.onNotify?.(err instanceof Error ? err.message : 'Unable to publish profile');
      }
    });

    document.getElementById('btn-v6-av-png')?.addEventListener('click', () => {
      syncCfg();
      const curStats = computeRealCareerStatsForAthlete(selectedName || 'Varsity Athlete', game, savedGames);
      const c = document.createElement('canvas');
      c.width = 1080;
      c.height = 1350;
      const ctx = c.getContext('2d');
      ctx.fillStyle = '#070D15';
      ctx.fillRect(0, 0, c.width, c.height);
      ctx.fillStyle = '#FCC934';
      ctx.fillRect(64, 68, 150, 8);
      ctx.font = '900 26px system-ui, sans-serif';
      ctx.fillText('SIDELINE FAMILY V6.0  •  CAREER RECRUITING PORTFOLIO', 64, 118);

      ctx.fillStyle = '#FFFFFF';
      ctx.font = '900 66px system-ui, sans-serif';
      ctx.fillText((selectedName || 'Athlete').slice(0, 22), 64, 212);
      ctx.fillStyle = '#50E39A';
      ctx.font = '800 30px system-ui, sans-serif';
      ctx.fillText([cfg.posOverride, cfg.schoolOrClub, cfg.acad].filter(Boolean).join('  •  ') || 'Verified Sideline Game Log', 64, 264);

      const boxes = [
        ['GAMES LOGGED', String(curStats.gamesLogged)],
        ['CAREER TOUCHDOWNS', String(curStats.careerTouchdowns)],
        ['CAREER POINTS', String(curStats.careerPoints)],
        ['VERIFIED 40-YD', curStats.combineBest40 || '—'],
      ];
      boxes.forEach(([lbl, val], idx) => {
        const bx = 64 + (idx % 2) * 486;
        const by = 330 + Math.floor(idx / 2) * 230;
        ctx.fillStyle = '#101B29';
        ctx.fillRect(bx, by, 460, 200);
        ctx.fillStyle = '#93A5B8';
        ctx.font = '800 22px system-ui, sans-serif';
        ctx.fillText(lbl, bx + 28, by + 54);
        ctx.fillStyle = '#FCC934';
        ctx.font = '900 74px system-ui, sans-serif';
        ctx.fillText(val, bx + 28, by + 150);
      });

      ctx.fillStyle = '#93A5B8';
      ctx.font = '700 24px system-ui, sans-serif';
      ctx.fillText(`Live Career Vault: sideline-family.cloud.run/?athlete=${cfg.code}`, 64, 1270);

      downloadCanvasPng(c, `SidelineFamily-CareerVault-${(selectedName || 'Athlete').replace(/\s+/g, '')}.png`, () => {
        callbacks.onNotify?.('Exported Athlete Career Recruiting Dossier PNG!');
      });
    });

    document.getElementById('btn-v6-av-lookup')?.addEventListener('click', async () => {
      const code = (document.getElementById('inp-v6-av-lookup')?.value || '').trim().toUpperCase();
      if (!code) return;
      try {
        const r = await fetch(`/api/athlete-vault?code=${encodeURIComponent(code)}`);
        const d = await r.json();
        if (!r.ok) throw new Error(d?.error || 'Code not found');
        lookupResult = d.profile;
        renderModal();
      } catch (err) {
        callbacks.onNotify?.(err instanceof Error ? err.message : 'Profile not found');
      }
    });
  };

  renderModal();
}

// ============================================================================
// 3. LIVE SIDELINE VIDEO SCOREBUG BROADCAST STUDIO (BURNED-IN CAMERA RECORDER)
// ============================================================================

export function openLiveVideoScorebugStudioModal(game, openModal, callbacks = {}) {
  let mediaStream = null;
  let recorder = null;
  let chunks = [];
  let animId = null;
  let isRecording = false;

  const stopEverything = () => {
    if (animId) cancelAnimationFrame(animId);
    animId = null;
    if (recorder && recorder.state !== 'inactive') {
      try {
        recorder.stop();
      } catch {
        // ignore
      }
    }
    if (mediaStream) {
      mediaStream.getTracks().forEach((t) => t.stop());
      mediaStream = null;
    }
  };

  const html = `
    <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
      <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
        <div style="font-size:0.81rem;color:var(--text-muted);">
          Burns the live ESPN-style Scorebug, Game Clock &amp; Down-and-Distance directly onto 720p sideline video clips!
        </div>
        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button id="btn-v6-cam-start" type="button" class="primary-btn">Connect Camera</button>
          <button id="btn-v6-cam-rec" type="button" class="primary-btn" style="background:#ff3b4e;color:#fff;">&#9679; Record Clip</button>
          <button id="btn-v6-cam-snap" type="button" class="secondary-btn">Snap Photo .PNG</button>
        </div>
      </div>

      <div style="position:relative;width:100%;aspect-ratio:16/9;border-radius:14px;overflow:hidden;background:#05080c;border:1px solid rgba(255,255,255,0.16);">
        <video id="v6-cam-raw-video" playsinline muted autoplay style="display:none;"></video>
        <canvas id="v6-cam-composite-canvas" width="1280" height="720" style="width:100%;height:100%;display:block;object-fit:contain;"></canvas>
      </div>
      <div id="v6-cam-status" style="font-size:0.8rem;color:#fcc934;font-weight:700;">
        Ready — tap "Connect Camera" for live rear lens, or record turf broadcast graphic directly.
      </div>
    </div>
  `;

  openModal('Live Sideline Video Scorebug Broadcast Studio', `${game?.awayName || 'Away'} vs ${game?.homeName || 'Home'}`, html);

  const videoEl = document.getElementById('v6-cam-raw-video');
  const canvas = document.getElementById('v6-cam-composite-canvas');
  const statusEl = document.getElementById('v6-cam-status');
  const recBtn = document.getElementById('btn-v6-cam-rec');
  if (!canvas || !videoEl) return;
  const ctx = canvas.getContext('2d');

  const drawCompositeFrame = () => {
    const modalBackdrop = document.getElementById('modal-overachiever');
    if (!modalBackdrop || modalBackdrop.classList.contains('hidden')) {
      stopEverything();
      return;
    }

    const W = canvas.width;
    const H = canvas.height;
    if (mediaStream && videoEl.readyState >= 2 && videoEl.videoWidth > 0) {
      const scale = Math.max(W / videoEl.videoWidth, H / videoEl.videoHeight);
      const dw = videoEl.videoWidth * scale;
      const dh = videoEl.videoHeight * scale;
      ctx.drawImage(videoEl, (W - dw) / 2, (H - dh) / 2, dw, dh);
    } else {
      ctx.fillStyle = '#091B13';
      ctx.fillRect(0, 0, W, H);
      ctx.strokeStyle = 'rgba(255,255,255,0.1)';
      ctx.lineWidth = 2;
      for (let x = 128; x < W; x += 128) {
        ctx.beginPath();
        ctx.moveTo(x, 0);
        ctx.lineTo(x, H);
        ctx.stroke();
      }
    }

    // Burned-in Lower-Third ESPN-style Broadcast Scorebug
    const bugX = 48;
    const bugY = H - 108;
    const bugW = W - 96;
    const bugH = 74;
    ctx.fillStyle = 'rgba(7, 11, 16, 0.9)';
    ctx.fillRect(bugX, bugY, bugW, bugH);

    const awayHex = /^#[0-9A-Fa-f]{6}$/.test(game?.awayColor || '') ? game.awayColor : '#C44D21';
    const homeHex = /^#[0-9A-Fa-f]{6}$/.test(game?.homeColor || '') ? game.homeColor : '#1B5E3A';

    ctx.fillStyle = awayHex;
    ctx.fillRect(bugX, bugY, 14, bugH);
    ctx.font = '900 30px system-ui, sans-serif';
    ctx.fillStyle = '#FFFFFF';
    ctx.fillText(`${(game?.awayName || 'AWAY').slice(0, 14).toUpperCase()}`, bugX + 28, bugY + 47);
    ctx.fillStyle = '#FCC934';
    ctx.font = '900 40px system-ui, sans-serif';
    ctx.fillText(String(game?.awayScore ?? 0), bugX + 310, bugY + 50);

    ctx.fillStyle = homeHex;
    ctx.fillRect(bugX + 390, bugY, 14, bugH);
    ctx.fillStyle = '#FFFFFF';
    ctx.font = '900 30px system-ui, sans-serif';
    ctx.fillText(`${(game?.homeName || 'HOME').slice(0, 14).toUpperCase()}`, bugX + 418, bugY + 47);
    ctx.fillStyle = '#FCC934';
    ctx.font = '900 40px system-ui, sans-serif';
    ctx.fillText(String(game?.homeScore ?? 0), bugX + 700, bugY + 50);

    const clkSec = Math.max(0, Number(game?.clockSeconds ?? 0));
    const clkTxt = `${Math.floor(clkSec / 60)}:${String(clkSec % 60).padStart(2, '0')}`;
    const downNames = ['1ST', '2ND', '3RD', '4TH'];
    const dStr = `${downNames[clamp((game?.down || 1) - 1, 0, 3)]} & ${game?.toGo || 10}`;

    ctx.textAlign = 'right';
    ctx.fillStyle = '#50E39A';
    ctx.font = '800 24px monospace';
    ctx.fillText(`P${game?.period || 1} ${clkTxt}  •  ${dStr}`, bugX + bugW - 26, bugY + 46);
    ctx.textAlign = 'left';

    animId = requestAnimationFrame(drawCompositeFrame);
  };
  drawCompositeFrame();

  document.getElementById('btn-v6-cam-start')?.addEventListener('click', async () => {
    if (!navigator.mediaDevices?.getUserMedia) {
      if (statusEl) statusEl.textContent = 'Camera API unavailable in this browser context — turf overlay active.';
      return;
    }
    try {
      mediaStream = await navigator.mediaDevices.getUserMedia({
        video: { facingMode: { ideal: 'environment' }, width: { ideal: 1280 }, height: { ideal: 720 } },
        audio: true,
      });
      videoEl.srcObject = mediaStream;
      await videoEl.play();
      if (statusEl) statusEl.textContent = 'Live Camera Connected with 30fps Burned-In Scorebug!';
    } catch {
      if (statusEl) statusEl.textContent = 'Camera permission declined — recording clean broadcast scorebug slate.';
    }
  });

  recBtn?.addEventListener('click', () => {
    if (typeof MediaRecorder === 'undefined') {
      callbacks.onNotify?.('MediaRecorder not supported on this browser — use Snap Photo .PNG.');
      return;
    }
    if (!isRecording) {
      const canvasStream = canvas.captureStream(30);
      if (mediaStream) {
        mediaStream.getAudioTracks().forEach((at) => canvasStream.addTrack(at));
      }
      chunks = [];
      const mime = MediaRecorder.isTypeSupported('video/webm;codecs=vp9')
        ? 'video/webm;codecs=vp9'
        : 'video/webm';
      recorder = new MediaRecorder(canvasStream, { mimeType: mime });
      recorder.ondataavailable = (e) => {
        if (e.data && e.data.size > 0) chunks.push(e.data);
      };
      recorder.onstop = () => {
        const blob = new Blob(chunks, { type: 'video/webm' });
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `SidelineFamily-BroadcastClip-${Date.now()}.webm`;
        document.body.appendChild(a);
        a.click();
        a.remove();
        setTimeout(() => URL.revokeObjectURL(url), 2500);
        callbacks.onNotify?.('Saved Broadcast Highlight Video with Burned-In Scorebug!');
      };
      recorder.start(250);
      isRecording = true;
      recBtn.textContent = '■ Stop & Save Video';
      if (statusEl) statusEl.textContent = 'RECORDING LIVE BROADCAST CLIP...';
    } else {
      isRecording = false;
      recBtn.textContent = '● Record Clip';
      recorder?.stop();
      if (statusEl) statusEl.textContent = 'Clip saved!';
    }
  });

  document.getElementById('btn-v6-cam-snap')?.addEventListener('click', () => {
    downloadCanvasPng(canvas, `SidelineFamily-ScorebugFrame-${Date.now()}.png`, () => {
      callbacks.onNotify?.('Saved Burned-In Scorebug Still Frame PNG!');
    });
  });

  document.getElementById('btn-close-overachiever')?.addEventListener('click', stopEverything, { once: true });
}

// ============================================================================
// 4. DUAL-WRIST PIXEL WATCH 4 & PHONE REFEREE OFFICIATING CREW SYNC CONSOLE
// ============================================================================

let refCrewPollTimer = null;

export function openRefereeCrewSyncModal(game, openModal, callbacks = {}) {
  if (refCrewPollTimer) {
    clearInterval(refCrewPollTimer);
    refCrewPollTimer = null;
  }

  let cfg;
  try {
    cfg = JSON.parse(localStorage.getItem(REF_SYNC_CFG_KEY) || '{}');
  } catch {
    cfg = {};
  }
  if (!/^[0-9]{6}$/.test(cfg.pin || '')) cfg.pin = randomNumericPin6();
  if (!cfg.role) cfg.role = 'Head Referee';

  let latestRoom = { officials: [], state: null, signal: null };
  let lastSeenSignalSeq = 0;

  const pushRefUpdate = async (signalType = '', signalNote = '') => {
    try {
      const res = await postWithDeadZoneQueue(
        '/api/ref-crew-sync',
        {
          pin: cfg.pin,
          role: cfg.role,
          device: 'Web / Tablet Official',
          state: {
            period: game?.period || 1,
            clockSeconds: game?.clockSeconds ?? 720,
            clockRunning: false,
            playClockSeconds: 40,
            playClockRunning: false,
            down: game?.down || 1,
            yardsToGo: game?.toGo || 10,
            ballOn: game?.ballOn || 25,
            awayScore: game?.awayScore || 0,
            homeScore: game?.homeScore || 0,
          },
          signalType,
          signalNote,
        },
        `Ref Crew (${cfg.pin})`
      );
      if (res.data) latestRoom = res.data;
    } catch {
      // ignore
    }
    render();
  };

  const pollRoom = async () => {
    try {
      const r = await fetch(`/api/ref-crew-sync?pin=${encodeURIComponent(cfg.pin)}`);
      if (r.ok) {
        latestRoom = await r.json();
        const sig = latestRoom?.signal;
        if (sig && sig.seq > lastSeenSignalSeq) {
          if (lastSeenSignalSeq > 0 && sig.sender !== cfg.role) {
            callbacks.onNotify?.(`Ref Crew Signal from ${sig.sender}: ${String(sig.type).toUpperCase()}!`);
          }
          lastSeenSignalSeq = sig.seq;
        }
      }
    } catch {
      // offline
    }
  };

  const render = () => {
    const officials = Array.isArray(latestRoom.officials) ? latestRoom.officials : [];
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="background:rgba(15,23,34,0.92);border:1px solid rgba(56,189,248,0.35);border-radius:12px;padding:12px;display:grid;grid-template-columns:repeat(auto-fit,minmax(160px,1fr));gap:8px;">
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.75rem;font-weight:800;color:#fcc934;">
            <span>6-DIGIT REF CREW PIN (ENTER ON PIXEL WATCH 4)</span>
            <input id="inp-v6-ref-pin" type="text" maxlength="6" value="${esc(cfg.pin)}" style="padding:8px;border-radius:8px;background:#09111a;color:#fcc934;border:1px solid rgba(255,255,255,0.2);font-family:monospace;font-size:1.1rem;font-weight:900;letter-spacing:0.15em;" />
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.75rem;font-weight:700;">
            <span>Your Officiating Position</span>
            <select id="sel-v6-ref-role" style="padding:9px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);">
              ${['Head Referee (White Hat)', 'Back Judge (Play Clock)', 'Line Judge', 'Field Judge', 'Umpire']
                .map((r) => `<option value="${esc(r)}" ${cfg.role === r ? 'selected' : ''}>${esc(r)}</option>`)
                .join('')}
            </select>
          </label>
          <div style="display:flex;align-items:end;gap:6px;">
            <button id="btn-v6-ref-sync" type="button" class="primary-btn" style="flex:1;padding:9px;">Push Chains &amp; Clock</button>
          </div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:8px;">
          <button type="button" class="primary-btn" data-v6-ref-sig="ready" style="padding:11px;">Signal: Ready for Play</button>
          <button type="button" class="primary-btn" data-v6-ref-sig="flag" style="padding:11px;background:#fcc934;color:#10161e;">Signal: FLAG THROWN</button>
          <button type="button" class="secondary-btn" data-v6-ref-sig="whistle" style="padding:11px;">Signal: Dead-Ball Whistle</button>
          <button type="button" class="secondary-btn" data-v6-ref-sig="two_min" style="padding:11px;">Signal: 2:00 Warning</button>
        </div>

        <div style="background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);border-radius:12px;padding:12px;">
          <div style="font-size:0.74rem;font-weight:800;color:#50e39a;margin-bottom:6px;">
            CONNECTED OFFICIATING CREW WRISTS &amp; CONSOLES (${officials.length})
          </div>
          ${
            officials.length === 0
              ? `<div style="font-size:0.81rem;color:var(--text-muted);">Enter PIN <strong>${esc(cfg.pin)}</strong> on Face 4 of two Pixel Watch 4 units (or tap Push Chains &amp; Clock) to link wrists.</div>`
              : officials
                  .map(
                    (o) =>
                      `<div style="font-size:0.82rem;color:#fff;padding:4px 0;">&bull; <strong>${esc(o.role)}</strong> (${esc(o.device)})</div>`
                  )
                  .join('')
          }
        </div>
      </div>
    `;

    openModal('Dual-Wrist Referee Officiating Crew Sync', `6-Digit Ref PIN ${cfg.pin} • Watch 4 + Phone Link`, html);

    const saveInputs = () => {
      const p = (document.getElementById('inp-v6-ref-pin')?.value || '').replace(/[^0-9]/g, '');
      if (p.length === 6) cfg.pin = p;
      cfg.role = document.getElementById('sel-v6-ref-role')?.value || 'Head Referee';
      try {
        localStorage.setItem(REF_SYNC_CFG_KEY, JSON.stringify(cfg));
      } catch {
        // ignore
      }
    };

    document.getElementById('btn-v6-ref-sync')?.addEventListener('click', () => {
      saveInputs();
      pushRefUpdate();
    });

    document.querySelectorAll('[data-v6-ref-sig]').forEach((b) => {
      b.addEventListener('click', () => {
        saveInputs();
        pushRefUpdate(b.getAttribute('data-v6-ref-sig') || 'whistle');
      });
    });
  };

  render();
  pollRoom().then(() => render());
  refCrewPollTimer = setInterval(async () => {
    const modalBackdrop = document.getElementById('modal-overachiever');
    const title = document.getElementById('overachiever-modal-title')?.textContent || '';
    if (!modalBackdrop || modalBackdrop.classList.contains('hidden') || !title.includes('Referee Officiating Crew')) {
      clearInterval(refCrewPollTimer);
      refCrewPollTimer = null;
      return;
    }
    await pollRoom();
    render();
  }, 4500);
}

// ============================================================================
// 5. CLUB / LEAGUE COMMISSIONER PORTAL (?league_hub=XXXXXX)
// ============================================================================

export function openLeagueCommissionerPortalModal(game, openModal, callbacks = {}) {
  let cfg;
  try {
    cfg = JSON.parse(localStorage.getItem(LEAGUE_PORTAL_CFG_KEY) || '{}');
  } catch {
    cfg = {};
  }
  if (!cfg.code) cfg.code = randomAlphaCode(6);
  if (!cfg.commissionerToken) cfg.commissionerToken = `cm_${randomAlphaCode(14)}`;

  let hubData = { leagueName: '', standings: [], games: [], topPerformers: [] };

  const loadHub = async () => {
    try {
      const r = await fetch(`/api/league-commissioner?code=${encodeURIComponent(cfg.code)}`);
      if (r.ok) hubData = await r.json();
    } catch {
      // offline
    }
    render();
  };

  const render = () => {
    const standings = Array.isArray(hubData.standings) ? hubData.standings : [];
    const games = Array.isArray(hubData.games) ? hubData.games : [];
    const shareUrl = `${window.location.origin}/?league_hub=${encodeURIComponent(cfg.code)}`;

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(170px,1fr));gap:8px;background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);border-radius:12px;padding:12px;">
          <label style="display:flex;flex-direction:column;gap:3px;font-size:0.74rem;font-weight:800;color:#fcc934;">
            <span>LEAGUE HUB CODE</span>
            <input id="inp-v6-lg-code" type="text" maxlength="12" value="${esc(cfg.code)}" style="padding:8px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);text-transform:uppercase;font-weight:900;" />
          </label>
          <label style="display:flex;flex-direction:column;gap:3px;font-size:0.74rem;font-weight:700;">
            <span>League / Division Title</span>
            <input id="inp-v6-lg-name" type="text" maxlength="70" value="${esc(hubData.leagueName || cfg.leagueName || '')}" placeholder="e.g. BAYFL Mites Varsity" style="padding:8px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);" />
          </label>
          <div style="display:flex;align-items:end;gap:6px;">
            <button id="btn-v6-lg-load" type="button" class="secondary-btn" style="padding:8px 10px;">Load Code</button>
            <button id="btn-v6-lg-submit-active" type="button" class="primary-btn" style="flex:1;padding:8px 10px;">Submit Active Score</button>
          </div>
        </div>

        <div style="background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);border-radius:12px;padding:12px;overflow-x:auto;">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;flex-wrap:wrap;gap:8px;">
            <span style="font-size:0.75rem;font-weight:800;color:#50e39a;text-transform:uppercase;">
              OFFICIAL VERIFIED LEAGUE STANDINGS (${standings.length} TEAMS &bull; ${games.length} RESULTS)
            </span>
            <button id="btn-v6-lg-copy" type="button" class="secondary-btn" style="padding:4px 9px;font-size:0.74rem;">Copy Public Standings Link</button>
          </div>
          ${
            standings.length === 0
              ? `<div style="font-size:0.81rem;color:var(--text-muted);">0 verified box scores submitted to league code <strong>${esc(cfg.code)}</strong> yet — starts 100% empty with zero artificial teams.</div>`
              : `<table style="width:100%;border-collapse:collapse;font-size:0.8rem;">
                  <thead>
                    <tr style="color:#93a5b8;text-align:left;border-bottom:1px solid rgba(255,255,255,0.1);">
                      <th style="padding:5px;">Rank</th>
                      <th style="padding:5px;">Club / Team</th>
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
                          <td style="padding:5px;color:#fcc934;font-weight:800;">#${i + 1}</td>
                          <td style="padding:5px;color:#fff;font-weight:800;">${esc(r.team)}</td>
                          <td style="padding:5px;font-family:monospace;">${r.w}-${r.l}-${r.t}</td>
                          <td style="padding:5px;">${r.pf}</td>
                          <td style="padding:5px;">${r.pa}</td>
                          <td style="padding:5px;color:${r.diff >= 0 ? '#50e39a' : '#ff7b7b'};">${r.diff > 0 ? `+${r.diff}` : r.diff}</td>
                        </tr>`
                      )
                      .join('')}
                  </tbody>
                </table>`
          }
        </div>
      </div>
    `;

    openModal('League Commissioner Portal', `${hubData.leagueName || 'Shared Multi-Team Standings'} • Code ${cfg.code}`, html);

    const syncLocal = () => {
      const c = (document.getElementById('inp-v6-lg-code')?.value || '').trim().toUpperCase();
      if (c) cfg.code = c;
      cfg.leagueName = (document.getElementById('inp-v6-lg-name')?.value || '').trim();
      try {
        localStorage.setItem(LEAGUE_PORTAL_CFG_KEY, JSON.stringify(cfg));
      } catch {
        // ignore
      }
    };

    document.getElementById('btn-v6-lg-load')?.addEventListener('click', () => {
      syncLocal();
      loadHub();
    });

    document.getElementById('btn-v6-lg-submit-active')?.addEventListener('click', async () => {
      syncLocal();
      const topPlay = (Array.isArray(game?.plays) ? game.plays : []).find((p) => p?.player && Number(p?.points) > 0);
      try {
        const res = await postWithDeadZoneQueue(
          '/api/league-commissioner',
          {
            code: cfg.code,
            commissionerToken: cfg.commissionerToken,
            leagueName: cfg.leagueName || getLevelById(game?.levelId)?.name || 'Football League',
            action: 'submit_game',
            game: {
              id: String(game?.cloudId || `g_${game?.awayName}_${game?.homeName}_${new Date().toISOString().slice(0, 10)}`),
              awayName: game?.awayName || 'Away',
              homeName: game?.homeName || 'Home',
              awayScore: Number(game?.awayScore || 0),
              homeScore: Number(game?.homeScore || 0),
              division: getLevelById(game?.levelId)?.name || '',
              mvpPlayer: topPlay?.player || '',
              mvpTeam: topPlay?.teamName || '',
            },
          },
          `League Score (${game?.awayName} vs ${game?.homeName})`
        );
        if (res.queued) {
          callbacks.onNotify?.('Offline — box score queued in Dead-Zone Sync Queue!');
        } else {
          hubData = res.data;
          render();
          callbacks.onNotify?.(`Submitted verified score to League Portal ${cfg.code}!`);
        }
      } catch (err) {
        callbacks.onNotify?.(err instanceof Error ? err.message : 'Submit failed');
      }
    });

    document.getElementById('btn-v6-lg-copy')?.addEventListener('click', async () => {
      try {
        await navigator.clipboard.writeText(shareUrl);
        callbacks.onNotify?.('Copied public League Standings link!');
      } catch {
        callbacks.onNotify?.(shareUrl);
      }
    });
  };

  loadHub();
}

// ============================================================================
// 6. SMART HALFTIME LOCKER-ROOM ADJUSTMENT ASSISTANT (1ST-HALF SELF-SCOUT)
// ============================================================================

export function openHalftimeAdjustmentModal(game, familyRoster, openModal) {
  const plays = Array.isArray(game?.plays) ? game.plays : [];
  let ngs = [];
  try {
    ngs = JSON.parse(localStorage.getItem('sideline_w12_ngs_chart_v1') || '[]');
  } catch {
    ngs = [];
  }

  // 2nd-half kickoff receiver from real coin-toss / openingReceiver state
  const openRec = game?.openingReceiver === 'home' ? 'home' : 'away';
  const secondHalfRecName = openRec === 'away' ? game?.homeName || 'Home' : game?.awayName || 'Away';

  // Best & stalled run gaps from real charted plays
  const gapMap = new Map();
  for (const ev of ngs.filter((x) => x.kind === 'run')) {
    const g = ev.gap || 'A';
    if (!gapMap.has(g)) gapMap.set(g, { car: 0, yds: 0 });
    const row = gapMap.get(g);
    row.car += 1;
    row.yds += Number(ev.yards || 0);
  }
  const gapRows = [...gapMap.entries()].map(([gap, r]) => ({ gap, car: r.car, ypc: r.yds / r.car }));
  gapRows.sort((a, b) => b.ypc - a.ypc);

  const passEvents = ngs.filter((x) => x.kind === 'pass');
  const passComps = passEvents.filter((x) => x.outcome === 'comp' || x.outcome === 'td').length;

  // Youth MPR & BAYFL Flag 2-TD cap check
  const snapsObj = game?.playerSnaps && typeof game.playerSnaps === 'object' ? game.playerSnaps : {};
  const roster = Array.isArray(familyRoster) ? familyRoster : [];
  const underMpr = roster.filter((p) => Number(snapsObj[p.name] || 0) < 6);
  const tdCounts = new Map();
  for (const pl of plays) {
    if (pl?.player && Number(pl.points || 0) >= 6) {
      tdCounts.set(pl.player, (tdCounts.get(pl.player) || 0) + 1);
    }
  }
  const penaltyCount = plays.filter((p) => /penalty|flag|foul/i.test(String(p?.label || ''))).length;

  const html = `
    <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
      <div style="padding:13px;border-radius:13px;background:linear-gradient(135deg,rgba(252,201,52,0.16),rgba(15,23,34,0.95));border:1px solid rgba(252,201,52,0.45);">
        <div style="font-size:0.73rem;font-weight:800;color:#fcc934;text-transform:uppercase;">2ND-HALF OPENING POSSESSION REMINDER</div>
        <div style="font-size:1.18rem;font-weight:900;color:#fff;margin-top:4px;">
          ${esc(secondHalfRecName)} RECEIVES 2ND-HALF OPENING BALL
        </div>
        <div style="font-size:0.81rem;color:#c9d6e4;margin-top:2px;">
          Score at Break: ${esc(game?.awayName || 'Away')} ${Number(game?.awayScore || 0)} &ndash; ${Number(game?.homeScore || 0)} ${esc(game?.homeName || 'Home')} (${plays.length} logged 1st-half plays)
        </div>
      </div>

      <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(220px,1fr));gap:10px;">
        <div style="padding:12px;border-radius:12px;background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);">
          <div style="font-size:0.74rem;font-weight:800;color:#50e39a;margin-bottom:6px;">REAL CHARTED OFFENSIVE TENDENCIES</div>
          <div style="font-size:0.82rem;color:#e5eef8;">
            <strong>Best Run Gap:</strong> ${gapRows.length > 0 ? `${esc(gapRows[0].gap)} (${gapRows[0].ypc.toFixed(1)} YPC on ${gapRows[0].car} car)` : '— (no run gaps charted yet)'}<br/>
            <strong>Stalled Gap:</strong> ${gapRows.length > 1 ? `${esc(gapRows[gapRows.length - 1].gap)} (${gapRows[gapRows.length - 1].ypc.toFixed(1)} YPC)` : '—'}<br/>
            <strong>Pass Efficiency:</strong> ${passEvents.length > 0 ? `${passComps}/${passEvents.length} (${Math.round((passComps / passEvents.length) * 100)}%)` : '— (no pass zones charted yet)'}<br/>
            <strong>Logged Penalties:</strong> ${penaltyCount}
          </div>
        </div>

        <div style="padding:12px;border-radius:12px;background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);">
          <div style="font-size:0.74rem;font-weight:800;color:#4fc3f7;margin-bottom:6px;">YOUTH MPR &amp; SCORING CAP CHECK</div>
          <div style="font-size:0.82rem;color:#e5eef8;">
            <strong>Athletes Still Under 6-Play MPR:</strong> ${
              roster.length === 0
                ? 'No roster players added'
                : underMpr.length === 0
                  ? 'All roster athletes at 6+ snaps!'
                  : `${underMpr.length} athlete(s) (${esc(underMpr.slice(0, 4).map((p) => p.name).join(', '))})`
            }<br/>
            <strong>Multi-TD Scorers (Flag 2-TD/Half Rule):</strong> ${
              tdCounts.size === 0
                ? 'None yet'
                : [...tdCounts.entries()].map(([n, c]) => `${esc(n)} (${c} TD)`).join(', ')
            }
          </div>
        </div>
      </div>
    </div>
  `;

  openModal('Smart Halftime Locker-Room Brief', '100% Real 1st-Half Self-Scout & Compliance Check', html);
}

// ============================================================================
// 7. FULL-SCREEN SIDELINE SIGNAL FLASH-CARD & NO-HUDDLE CODE-WORD ENCODER
// ============================================================================

const QUAD_PALETTE = [
  { name: 'GOLD', hex: '#FCC934', fg: '#10161E' },
  { name: 'SKY', hex: '#38BDF8', fg: '#07111A' },
  { name: 'TURF', hex: '#50E39A', fg: '#07111A' },
  { name: 'CRIMSON', hex: '#FF4D5E', fg: '#FFFFFF' },
];

export function openSignalFlashEncoderModal(game, openModal, callbacks = {}) {
  let encoded;
  try {
    encoded = JSON.parse(localStorage.getItem(SIGNAL_CARDS_KEY) || 'null');
  } catch {
    encoded = null;
  }
  if (!Array.isArray(encoded)) {
    const wb = loadWebWristbandPlaybook();
    encoded = (Array.isArray(wb) ? wb : [])
      .map((p, idx) => ({
        code: String(110 + idx * 104),
        quad: QUAD_PALETTE[idx % 4].name,
        word: ['FALCON', 'LASER', 'OMAHA', 'TITAN', 'NITRO', 'VIPER'][idx % 6],
        playName: String(p?.title || p?.name || '').trim(),
      }))
      .filter((x) => x.playName);
  }

  let flashingItem = null;

  const saveEncoded = () => {
    try {
      localStorage.setItem(SIGNAL_CARDS_KEY, JSON.stringify(encoded));
    } catch {
      // ignore
    }
  };

  const render = () => {
    if (flashingItem) {
      const qCol = QUAD_PALETTE.find((q) => q.name === flashingItem.quad) || QUAD_PALETTE[0];
      const html = `
        <div class="oa-modal-section" style="background:${qCol.hex};color:${qCol.fg};border-radius:18px;padding:28px 18px;text-align:center;display:flex;flex-direction:column;align-items:center;gap:10px;">
          <div style="font-size:1rem;font-weight:900;letter-spacing:0.18em;">SIDELINE NO-HUDDLE SIGNAL BOARD</div>
          <div style="font-size:5.4rem;font-weight:900;line-height:1;font-family:monospace;">${esc(flashingItem.code)}</div>
          <div style="font-size:2.1rem;font-weight:900;letter-spacing:0.08em;">${esc(flashingItem.quad)} &bull; ${esc(flashingItem.word)}</div>
          <div style="font-size:0.9rem;font-weight:800;opacity:0.82;">(Coach Only: ${esc(flashingItem.playName)})</div>
          <button id="btn-v6-sig-exit-flash" type="button" class="primary-btn" style="margin-top:10px;background:#10161e;color:#fff;padding:10px 22px;">Back to Signal Sheet</button>
        </div>
      `;
      openModal('LIVE SIDELINE FLASH SIGNAL', `${flashingItem.quad} ${flashingItem.code}`, html);
      document.getElementById('btn-v6-sig-exit-flash')?.addEventListener('click', () => {
        flashingItem = null;
        render();
      });
      return;
    }

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <input id="inp-v6-sig-play" type="text" maxlength="48" placeholder="Add real play call (e.g. Trips Right Mesh, Jet Sweep Left)..." style="flex:1;min-width:180px;padding:8px 10px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);" />
          <input id="inp-v6-sig-word" type="text" maxlength="16" placeholder="Audible Word (e.g. BRONCO)" style="width:150px;padding:8px 10px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);text-transform:uppercase;" />
          <button id="btn-v6-sig-add" type="button" class="primary-btn">+ Encode Play</button>
          <button id="btn-v6-sig-scramble" type="button" class="secondary-btn">Scramble #s</button>
          <button id="btn-v6-sig-png" type="button" class="secondary-btn">QB Legend .PNG</button>
        </div>

        ${
          encoded.length === 0
            ? `<div style="font-size:0.82rem;color:var(--text-muted);">No plays encoded yet — add your real plays above to generate encrypted 3-digit wristband codes &amp; full-screen sideline flash cards.</div>`
            : `<div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(230px,1fr));gap:8px;">
                ${encoded
                  .map((it, idx) => {
                    const qCol = QUAD_PALETTE.find((q) => q.name === it.quad) || QUAD_PALETTE[0];
                    return `
                      <div style="padding:10px 12px;border-radius:12px;background:rgba(15,23,34,0.94);border-left:6px solid ${qCol.hex};display:flex;justify-content:space-between;align-items:center;gap:8px;">
                        <div>
                          <div style="font-family:monospace;font-size:1.1rem;font-weight:900;color:${qCol.hex};">#${esc(it.code)} &bull; ${esc(it.word)}</div>
                          <div style="font-size:0.83rem;font-weight:700;color:#fff;">${esc(it.playName)}</div>
                        </div>
                        <div style="display:flex;gap:5px;">
                          <button type="button" class="primary-btn" style="padding:6px 10px;font-size:0.76rem;" data-v6-flash-idx="${idx}">FLASH</button>
                          <button type="button" class="secondary-btn" style="padding:6px 8px;font-size:0.76rem;" data-v6-rm-sig="${idx}">&times;</button>
                        </div>
                      </div>`;
                  })
                  .join('')}
              </div>`
        }
      </div>
    `;

    openModal('No-Huddle Signal Flash Board & Wristband Encoder', 'Anti-Sign-Stealing Sideline Play Signaler', html);

    document.getElementById('btn-v6-sig-add')?.addEventListener('click', () => {
      const playName = (document.getElementById('inp-v6-sig-play')?.value || '').trim();
      if (!playName) return;
      const word = (document.getElementById('inp-v6-sig-word')?.value || '').trim().toUpperCase() || 'LASER';
      const quad = QUAD_PALETTE[encoded.length % 4].name;
      const code = String(Math.floor(100 + Math.random() * 899));
      encoded.push({ code, quad, word, playName });
      saveEncoded();
      render();
    });

    document.getElementById('btn-v6-sig-scramble')?.addEventListener('click', () => {
      encoded = encoded.map((it, i) => ({
        ...it,
        code: String(Math.floor(100 + Math.random() * 899)),
        quad: QUAD_PALETTE[(i + Math.floor(Math.random() * 4)) % 4].name,
      }));
      saveEncoded();
      render();
      callbacks.onNotify?.('Scrambled all 3-digit wristband codes for next half/week!');
    });

    document.querySelectorAll('[data-v6-flash-idx]').forEach((b) => {
      b.addEventListener('click', () => {
        flashingItem = encoded[Number(b.getAttribute('data-v6-flash-idx'))] || null;
        render();
      });
    });

    document.querySelectorAll('[data-v6-rm-sig]').forEach((b) => {
      b.addEventListener('click', () => {
        encoded.splice(Number(b.getAttribute('data-v6-rm-sig')), 1);
        saveEncoded();
        render();
      });
    });

    document.getElementById('btn-v6-sig-png')?.addEventListener('click', () => {
      const c = document.createElement('canvas');
      c.width = 1000;
      c.height = 700;
      const ctx = c.getContext('2d');
      ctx.fillStyle = '#070C14';
      ctx.fillRect(0, 0, c.width, c.height);
      ctx.fillStyle = '#FCC934';
      ctx.font = '900 24px system-ui, sans-serif';
      ctx.fillText(`QB WRISTBAND CODE LEGEND  •  ${(game?.homeName || 'OFFENSE').toUpperCase()}`, 32, 44);

      encoded.slice(0, 16).forEach((it, idx) => {
        const col = idx % 2;
        const row = Math.floor(idx / 2);
        const x = 32 + col * 476;
        const y = 72 + row * 74;
        const qCol = QUAD_PALETTE.find((q) => q.name === it.quad) || QUAD_PALETTE[0];
        ctx.fillStyle = '#101A27';
        ctx.fillRect(x, y, 460, 62);
        ctx.fillStyle = qCol.hex;
        ctx.fillRect(x, y, 10, 62);
        ctx.font = '900 20px monospace';
        ctx.fillText(`#${it.code} ${it.word}`, x + 22, y + 26);
        ctx.fillStyle = '#FFFFFF';
        ctx.font = '700 17px system-ui, sans-serif';
        ctx.fillText(it.playName.slice(0, 34), x + 22, y + 50);
      });

      downloadCanvasPng(c, `SidelineFamily-WristbandCodes-${Date.now()}.png`, () => {
        callbacks.onNotify?.('Exported QB Wristband Code Legend PNG!');
      });
    });
  };

  render();
}

// ============================================================================
// 8. "TALE OF THE TAPE" HEAD-TO-HEAD PLAYER COMPARISON LAB
// ============================================================================

async function searchLiveEspnAthleteQuick(query) {
  const q = String(query || '').trim();
  if (!q) return null;
  const r = await fetch(
    `https://site.web.api.espn.com/apis/common/v3/search?query=${encodeURIComponent(q)}&limit=5&type=player`
  );
  if (!r.ok) return null;
  const d = await r.json();
  const items = d?.items || [];
  const fb = items.find((x) => x?.sport === 'football' || x?.league === 'nfl' || x?.league === 'college-football') || items[0];
  if (!fb) return null;
  return {
    id: String(fb.id || ''),
    name: fb.displayName || q,
    team: fb.teamRelationships?.[0]?.core?.abbreviation || fb.subtitle || '',
    league: fb.league || 'nfl',
    position: fb.position || '',
    headshot: fb.images?.[0]?.url || '',
  };
}

export function openTaleOfTheTapeComparisonModal(game, savedGames, familyRoster, openModal, callbacks = {}) {
  const roster = Array.isArray(familyRoster) ? familyRoster : [];
  let playerAName = roster[0]?.name || '';
  let playerBName = roster[1]?.name || '';
  let liveA = null;
  let liveB = null;

  const render = () => {
    const stA = computeRealCareerStatsForAthlete(playerAName, game, savedGames);
    const stB = computeRealCareerStatsForAthlete(playerBName, game, savedGames);

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;">
          <div style="background:rgba(15,23,34,0.92);border:1px solid rgba(252,201,52,0.35);border-radius:12px;padding:10px;">
            <div style="font-size:0.72rem;font-weight:800;color:#fcc934;">ATHLETE A (ROSTER OR NFL/NCAA)</div>
            <input id="inp-v6-tt-a" type="text" list="dl-v6-tt" value="${esc(playerAName)}" placeholder="Name (e.g. Patrick Mahomes or Roster)" style="width:100%;margin-top:5px;padding:8px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);" />
          </div>
          <div style="background:rgba(15,23,34,0.92);border:1px solid rgba(80,227,154,0.35);border-radius:12px;padding:10px;">
            <div style="font-size:0.72rem;font-weight:800;color:#50e39a;">ATHLETE B (ROSTER OR NFL/NCAA)</div>
            <input id="inp-v6-tt-b" type="text" list="dl-v6-tt" value="${esc(playerBName)}" placeholder="Name (e.g. Josh Allen or Roster)" style="width:100%;margin-top:5px;padding:8px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);" />
          </div>
        </div>
        <datalist id="dl-v6-tt">
          ${roster.map((p) => `<option value="${esc(p.name)}"></option>`).join('')}
        </datalist>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button id="btn-v6-tt-compare-local" type="button" class="primary-btn">Compare Saved Roster Stats</button>
          <button id="btn-v6-tt-compare-espn" type="button" class="secondary-btn">Lookup Live NFL / NCAA Bio</button>
        </div>

        <div style="background:rgba(15,23,34,0.94);border:1px solid rgba(255,255,255,0.12);border-radius:14px;padding:14px;">
          <div style="display:grid;grid-template-columns:1fr auto 1fr;gap:10px;align-items:center;text-align:center;border-bottom:1px solid rgba(255,255,255,0.1);padding-bottom:10px;margin-bottom:10px;">
            <div>
              <div style="font-size:1.08rem;font-weight:900;color:#fcc934;">${esc(liveA?.name || playerAName || 'Select Athlete A')}</div>
              <div style="font-size:0.76rem;color:#93a5b8;">${esc(liveA ? `${liveA.team} ${liveA.position}`.trim() : 'Sideline Vault')}</div>
            </div>
            <div style="font-size:0.8rem;font-weight:900;color:#93a5b8;">VS</div>
            <div>
              <div style="font-size:1.08rem;font-weight:900;color:#50e39a;">${esc(liveB?.name || playerBName || 'Select Athlete B')}</div>
              <div style="font-size:0.76rem;color:#93a5b8;">${esc(liveB ? `${liveB.team} ${liveB.position}`.trim() : 'Sideline Vault')}</div>
            </div>
          </div>

          ${[
            ['Games Logged', stA.gamesLogged || '—', stB.gamesLogged || '—'],
            ['Touchdowns', stA.careerTouchdowns || '—', stB.careerTouchdowns || '—'],
            ['Points Scored', stA.careerPoints || '—', stB.careerPoints || '—'],
            ['Plays Involved', stA.careerPlaysInvolved || '—', stB.careerPlaysInvolved || '—'],
            ['Best 40-Yd Combine', stA.combineBest40 || '—', stB.combineBest40 || '—'],
          ]
            .map(
              ([lbl, va, vb]) => `
              <div style="display:grid;grid-template-columns:1fr auto 1fr;padding:7px 0;border-bottom:1px solid rgba(255,255,255,0.05);font-size:0.85rem;text-align:center;">
                <strong style="color:#fff;font-family:monospace;">${esc(va)}</strong>
                <span style="color:#93a5b8;font-size:0.74rem;font-weight:800;text-transform:uppercase;">${esc(lbl)}</span>
                <strong style="color:#fff;font-family:monospace;">${esc(vb)}</strong>
              </div>`
            )
            .join('')}
        </div>
      </div>
    `;

    openModal('Tale of the Tape — Head-to-Head Comparison', 'Side-by-Side Real Stats & Live Pro/College Bio', html);

    document.getElementById('btn-v6-tt-compare-local')?.addEventListener('click', () => {
      playerAName = (document.getElementById('inp-v6-tt-a')?.value || '').trim();
      playerBName = (document.getElementById('inp-v6-tt-b')?.value || '').trim();
      liveA = null;
      liveB = null;
      render();
    });

    document.getElementById('btn-v6-tt-compare-espn')?.addEventListener('click', async () => {
      playerAName = (document.getElementById('inp-v6-tt-a')?.value || '').trim();
      playerBName = (document.getElementById('inp-v6-tt-b')?.value || '').trim();
      const [ra, rb] = await Promise.all([
        searchLiveEspnAthleteQuick(playerAName).catch(() => null),
        searchLiveEspnAthleteQuick(playerBName).catch(() => null),
      ]);
      liveA = ra;
      liveB = rb;
      if (!ra && !rb) {
        callbacks.onNotify?.('No matching live ESPN football player found — comparing local Vault stats.');
      }
      render();
    });
  };

  render();
}

// ============================================================================
// 9. CDC HEADS UP CONCUSSION SCREENER & LIVE HEAT-INDEX HYDRATION ADVISOR
// ============================================================================

const CDC_RED_FLAGS = [
  'Neck pain or tenderness',
  'Loss of consciousness (even briefly)',
  'Seizure, convulsion, or double vision',
  'Weakness / tingling / burning in arms or legs',
  'Repeated vomiting or worsening severe headache',
];

const CDC_CONCUSSION_SIGNS = [
  'Appears dazed, stunned, or confused about assignment/play',
  'Forgets instruction, score, opponent, or events prior to hit',
  'Moves clumsily or shows balance problems / dizziness',
  'Sensitivity to stadium lights or noise / "doesn\'t feel right"',
];

function computeRothfuszHeatIndexF(tempF, rhPct) {
  const T = Number(tempF);
  const R = clamp(Number(rhPct), 0, 100);
  if (!Number.isFinite(T)) return null;
  if (T < 80) return Math.round(T);
  const hi =
    -42.379 +
    2.04901523 * T +
    10.14333127 * R -
    0.22475541 * T * R -
    0.00683783 * T * T -
    0.05481717 * R * R +
    0.00122874 * T * T * R +
    0.00085282 * T * R * R -
    0.00000199 * T * T * R * R;
  return Math.round(hi);
}

export function openConcussionAndHeatAdvisorModal(openModal, callbacks = {}) {
  let checkedRed = new Set();
  let checkedSigns = new Set();
  let wxQuery = '';
  let liveTempF = null;
  let liveHumidity = null;
  let livePlace = '';

  const render = () => {
    const hiF = liveTempF !== null ? computeRothfuszHeatIndexF(liveTempF, liveHumidity ?? 55) : null;
    let heatGuidance = 'Enter field city or 5-digit ZIP to compute real live Heat Index & water-break schedule.';
    if (hiF !== null) {
      if (hiF >= 104) heatGuidance = `EXTREME HEAT (${hiF}°F HI) — Suspend padded/outdoor contact drills & move to shade/AC!`;
      else if (hiF >= 95) heatGuidance = `HIGH HEAT ALERT (${hiF}°F HI) — Mandatory 5-min helmet-off water break every 15 minutes!`;
      else if (hiF >= 85) heatGuidance = `WARM TURF (${hiF}°F HI) — Scheduled hydration break every 20 minutes.`;
      else heatGuidance = `SAFE FIELD CONDITIONS (${hiF}°F Feels-Like) — Standard quarter/water breaks.`;
    }

    const statusBanner =
      checkedRed.size > 0
        ? {
            bg: 'rgba(255,59,78,0.22)',
            border: '#ff3b4e',
            title: 'EMERGENCY RED FLAG — CALL 911 / ACTIVATE EMS IMMEDIATELY',
            sub: 'Do NOT move athlete if neck/spine injury suspected; keep helmet & pads on unless airway blocked.',
          }
        : checkedSigns.size > 0
          ? {
              bg: 'rgba(252,201,52,0.18)',
              border: '#fcc934',
              title: 'MANDATORY REMOVAL FROM PLAY — ZERO SAME-DAY RETURN',
              sub: 'When in doubt, sit them out. Written medical clearance required before gradual Return-to-Play.',
            }
          : {
              bg: 'rgba(80,227,154,0.11)',
              border: '#50e39a',
              title: 'CDC HEADS UP SIDELINE SCREENER (0 SYMPTOMS CHECKED)',
              sub: 'Reference checklist for youth/HS coaches & parents — always defer to licensed medical staff.',
            };

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:12px;border-radius:12px;background:${statusBanner.bg};border:1.5px solid ${statusBanner.border};">
          <div style="font-size:0.95rem;font-weight:900;color:#fff;">${esc(statusBanner.title)}</div>
          <div style="font-size:0.8rem;color:#dce6f2;margin-top:3px;">${esc(statusBanner.sub)}</div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(235px,1fr));gap:10px;">
          <div style="background:rgba(15,23,34,0.92);border:1px solid rgba(255,92,108,0.35);border-radius:12px;padding:11px;">
            <div style="font-size:0.74rem;font-weight:900;color:#ff5c6c;margin-bottom:6px;">911 EMERGENCY RED FLAGS</div>
            ${CDC_RED_FLAGS.map(
              (txt, idx) => `
              <label style="display:flex;gap:8px;align-items:flex-start;padding:4px 0;font-size:0.8rem;color:#fff;cursor:pointer;">
                <input type="checkbox" data-v6-cdc-red="${idx}" ${checkedRed.has(idx) ? 'checked' : ''} />
                <span>${esc(txt)}</span>
              </label>`
            ).join('')}
          </div>

          <div style="background:rgba(15,23,34,0.92);border:1px solid rgba(252,201,52,0.35);border-radius:12px;padding:11px;">
            <div style="font-size:0.74rem;font-weight:900;color:#fcc934;margin-bottom:6px;">OBSERVABLE CONCUSSION SIGNS</div>
            ${CDC_CONCUSSION_SIGNS.map(
              (txt, idx) => `
              <label style="display:flex;gap:8px;align-items:flex-start;padding:4px 0;font-size:0.8rem;color:#fff;cursor:pointer;">
                <input type="checkbox" data-v6-cdc-sign="${idx}" ${checkedSigns.has(idx) ? 'checked' : ''} />
                <span>${esc(txt)}</span>
              </label>`
            ).join('')}
          </div>
        </div>

        <!-- Live Heat-Index & Hydration Break Advisor -->
        <div style="background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);border-radius:12px;padding:12px;display:flex;flex-direction:column;gap:8px;">
          <div style="font-size:0.74rem;font-weight:900;color:#4fc3f7;">LIVE FIELD HEAT-INDEX &amp; HYDRATION BREAK ADVISOR</div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            <input id="inp-v6-heat-q" type="text" value="${esc(wxQuery)}" placeholder="Enter Park City or 5-digit ZIP (e.g. Reading, 19601)..." style="flex:1;min-width:180px;padding:8px 10px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);" />
            <button id="btn-v6-heat-fetch" type="button" class="primary-btn">Check Live Field Heat</button>
          </div>
          ${
            liveTempF !== null
              ? `<div style="font-size:0.88rem;font-weight:800;color:#fff;">
                  ${esc(livePlace || wxQuery)}: ${Math.round(liveTempF)}&deg;F${liveHumidity !== null ? ` &bull; ${Math.round(liveHumidity)}% Humidity` : ''} &bull; Heat Index: <span style="color:#fcc934;">${hiF}&deg;F</span>
                </div>`
              : ''
          }
          <div style="font-size:0.82rem;color:#c9d6e4;">${esc(heatGuidance)}</div>
        </div>
      </div>
    `;

    openModal('CDC HEADS UP Concussion & Live Heat Safety', 'Sideline Red-Flag Screener & Wet-Bulb Hydration Protocol', html);

    document.querySelectorAll('[data-v6-cdc-red]').forEach((cb) => {
      cb.addEventListener('change', () => {
        const idx = Number(cb.getAttribute('data-v6-cdc-red'));
        if (cb.checked) checkedRed.add(idx);
        else checkedRed.delete(idx);
        render();
      });
    });

    document.querySelectorAll('[data-v6-cdc-sign]').forEach((cb) => {
      cb.addEventListener('change', () => {
        const idx = Number(cb.getAttribute('data-v6-cdc-sign'));
        if (cb.checked) checkedSigns.add(idx);
        else checkedSigns.delete(idx);
        render();
      });
    });

    document.getElementById('btn-v6-heat-fetch')?.addEventListener('click', async () => {
      wxQuery = (document.getElementById('inp-v6-heat-q')?.value || '').trim();
      if (!wxQuery) return;
      try {
        const r = await fetch(`/api/sideline-weather?q=${encodeURIComponent(wxQuery)}`);
        const d = await r.json();
        if (!r.ok) throw new Error(d?.error || 'Weather lookup failed');
        liveTempF = Number(d?.current?.tempF ?? d?.tempF ?? NaN);
        liveHumidity = Number.isFinite(Number(d?.current?.humidity ?? d?.humidity))
          ? Number(d?.current?.humidity ?? d?.humidity)
          : 55;
        livePlace = d?.locationLabel || wxQuery;
        if (!Number.isFinite(liveTempF)) throw new Error('No temperature returned');
        render();
      } catch (err) {
        callbacks.onNotify?.(err instanceof Error ? err.message : 'Unable to fetch live field weather');
      }
    });
  };

  render();
}

// ============================================================================
// 10. INDIVIDUAL ATHLETE POSTGAME "RIDE-HOME" STAT & LINEMAN RECOGNITION SLIP
// ============================================================================

const SHOUTOUT_BADGES = [
  'Trench & Blocking Warrior',
  'Lockdown Defensive Hustle',
  'Clutch Sideline Playmaker',
  'Ironman Snap Effort',
  ' Captains Sportsmanship Award',
];

export function openRideHomePlayerSlipModal(game, familyRoster, openModal, callbacks = {}) {
  const roster = Array.isArray(familyRoster) ? familyRoster : [];
  let athleteName = roster[0]?.name || '';
  let badge = SHOUTOUT_BADGES[0];
  let pancakesOrTackles = 0;
  let coachNote = '';

  const render = () => {
    const plays = (Array.isArray(game?.plays) ? game.plays : []).filter((pl) =>
      athleteName ? String(pl?.player || '').toLowerCase().includes(athleteName.toLowerCase()) : false
    );
    const pts = plays.reduce((s, p) => s + Math.max(0, Number(p?.points || 0)), 0);
    const snaps = Number(game?.playerSnaps?.[athleteName] || 0);

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(175px,1fr));gap:8px;background:rgba(15,23,34,0.92);border:1px solid rgba(255,255,255,0.1);border-radius:12px;padding:12px;">
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.75rem;font-weight:800;color:#fcc934;">
            <span>ATHLETE NAME</span>
            <input id="inp-v6-rh-name" type="text" list="dl-v6-rh" value="${esc(athleteName)}" placeholder="Select or type athlete..." style="padding:8px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);" />
            <datalist id="dl-v6-rh">${roster.map((p) => `<option value="${esc(p.name)}"></option>`).join('')}</datalist>
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.75rem;font-weight:700;">
            <span>Recognition Badge</span>
            <select id="sel-v6-rh-badge" style="padding:8px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);">
              ${SHOUTOUT_BADGES.map((b) => `<option value="${esc(b.trim())}" ${badge === b.trim() ? 'selected' : ''}>${esc(b.trim())}</option>`).join('')}
            </select>
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.75rem;font-weight:700;">
            <span>Pancake Blocks / Key Stops</span>
            <input id="inp-v6-rh-stops" type="number" min="0" max="50" value="${pancakesOrTackles}" style="padding:8px;border-radius:8px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.2);" />
          </label>
        </div>

        <input id="inp-v6-rh-note" type="text" maxlength="110" value="${esc(coachNote)}" placeholder="Personal Coach / Parent Ride-Home Note (e.g. Sealed the edge on every sweep today!)" style="padding:9px 11px;border-radius:9px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />

        <div style="padding:14px;border-radius:14px;background:linear-gradient(135deg,rgba(20,40,30,0.92),rgba(11,18,27,0.96));border:1px solid #50e39a;">
          <div style="font-size:0.72rem;font-weight:900;color:#fcc934;letter-spacing:0.1em;text-transform:uppercase;">${esc(badge)}</div>
          <div style="font-size:1.35rem;font-weight:900;color:#fff;margin-top:3px;">${esc(athleteName || 'Select Athlete')}</div>
          <div style="font-size:0.84rem;color:#dce6f2;margin-top:4px;">
            Matchup: ${esc(game?.awayName || 'Away')} ${Number(game?.awayScore || 0)} &ndash; ${Number(game?.homeScore || 0)} ${esc(game?.homeName || 'Home')}<br/>
            Logged Highlight Plays: <strong>${plays.length}</strong> &bull; Points: <strong>${pts}</strong> &bull; MPR Snaps: <strong>${snaps || '—'}</strong> &bull; Blocks/Stops: <strong>${pancakesOrTackles}</strong>
          </div>
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button id="btn-v6-rh-png" type="button" class="primary-btn">Export Ride-Home Card .PNG</button>
          <button id="btn-v6-rh-sms" type="button" class="secondary-btn">Copy Parent Text</button>
        </div>
      </div>
    `;

    openModal('Postgame Ride-Home Athlete & Lineman Slip', 'Every Position Recognized With Real Game Data', html);

    const sync = () => {
      athleteName = (document.getElementById('inp-v6-rh-name')?.value || '').trim();
      badge = document.getElementById('sel-v6-rh-badge')?.value || SHOUTOUT_BADGES[0];
      pancakesOrTackles = Math.max(0, Number(document.getElementById('inp-v6-rh-stops')?.value || 0));
      coachNote = (document.getElementById('inp-v6-rh-note')?.value || '').trim();
    };

    document.getElementById('inp-v6-rh-name')?.addEventListener('change', () => {
      sync();
      render();
    });
    document.getElementById('inp-v6-rh-stops')?.addEventListener('change', () => {
      sync();
      render();
    });

    document.getElementById('btn-v6-rh-sms')?.addEventListener('click', async () => {
      sync();
      const text = `Sideline Family Game Slip — ${athleteName || 'Athlete'} (${badge}) | ${game?.awayName || 'Away'} ${game?.awayScore ?? 0} - ${game?.homeScore ?? 0} ${game?.homeName || 'Home'} | Logged Plays: ${plays.length}, Pts: ${pts}, Snaps: ${snaps || '—'}, Blocks/Stops: ${pancakesOrTackles}${coachNote ? ` | "${coachNote}"` : ''}`;
      try {
        await navigator.clipboard.writeText(text);
        callbacks.onNotify?.('Copied Ride-Home Athlete Recognition Slip to clipboard!');
      } catch {
        callbacks.onNotify?.(text);
      }
    });

    document.getElementById('btn-v6-rh-png')?.addEventListener('click', () => {
      sync();
      const c = document.createElement('canvas');
      c.width = 1080;
      c.height = 1350;
      const ctx = c.getContext('2d');
      ctx.fillStyle = '#07111A';
      ctx.fillRect(0, 0, c.width, c.height);
      ctx.fillStyle = '#50E39A';
      ctx.fillRect(72, 84, 150, 9);
      ctx.font = '900 26px system-ui, sans-serif';
      ctx.fillStyle = '#FCC934';
      ctx.fillText(badge.toUpperCase(), 72, 138);

      ctx.fillStyle = '#FFFFFF';
      ctx.font = '900 68px system-ui, sans-serif';
      ctx.fillText((athleteName || 'Varsity Athlete').slice(0, 20), 72, 232);
      ctx.fillStyle = '#B6C4D4';
      ctx.font = '700 30px system-ui, sans-serif';
      ctx.fillText(`${game?.awayName || 'Away'} ${game?.awayScore ?? 0}  vs  ${game?.homeName || 'Home'} ${game?.homeScore ?? 0}`, 72, 286);

      const metrics = [
        ['HIGHLIGHT PLAYS', String(plays.length)],
        ['POINTS SCORED', String(pts)],
        ['SNAPS PLAYED', snaps ? String(snaps) : '—'],
        ['BLOCKS / STOPS', String(pancakesOrTackles)],
      ];
      metrics.forEach(([k, v], i) => {
        const bx = 72 + (i % 2) * 484;
        const by = 360 + Math.floor(i / 2) * 230;
        ctx.fillStyle = '#101D2C';
        ctx.fillRect(bx, by, 452, 200);
        ctx.fillStyle = '#93A5B8';
        ctx.font = '800 22px system-ui, sans-serif';
        ctx.fillText(k, bx + 28, by + 56);
        ctx.fillStyle = '#50E39A';
        ctx.font = '900 76px system-ui, sans-serif';
        ctx.fillText(v, bx + 28, by + 150);
      });

      if (coachNote) {
        ctx.fillStyle = '#FCC934';
        ctx.font = '700 28px system-ui, sans-serif';
        ctx.fillText(`"${coachNote.slice(0, 62)}"`, 72, 920);
      }

      ctx.fillStyle = '#93A5B8';
      ctx.font = '700 22px system-ui, sans-serif';
      ctx.fillText('SIDELINE FAMILY V6.0  •  GAMEDAY RECOGNITION CARD', 72, 1265);

      downloadCanvasPng(c, `SidelineFamily-RideHome-${(athleteName || 'Athlete').replace(/\s+/g, '')}.png`, () => {
        callbacks.onNotify?.('Exported Ride-Home Athlete Recognition PNG!');
      });
    });
  };

  render();
}

// ============================================================================
// INCOMING PUBLIC V6 URL VIEWERS (?athlete=XXXXXX & ?league_hub=XXXXXX)
// ============================================================================

export async function checkIncomingV6ShareUrls(openModal, onNotify) {
  if (typeof window === 'undefined') return;
  try {
    const params = new URLSearchParams(window.location.search);
    const athCode = (params.get('athlete') || '').trim().toUpperCase();
    if (/^[A-Z0-9]{4,12}$/.test(athCode)) {
      const r = await fetch(`/api/athlete-vault?code=${encodeURIComponent(athCode)}`);
      if (r.ok) {
        const d = await r.json();
        const p = d.profile || {};
        openModal(
          `${p.name || 'Athlete'} — Career Portfolio`,
          `Verified Sideline Vault • Code ${athCode}`,
          `<div class="oa-modal-section" style="display:flex;flex-direction:column;gap:10px;">
            <div style="font-size:1.1rem;font-weight:900;color:#fff;">${esc(p.name)} &bull; ${esc(p.position || 'ATH')}</div>
            <div style="font-size:0.84rem;color:#fcc934;">${esc([p.schoolOrClub, p.heightWeight].filter(Boolean).join(' • '))}</div>
            <div style="display:grid;grid-template-columns:repeat(2,1fr);gap:8px;">
              <div style="padding:10px;border-radius:10px;background:rgba(255,255,255,0.05);">Games Logged: <strong>${p.gamesLogged ?? 0}</strong></div>
              <div style="padding:10px;border-radius:10px;background:rgba(255,255,255,0.05);">Career TDs: <strong>${p.careerTouchdowns ?? 0}</strong></div>
              <div style="padding:10px;border-radius:10px;background:rgba(255,255,255,0.05);">Career Points: <strong>${p.careerPoints ?? 0}</strong></div>
              <div style="padding:10px;border-radius:10px;background:rgba(255,255,255,0.05);">Best 40-Yd: <strong>${esc(p.combineBest40 || '—')}</strong></div>
            </div>
          </div>`
        );
      } else {
        onNotify?.(`Athlete Vault code ${athCode} not found.`);
      }
      return;
    }

    const lgCode = (params.get('league_hub') || '').trim().toUpperCase();
    if (/^[A-Z0-9]{4,12}$/.test(lgCode)) {
      localStorage.setItem(LEAGUE_PORTAL_CFG_KEY, JSON.stringify({ code: lgCode }));
      const r = await fetch(`/api/league-commissioner?code=${encodeURIComponent(lgCode)}`);
      if (r.ok) {
        const d = await r.json();
        const rows = (d.standings || [])
          .map((s, i) => `<div style="display:flex;justify-content:space-between;padding:6px 0;border-bottom:1px solid rgba(255,255,255,0.06);"><strong>#${i + 1} ${esc(s.team)}</strong><span>${s.w}-${s.l}-${s.t} (PF ${s.pf} / PA ${s.pa})</span></div>`)
          .join('');
        openModal(
          d.leagueName || `League Standings (${lgCode})`,
          `Verified Commissioner Hub • ${(d.games || []).length} games`,
          `<div class="oa-modal-section">${rows || 'No verified results submitted yet.'}</div>`
        );
      }
    }
  } catch {
    // ignore offline
  }
}
