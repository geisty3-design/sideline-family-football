// Sideline Family — Youth & BAYFL Compliance & Protest-Proofing Suite (Wave 22 / v8.4.0):
// 1. Live MPR Auto-Substitution Suggestor (Hub 3: Coach & Playbook)
// 2. BAYFL Tweener Varsity/JV Quarter & Snap-Cap Monitor (Hub 7: Leagues & Pro Live)
// 3. DOB & Grade-Cutoff Division Eligibility Verifier by Organization (Hub 7: Leagues & Pro Live)
// 4. Striper / Ball-Carrier & Flag 2-TD Cap Live Lineup Guard (Hub 3: Coach & Playbook)
// 5. Official Protest & Rule-Citation Bookmark Card (Hub 1: Game & Referee)
// 6. Certified Pre-Game Roster Exchange Sheet (.PNG & Print) (Hub 5: Team & Parents)
// Strictly zero artificial/pre-populated numbers or automatic Google Calendar writes.

import { getLevelById } from './presets.js';
import { loadBayflSeasonConfig } from './bayfl.js';

const MPR_AUTO_SUB_KEY = 'sideline_v84_mpr_auto_sub_v1';
const BAYFL_TWEENER_KEY = 'sideline_v84_bayfl_tweener_v1';
const DOB_ELIGIBILITY_KEY = 'sideline_v84_dob_eligibility_v1';
const STRIPER_GUARD_KEY = 'sideline_v84_striper_guard_v1';
const PROTEST_LOG_KEY = 'sideline_v84_protest_bookmarks_v1';
const ROSTER_EXCHANGE_KEY = 'sideline_v84_roster_exchange_v1';

function esc(val) {
  return String(val ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function loadJson(key, fallback) {
  try {
    const v = JSON.parse(localStorage.getItem(key) || 'null');
    return v ?? fallback;
  } catch {
    return fallback;
  }
}

function saveJson(key, val) {
  try {
    localStorage.setItem(key, JSON.stringify(val));
  } catch {
    // ignore storage quota errors
  }
}

function downloadTextFile(content, filename, mime = 'text/csv;charset=utf-8;') {
  const blob = new Blob([content], { type: mime });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1800);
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

function copyTextWithNotify(text, label, opts = {}) {
  if (navigator.clipboard && typeof navigator.clipboard.writeText === 'function') {
    navigator.clipboard.writeText(text).then(() => {
      if (typeof opts.onNotify === 'function') opts.onNotify(`Copied ${label} to clipboard`);
    });
  }
}

function formatClockMmSs(sec) {
  const s = Math.max(0, Math.floor(Number(sec) || 0));
  const m = Math.floor(s / 60);
  const r = s % 60;
  return `${m}:${String(r).padStart(2, '0')}`;
}

function inferDefaultMinPlays(levelId) {
  const id = String(levelId || '');
  if (id.includes('flag')) return 8;
  if (id.startsWith('bayfl_') || id.includes('youth') || id.includes('pop') || id.includes('ayf')) return 6;
  return 6;
}

function normalizeRosterList(familyRoster, sideFilter = 'all') {
  const arr = Array.isArray(familyRoster) ? familyRoster : [];
  return arr
    .filter((p) => p && p.name && (sideFilter === 'all' || !p.side || p.side === sideFilter))
    .slice()
    .sort((a, b) => {
      const ja = parseInt(String(a.jersey || '').replace(/\D+/g, ''), 10);
      const jb = parseInt(String(b.jersey || '').replace(/\D+/g, ''), 10);
      if (Number.isFinite(ja) && Number.isFinite(jb) && ja !== jb) return ja - jb;
      return String(a.name || '').localeCompare(String(b.name || ''));
    });
}

// ============================================================================
// 1. LIVE MPR AUTO-SUBSTITUTION SUGGESTOR (Hub 3: Coach & Playbook)
// ============================================================================

export function openLiveMprAutoSubSuggestorModal(game, familyRoster, openModal, opts = {}) {
  const defaultTarget = inferDefaultMinPlays(game?.levelId);
  const st = loadJson(MPR_AUTO_SUB_KEY, {
    sideFilter: 'home',
    targetPlays: defaultTarget,
    subWaveSize: 5,
    snapsByKey: {},
    excusedByKey: {},
  });

  const keyFor = (p) => `${p.side || 'home'}::${p.jersey || ''}::${p.name}`;

  const render = () => {
    const lvl = getLevelById(game?.levelId);
    const players = normalizeRosterList(familyRoster, st.sideFilter);
    const target = Math.max(1, Math.min(20, Number(st.targetPlays) || defaultTarget));
    const waveSize = Math.max(1, Math.min(11, Number(st.subWaveSize) || 5));

    const activePlayers = players.filter((p) => !st.excusedByKey[keyFor(p)]);
    const unmet = activePlayers
      .map((p) => ({
        player: p,
        key: keyFor(p),
        snaps: Math.max(0, Number(st.snapsByKey[keyFor(p)] || 0)),
      }))
      .filter((item) => item.snaps < target)
      .sort((a, b) => a.snaps - b.snaps);

    const metCount = activePlayers.length - unmet.length;
    const totalDeficitSnaps = unmet.reduce((acc, item) => acc + Math.max(0, target - item.snaps), 0);
    const nextWave = unmet.slice(0, waveSize);
    const currentPeriod = Number(game?.period || 1);
    const urgencyColor =
      unmet.length === 0 ? '#50e39a' : currentPeriod >= 4 ? '#ff5c6c' : currentPeriod === 3 ? '#fcc934' : '#38bdf8';

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:12px 14px;border-radius:14px;background:linear-gradient(135deg,rgba(19,43,33,0.85),rgba(12,20,31,0.94));border:1px solid rgba(80,227,154,0.32);">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
            <div>
              <div style="font-size:0.72rem;font-weight:900;letter-spacing:0.08em;color:#fcc934;text-transform:uppercase;">${esc(
                lvl?.name || 'Youth Division'
              )} • MPR Compliance</div>
              <div style="font-size:1.05rem;font-weight:900;color:#fff;margin-top:2px;">Live Minimum-Play Auto-Substitution Suggestor</div>
            </div>
            <span style="padding:4px 10px;border-radius:999px;background:rgba(15,23,34,0.85);border:1px solid ${urgencyColor};color:${urgencyColor};font-size:0.76rem;font-weight:900;">
              ${metCount}/${activePlayers.length} Cleared (${target}-Play Min)
            </span>
          </div>
          <div style="font-size:0.78rem;color:#cbd5e1;margin-top:6px;">
            Period Q${currentPeriod} (${formatClockMmSs(game?.clockSeconds)}) • Remaining MPR Deficit: <strong style="color:#fff;">${totalDeficitSnaps} player-snaps</strong> across <strong style="color:#fff;">${unmet.length}</strong> active athletes.
          </div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(135px,1fr));gap:8px;">
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.75rem;color:#94a3b8;font-weight:700;">
            Roster Side
            <select id="v84-mpr-side" style="padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);">
              <option value="home" ${st.sideFilter === 'home' ? 'selected' : ''}>Home (${esc(game?.homeName || 'Home')})</option>
              <option value="away" ${st.sideFilter === 'away' ? 'selected' : ''}>Away (${esc(game?.awayName || 'Away')})</option>
              <option value="all" ${st.sideFilter === 'all' ? 'selected' : ''}>All Saved Athletes</option>
            </select>
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.75rem;color:#94a3b8;font-weight:700;">
            Required Min Plays
            <input id="v84-mpr-target" type="number" min="1" max="20" value="${target}" style="padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);" />
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.75rem;color:#94a3b8;font-weight:700;">
            Sub Group Size
            <input id="v84-mpr-wave" type="number" min="1" max="11" value="${waveSize}" style="padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);" />
          </label>
        </div>

        <div style="padding:12px;border-radius:12px;background:rgba(15,23,34,0.88);border:1px solid rgba(252,201,52,0.32);">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
            <div style="font-size:0.8rem;font-weight:900;color:#fcc934;text-transform:uppercase;">Recommended Next-Drive Sub Group</div>
            ${
              nextWave.length > 0
                ? `<button id="v84-mpr-credit-wave" type="button" class="primary-btn" style="padding:6px 12px;font-size:0.78rem;">+1 Snap to Recommended ${nextWave.length}</button>`
                : ''
            }
          </div>
          ${
            players.length === 0
              ? `<div style="margin-top:8px;font-size:0.82rem;color:#94a3b8;">No athletes saved for this side yet. Add your real players in the Players tab—all snap counts start cleanly at 0.</div>`
              : nextWave.length === 0
              ? `<div style="margin-top:8px;font-size:0.86rem;font-weight:800;color:#50e39a;">✓ Every active athlete on this roster has met the ${target}-play minimum!</div>`
              : `<div style="display:flex;flex-wrap:wrap;gap:6px;margin-top:8px;">
                  ${nextWave
                    .map(
                      (item) => `<span style="padding:5px 10px;border-radius:999px;background:rgba(252,201,52,0.15);border:1px solid rgba(252,201,52,0.45);color:#fff;font-size:0.79rem;font-weight:800;">
                      #${esc(item.player.jersey || '—')} ${esc(item.player.name)} (${esc(item.player.position || 'ATH')}) • ${item.snaps}/${target}
                    </span>`
                    )
                    .join('')}
                </div>`
          }
        </div>

        <div style="display:flex;flex-direction:column;gap:6px;max-height:290px;overflow-y:auto;">
          ${players
            .map((p) => {
              const k = keyFor(p);
              const snaps = Math.max(0, Number(st.snapsByKey[k] || 0));
              const excused = Boolean(st.excusedByKey[k]);
              const cleared = !excused && snaps >= target;
              return `
                <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;padding:8px 10px;border-radius:10px;background:rgba(12,18,28,0.86);border:1px solid ${
                  excused
                    ? 'rgba(148,163,184,0.22)'
                    : cleared
                    ? 'rgba(80,227,154,0.38)'
                    : 'rgba(255,255,255,0.09)'
                };">
                  <div>
                    <div style="font-weight:800;color:${excused ? '#94a3b8' : '#fff'};font-size:0.86rem;">
                      #${esc(p.jersey || '—')} ${esc(p.name)} <span style="color:#94a3b8;font-weight:700;">(${esc(
                p.position || 'ATH'
              )})</span>
                    </div>
                    <div style="font-size:0.73rem;color:${
                      excused ? '#94a3b8' : cleared ? '#50e39a' : '#fcc934'
                    };font-weight:800;">
                      ${
                        excused
                          ? 'Excused / DNP (Excluded from MPR)'
                          : cleared
                          ? `✓ MPR Met (${snaps}/${target} plays)`
                          : `Needs ${target - snaps} more play${target - snaps === 1 ? '' : 's'} (${snaps}/${target})`
                      }
                    </div>
                  </div>
                  <div style="display:flex;align-items:center;gap:5px;">
                    <button type="button" data-v84-mpr-minus="${esc(k)}" style="padding:5px 9px;border-radius:8px;background:#16202c;color:#fff;border:1px solid rgba(255,255,255,0.14);cursor:pointer;font-weight:900;">−</button>
                    <button type="button" data-v84-mpr-plus="${esc(k)}" style="padding:5px 10px;border-radius:8px;background:rgba(80,227,154,0.18);color:#50e39a;border:1px solid rgba(80,227,154,0.45);cursor:pointer;font-weight:900;">+1</button>
                    <button type="button" data-v84-mpr-exc="${esc(k)}" style="padding:5px 8px;border-radius:8px;background:transparent;color:#94a3b8;border:1px solid rgba(255,255,255,0.14);cursor:pointer;font-size:0.72rem;font-weight:800;">${
                excused ? 'Active' : 'DNP'
              }</button>
                  </div>
                </div>
              `;
            })
            .join('')}
        </div>

        <div style="display:flex;justify-content:space-between;gap:8px;flex-wrap:wrap;">
          <button id="v84-mpr-reset" type="button" class="secondary-btn" style="padding:7px 12px;font-size:0.78rem;">Reset Game Snaps to 0</button>
          <div style="display:flex;gap:8px;">
            <button id="v84-mpr-copy" type="button" class="secondary-btn" style="padding:7px 12px;font-size:0.78rem;">Copy Sub List</button>
            <button id="v84-mpr-csv" type="button" class="primary-btn" style="padding:7px 12px;font-size:0.78rem;">Export MPR Audit .CSV</button>
          </div>
        </div>
      </div>
    `;

    openModal('Live MPR Auto-Substitution Suggestor', html);

    document.getElementById('v84-mpr-side')?.addEventListener('change', (e) => {
      st.sideFilter = e.target.value;
      saveJson(MPR_AUTO_SUB_KEY, st);
      render();
    });
    document.getElementById('v84-mpr-target')?.addEventListener('change', (e) => {
      st.targetPlays = Math.max(1, Math.min(20, parseInt(e.target.value || '6', 10) || 6));
      saveJson(MPR_AUTO_SUB_KEY, st);
      render();
    });
    document.getElementById('v84-mpr-wave')?.addEventListener('change', (e) => {
      st.subWaveSize = Math.max(1, Math.min(11, parseInt(e.target.value || '5', 10) || 5));
      saveJson(MPR_AUTO_SUB_KEY, st);
      render();
    });

    document.getElementById('v84-mpr-credit-wave')?.addEventListener('click', () => {
      nextWave.forEach((item) => {
        st.snapsByKey[item.key] = Math.max(0, Number(st.snapsByKey[item.key] || 0)) + 1;
      });
      saveJson(MPR_AUTO_SUB_KEY, st);
      render();
    });

    document.querySelectorAll('[data-v84-mpr-plus]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const k = btn.getAttribute('data-v84-mpr-plus');
        st.snapsByKey[k] = Math.max(0, Number(st.snapsByKey[k] || 0)) + 1;
        saveJson(MPR_AUTO_SUB_KEY, st);
        render();
      });
    });

    document.querySelectorAll('[data-v84-mpr-minus]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const k = btn.getAttribute('data-v84-mpr-minus');
        st.snapsByKey[k] = Math.max(0, Number(st.snapsByKey[k] || 0) - 1);
        saveJson(MPR_AUTO_SUB_KEY, st);
        render();
      });
    });

    document.querySelectorAll('[data-v84-mpr-exc]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const k = btn.getAttribute('data-v84-mpr-exc');
        st.excusedByKey[k] = !st.excusedByKey[k];
        saveJson(MPR_AUTO_SUB_KEY, st);
        render();
      });
    });

    document.getElementById('v84-mpr-reset')?.addEventListener('click', () => {
      st.snapsByKey = {};
      saveJson(MPR_AUTO_SUB_KEY, st);
      render();
    });

    document.getElementById('v84-mpr-copy')?.addEventListener('click', () => {
      const summary =
        nextWave.length === 0
          ? `MPR Cleared (${target}-play min): ${metCount}/${activePlayers.length} athletes met.`
          : `Next MPR Sub Group (${target}-play min): ` +
            nextWave.map((x) => `#${x.player.jersey || '-'} ${x.player.name} (${x.snaps}/${target})`).join(', ');
      copyTextWithNotify(summary, 'MPR Sub Group', opts);
    });

    document.getElementById('v84-mpr-csv')?.addEventListener('click', () => {
      const rows = ['Jersey,Athlete,Position,Side,Snaps,Target_Plays,Status'];
      players.forEach((p) => {
        const k = keyFor(p);
        const snaps = Math.max(0, Number(st.snapsByKey[k] || 0));
        const excused = Boolean(st.excusedByKey[k]);
        const status = excused ? 'EXCUSED_DNP' : snaps >= target ? 'CLEARED' : 'NEEDS_SNAPS';
        rows.push(
          `"${String(p.jersey || '').replace(/"/g, '""')}","${String(p.name || '').replace(/"/g, '""')}","${String(
            p.position || ''
          ).replace(/"/g, '""')}","${p.side || ''}",${snaps},${target},${status}`
        );
      });
      downloadTextFile(rows.join('\n'), 'mpr-compliance-audit.csv');
    });
  };

  render();
}

// ============================================================================
// 2. BAYFL TWEENER VARSITY/JV QUARTER & SNAP-CAP MONITOR (Hub 7: Leagues)
// ============================================================================

export function openBayflTweenerMonitorModal(game, familyRoster, openModal, opts = {}) {
  const st = loadJson(BAYFL_TWEENER_KEY, {
    weekLabel: 'Week 1',
    divisionGroup: 'Midgets (Varsity / JV)',
    entries: [],
  });

  const render = () => {
    const bayflCfg = loadBayflSeasonConfig();
    const roster = normalizeRosterList(familyRoster, 'all');

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:12px 14px;border-radius:14px;background:linear-gradient(135deg,rgba(36,28,12,0.9),rgba(12,19,30,0.95));border:1px solid rgba(252,201,52,0.38);">
          <div style="font-size:0.72rem;font-weight:900;letter-spacing:0.08em;color:#fcc934;text-transform:uppercase;">BAYFL ${esc(
            bayflCfg.seasonYear
          )} Bylaws • Tweener &amp; Article XV Guard</div>
          <div style="font-size:1.03rem;font-weight:900;color:#fff;margin-top:2px;">Varsity / JV Tweener Quarter &amp; Snap-Cap Monitor</div>
          <div style="font-size:0.77rem;color:#cbd5e1;margin-top:5px;">
            Tracks Sunday Varsity participation (&gt;50% Varsity threshold = 3+ Varsity quarters locks out JV dominance), Saturday JV 6-play minimum balance, and Article XV 7-full-day Saturday-to-Sunday ejection suspension hold.
          </div>
        </div>

        <div style="display:grid;grid-template-columns:1fr 1.4fr;gap:8px;">
          <input id="v84-tw-week" type="text" value="${esc(st.weekLabel)}" placeholder="Week (e.g. Week 3)" style="padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);" />
          <select id="v84-tw-div" style="padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);">
            ${['Mighty Mites (Varsity / JV)', 'Mites (Varsity / JV)', 'Midgets (Varsity / JV)']
              .map((d) => `<option value="${esc(d)}" ${st.divisionGroup === d ? 'selected' : ''}>${esc(d)}</option>`)
              .join('')}
          </select>
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          ${
            roster.length > 0
              ? `<select id="v84-tw-roster-pick" style="flex:1;min-width:170px;padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);">
                  <option value="">Pick saved athlete to designate as Tweener...</option>
                  ${roster
                    .map(
                      (p, idx) =>
                        `<option value="${idx}">#${esc(p.jersey || '—')} ${esc(p.name)} (${esc(p.position || 'ATH')})</option>`
                    )
                    .join('')}
                </select>`
              : ''
          }
          <input id="v84-tw-custom-name" type="text" placeholder="Or enter #Jersey &amp; Tweener Name" style="flex:1;min-width:170px;padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);" />
          <button id="v84-tw-add" type="button" class="primary-btn" style="padding:8px 14px;">+ Add Tweener</button>
        </div>

        <div style="display:flex;flex-direction:column;gap:8px;max-height:310px;overflow-y:auto;">
          ${
            st.entries.length === 0
              ? `<div style="padding:14px;border-radius:12px;background:rgba(15,23,34,0.75);border:1px dashed rgba(255,255,255,0.15);color:#94a3b8;font-size:0.82rem;">
                  No Tweeners logged yet (starts cleanly at 0). Add any dual-rostered Varsity/JV athlete above to monitor Varsity quarters, JV snaps, and 7-day ejection holds.
                </div>`
              : st.entries
                  .map((e, idx) => {
                    const varQtrs = Math.max(0, Math.min(4, Number(e.varsityQuarters || 0)));
                    const jvQtrs = Math.max(0, Math.min(4, Number(e.jvQuarters || 0)));
                    const varSnaps = Math.max(0, Number(e.varsitySnaps || 0));
                    const jvSnaps = Math.max(0, Number(e.jvSnaps || 0));
                    const over50Varsity = varQtrs >= 3;
                    const ejectedHold = Boolean(e.satJvEjected);
                    const badgeColor = ejectedHold ? '#ff5c6c' : over50Varsity ? '#fcc934' : '#50e39a';
                    const statusLabel = ejectedHold
                      ? 'SUSPENDED 7 FULL DAYS (Thru Next Sunday • Art. XV)'
                      : over50Varsity
                      ? '>50% VARSITY PLAYER (3+ Varsity Qtrs — Restricted JV Eligibility)'
                      : 'TWEENER ELIGIBLE (<=50% Varsity Qtrs)';
                    return `
                      <div style="padding:10px 12px;border-radius:12px;background:rgba(12,19,29,0.9);border:1px solid ${badgeColor};display:flex;flex-direction:column;gap:8px;">
                        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
                          <div>
                            <div style="font-weight:900;color:#fff;font-size:0.9rem;">${esc(e.label)}</div>
                            <div style="font-size:0.73rem;font-weight:800;color:${badgeColor};">${esc(statusLabel)}</div>
                          </div>
                          <button type="button" data-v84-tw-del="${idx}" style="padding:4px 8px;border-radius:8px;background:transparent;color:#94a3b8;border:1px solid rgba(255,255,255,0.14);cursor:pointer;">✕</button>
                        </div>
                        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(130px,1fr));gap:6px;font-size:0.76rem;">
                          <div style="padding:6px 8px;border-radius:8px;background:#0b111a;display:flex;justify-content:space-between;align-items:center;">
                            <span style="color:#94a3b8;">Sun Varsity Qtrs: <strong style="color:#fff;">${varQtrs}/4</strong></span>
                            <span>
                              <button type="button" data-v84-tw-vq="${idx}" data-delta="-1" style="padding:2px 7px;border-radius:6px;background:#1a2636;color:#fff;border:none;cursor:pointer;">−</button>
                              <button type="button" data-v84-tw-vq="${idx}" data-delta="1" style="padding:2px 7px;border-radius:6px;background:#1f6e43;color:#fff;border:none;cursor:pointer;">+</button>
                            </span>
                          </div>
                          <div style="padding:6px 8px;border-radius:8px;background:#0b111a;display:flex;justify-content:space-between;align-items:center;">
                            <span style="color:#94a3b8;">Sun Varsity Snaps: <strong style="color:#fff;">${varSnaps}</strong></span>
                            <span>
                              <button type="button" data-v84-tw-vs="${idx}" data-delta="-1" style="padding:2px 7px;border-radius:6px;background:#1a2636;color:#fff;border:none;cursor:pointer;">−</button>
                              <button type="button" data-v84-tw-vs="${idx}" data-delta="1" style="padding:2px 7px;border-radius:6px;background:#1f6e43;color:#fff;border:none;cursor:pointer;">+</button>
                            </span>
                          </div>
                          <div style="padding:6px 8px;border-radius:8px;background:#0b111a;display:flex;justify-content:space-between;align-items:center;">
                            <span style="color:#94a3b8;">Sat JV Qtrs: <strong style="color:#fff;">${jvQtrs}/4</strong></span>
                            <span>
                              <button type="button" data-v84-tw-jq="${idx}" data-delta="-1" style="padding:2px 7px;border-radius:6px;background:#1a2636;color:#fff;border:none;cursor:pointer;">−</button>
                              <button type="button" data-v84-tw-jq="${idx}" data-delta="1" style="padding:2px 7px;border-radius:6px;background:#1e3a5f;color:#fff;border:none;cursor:pointer;">+</button>
                            </span>
                          </div>
                          <div style="padding:6px 8px;border-radius:8px;background:#0b111a;display:flex;justify-content:space-between;align-items:center;">
                            <span style="color:#94a3b8;">Sat JV Snaps: <strong style="color:#fff;">${jvSnaps}</strong></span>
                            <span>
                              <button type="button" data-v84-tw-js="${idx}" data-delta="-1" style="padding:2px 7px;border-radius:6px;background:#1a2636;color:#fff;border:none;cursor:pointer;">−</button>
                              <button type="button" data-v84-tw-js="${idx}" data-delta="1" style="padding:2px 7px;border-radius:6px;background:#1e3a5f;color:#fff;border:none;cursor:pointer;">+</button>
                            </span>
                          </div>
                        </div>
                        <label style="display:flex;align-items:center;gap:7px;font-size:0.75rem;color:#fca5a5;cursor:pointer;">
                          <input type="checkbox" data-v84-tw-ej="${idx}" ${ejectedHold ? 'checked' : ''} />
                          <span>Article XV Saturday JV Ejection Hold (Locks out Sunday Varsity + 7 full days)</span>
                        </label>
                      </div>
                    `;
                  })
                  .join('')
          }
        </div>

        ${
          st.entries.length > 0
            ? `<div style="display:flex;justify-content:flex-end;gap:8px;">
                <button id="v84-tw-copy" type="button" class="secondary-btn" style="padding:7px 12px;font-size:0.78rem;">Copy Weekend Report</button>
                <button id="v84-tw-csv" type="button" class="primary-btn" style="padding:7px 12px;font-size:0.78rem;">Export Tweener .CSV</button>
              </div>`
            : ''
        }
      </div>
    `;

    openModal('BAYFL Tweener Varsity / JV Monitor', html);

    document.getElementById('v84-tw-week')?.addEventListener('change', (e) => {
      st.weekLabel = e.target.value.trim() || 'Week 1';
      saveJson(BAYFL_TWEENER_KEY, st);
    });
    document.getElementById('v84-tw-div')?.addEventListener('change', (e) => {
      st.divisionGroup = e.target.value;
      saveJson(BAYFL_TWEENER_KEY, st);
    });

    document.getElementById('v84-tw-add')?.addEventListener('click', () => {
      const pickEl = document.getElementById('v84-tw-roster-pick');
      const customEl = document.getElementById('v84-tw-custom-name');
      let label = customEl?.value?.trim() || '';
      if (!label && pickEl && pickEl.value !== '') {
        const p = roster[Number(pickEl.value)];
        if (p) label = `#${p.jersey || '—'} ${p.name} (${p.position || 'ATH'})`;
      }
      if (!label) return;
      st.entries.push({
        label,
        varsityQuarters: 0,
        varsitySnaps: 0,
        jvQuarters: 0,
        jvSnaps: 0,
        satJvEjected: false,
      });
      saveJson(BAYFL_TWEENER_KEY, st);
      render();
    });

    const bindStepper = (attr, field, maxVal) => {
      document.querySelectorAll(`[${attr}]`).forEach((btn) => {
        btn.addEventListener('click', () => {
          const idx = Number(btn.getAttribute(attr));
          const delta = Number(btn.getAttribute('data-delta') || 0);
          const item = st.entries[idx];
          if (!item) return;
          item[field] = Math.max(0, Math.min(maxVal, Number(item[field] || 0) + delta));
          saveJson(BAYFL_TWEENER_KEY, st);
          render();
        });
      });
    };

    bindStepper('data-v84-tw-vq', 'varsityQuarters', 4);
    bindStepper('data-v84-tw-vs', 'varsitySnaps', 99);
    bindStepper('data-v84-tw-jq', 'jvQuarters', 4);
    bindStepper('data-v84-tw-js', 'jvSnaps', 99);

    document.querySelectorAll('[data-v84-tw-ej]').forEach((cb) => {
      cb.addEventListener('change', () => {
        const idx = Number(cb.getAttribute('data-v84-tw-ej'));
        if (st.entries[idx]) {
          st.entries[idx].satJvEjected = cb.checked;
          saveJson(BAYFL_TWEENER_KEY, st);
          render();
        }
      });
    });

    document.querySelectorAll('[data-v84-tw-del]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const idx = Number(btn.getAttribute('data-v84-tw-del'));
        st.entries.splice(idx, 1);
        saveJson(BAYFL_TWEENER_KEY, st);
        render();
      });
    });

    document.getElementById('v84-tw-copy')?.addEventListener('click', () => {
      const lines = [
        `BAYFL Tweener Log • ${st.weekLabel} • ${st.divisionGroup}`,
        ...st.entries.map(
          (e) =>
            `- ${e.label}: Sun Varsity ${e.varsityQuarters}/4 Qtrs (${e.varsitySnaps} snaps) | Sat JV ${e.jvQuarters}/4 Qtrs (${e.jvSnaps} snaps)${
              e.satJvEjected ? ' [7-DAY EJECTION HOLD]' : e.varsityQuarters >= 3 ? ' [>50% VARSITY]' : ''
            }`
        ),
      ];
      copyTextWithNotify(lines.join('\n'), 'BAYFL Tweener Report', opts);
    });

    document.getElementById('v84-tw-csv')?.addEventListener('click', () => {
      const rows = ['Week,Division,Athlete,Sun_Varsity_Qtrs,Sun_Varsity_Snaps,Sat_JV_Qtrs,Sat_JV_Snaps,Status'];
      st.entries.forEach((e) => {
        const status = e.satJvEjected
          ? 'SUSPENDED_7_DAYS'
          : e.varsityQuarters >= 3
          ? 'OVER_50PCT_VARSITY'
          : 'ELIGIBLE_TWEENER';
        rows.push(
          `"${st.weekLabel}","${st.divisionGroup}","${String(e.label).replace(/"/g, '""')}",${e.varsityQuarters},${
            e.varsitySnaps
          },${e.jvQuarters},${e.jvSnaps},${status}`
        );
      });
      downloadTextFile(rows.join('\n'), 'bayfl-tweener-audit.csv');
    });
  };

  render();
}

// ============================================================================
// 3. DOB & GRADE-CUTOFF DIVISION ELIGIBILITY VERIFIER (Hub 7: Leagues)
// ============================================================================

export function evaluateYouthEligibility(orgId, seasonYear, dobIso, gradeNum, dualSchoolTeam, birthCertVerified) {
  const yr = Number(seasonYear) || 2026;
  const parts = String(dobIso || '').split('-').map((x) => parseInt(x, 10));
  if (parts.length !== 3 || !parts[0] || !parts[1] || !parts[2]) {
    return { valid: false, summary: 'Enter a valid Date of Birth (YYYY-MM-DD).' };
  }
  const [bYear, bMonth, bDay] = parts;

  //Cutoff month/day by Governing Organization
  let cutoffMonth = 7;
  let cutoffDay = 1; // BAYFL Article VII: "prior to July 1st" -> age on June 30 / July 1st birthday check
  let cutoffLabel = `July 1, ${yr}`;

  if (orgId === 'pop_ayf') {
    cutoffMonth = 7;
    cutoffDay = 31;
    cutoffLabel = `July 31, ${yr}`;
  } else if (orgId === 'nfl_flag') {
    cutoffMonth = 8;
    cutoffDay = 1;
    cutoffLabel = `August 1, ${yr}`;
  } else if (orgId === 'nfhs_hs') {
    cutoffMonth = 9;
    cutoffDay = 1;
    cutoffLabel = `September 1, ${yr}`;
  }

  // Exact age prior to / as of cutoff
  let ageAtCutoff = yr - bYear;
  if (orgId === 'bayfl') {
    // BAYFL: "May not turn X prior to July 1st" -> turning X ON July 1st IS eligible; turning X on June 30 or earlier means already X prior to July 1st
    const turnedBeforeJuly1 = bMonth < 7;
    ageAtCutoff = turnedBeforeJuly1 ? yr - bYear : yr - bYear - 1;
  } else {
    if (bMonth > cutoffMonth || (bMonth === cutoffMonth && bDay > cutoffDay)) {
      ageAtCutoff -= 1;
    }
  }

  const grade = Number(gradeNum) || 0;
  let division = '';
  let eligible = true;
  const warnings = [];

  if (orgId === 'bayfl') {
    if (grade >= 8) {
      eligible = false;
      division = 'INELIGIBLE (BAYFL Art. VII: 8th Graders Strictly Ineligible)';
      warnings.push('Article VII: Any 8th-grade student is strictly ineligible regardless of age.');
    } else if (dualSchoolTeam) {
      eligible = false;
      division = 'INELIGIBLE (BAYFL Art. VII: Dual Jr. High Participation Forfeit)';
      warnings.push('Article VII: Dual participation on a Junior High football squad forfeits BAYFL games.');
    } else if (ageAtCutoff < 7) {
      division = 'BAYFL Flag (<7 prior to July 1) — may play up in Mighty Mites w/ consent';
    } else if (ageAtCutoff < 9) {
      division = 'BAYFL Mighty Mites Varsity / JV (<9 prior to July 1)';
    } else if (ageAtCutoff < 11) {
      division = 'BAYFL Mites Varsity / JV (<11 prior to July 1)';
    } else if (ageAtCutoff < 13) {
      division = 'BAYFL Midgets Varsity / JV (<13 prior to July 1 & Grade <= 7)';
    } else {
      eligible = false;
      division = 'INELIGIBLE (Turned 13 prior to July 1st)';
    }
    if (!birthCertVerified) {
      warnings.push('Gov-seal Birth Certificate still pending (due prior to Week 1; Sept 30 final add deadline).');
    }
  } else if (orgId === 'pop_ayf') {
    if (ageAtCutoff <= 6) division = '6U Flag / Tiny-Mite';
    else if (ageAtCutoff <= 8) division = '8U Division';
    else if (ageAtCutoff <= 10) division = '10U Division';
    else if (ageAtCutoff <= 12) division = '12U Division';
    else if (ageAtCutoff <= 14 && grade <= 8) division = '14U Division (8th Grade & Under)';
    else {
      eligible = false;
      division = 'Exceeds 14U Youth Age/Grade Ceiling';
    }
  } else if (orgId === 'nfl_flag') {
    if (ageAtCutoff <= 6) division = 'NFL FLAG 6U';
    else if (ageAtCutoff <= 8) division = 'NFL FLAG 8U';
    else if (ageAtCutoff <= 10) division = 'NFL FLAG 10U';
    else if (ageAtCutoff <= 12) division = 'NFL FLAG 12U';
    else if (ageAtCutoff <= 14) division = 'NFL FLAG 14U';
    else if (ageAtCutoff <= 17) division = 'NFL FLAG High School Girls / Boys 17U';
    else {
      eligible = false;
      division = 'Adult Flag Division Only (18+)';
    }
  } else {
    if (ageAtCutoff >= 19) {
      eligible = false;
      division = 'INELIGIBLE (NFHS 19-Year-Old Age Limit Reached)';
    } else if (grade >= 9 && grade <= 12) {
      division = `NFHS High School Eligible (Grade ${grade} • Cutoff Age ${ageAtCutoff})`;
    } else {
      division = `Sub-Varsity / Middle School (Grade ${grade || '—'} • Cutoff Age ${ageAtCutoff})`;
    }
  }

  return {
    valid: true,
    cutoffLabel,
    ageAtCutoff,
    eligible,
    division,
    warnings,
  };
}

export function openDobEligibilityVerifierModal(openModal, opts = {}) {
  const bayflCfg = loadBayflSeasonConfig();
  const st = loadJson(DOB_ELIGIBILITY_KEY, {
    orgId: 'bayfl',
    seasonYear: bayflCfg.seasonYear || '2026',
    records: [],
  });

  const render = () => {
    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:12px 14px;border-radius:14px;background:linear-gradient(135deg,rgba(20,37,56,0.92),rgba(11,17,26,0.96));border:1px solid rgba(56,189,248,0.35);">
          <div style="font-size:0.72rem;font-weight:900;letter-spacing:0.08em;color:#38bdf8;text-transform:uppercase;">By Governing Organization • Protest-Proof Roster Audit</div>
          <div style="font-size:1.03rem;font-weight:900;color:#fff;margin-top:2px;">DOB &amp; Grade-Cutoff Division Eligibility Verifier</div>
          <div style="font-size:0.77rem;color:#cbd5e1;margin-top:4px;">
            Verifies exact cutoff-date age, BAYFL Article VII 8th-grade &amp; dual Jr.-High prohibitions, government-seal birth certificate status, and Pop Warner / AYF / NFL FLAG / NFHS age brackets.
          </div>
        </div>

        <div style="display:grid;grid-template-columns:1.5fr 0.8fr;gap:8px;">
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.74rem;color:#94a3b8;font-weight:700;">
            Governing Organization
            <select id="v84-elig-org" style="padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);">
              <option value="bayfl" ${st.orgId === 'bayfl' ? 'selected' : ''}>BAYFL (July 1st Cutoff + No 8th Grade / Jr. High)</option>
              <option value="pop_ayf" ${st.orgId === 'pop_ayf' ? 'selected' : ''}>Pop Warner / AYF (July 31st • 6U–14U)</option>
              <option value="nfl_flag" ${st.orgId === 'nfl_flag' ? 'selected' : ''}>NFL FLAG / USA Football (Aug 1st • 6U–17U)</option>
              <option value="nfhs_hs" ${st.orgId === 'nfhs_hs' ? 'selected' : ''}>NFHS High School (19-Yr Cap • Grades 9–12)</option>
            </select>
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.74rem;color:#94a3b8;font-weight:700;">
            Season Year
            <select id="v84-elig-year" style="padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);">
              <option value="2026" ${String(st.seasonYear) === '2026' ? 'selected' : ''}>2026 Season</option>
              <option value="2027" ${String(st.seasonYear) === '2027' ? 'selected' : ''}>2027 Season</option>
            </select>
          </label>
        </div>

        <div style="padding:12px;border-radius:12px;background:rgba(15,23,34,0.88);border:1px solid rgba(255,255,255,0.1);display:flex;flex-direction:column;gap:8px;">
          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(130px,1fr));gap:8px;">
            <input id="v84-elig-name" type="text" placeholder="#Jersey &amp; Athlete Name" style="padding:8px 10px;border-radius:10px;background:#0a1018;color:#fff;border:1px solid rgba(255,255,255,0.14);" />
            <input id="v84-elig-dob" type="date" style="padding:8px 10px;border-radius:10px;background:#0a1018;color:#fff;border:1px solid rgba(255,255,255,0.14);" />
            <select id="v84-elig-grade" style="padding:8px 10px;border-radius:10px;background:#0a1018;color:#fff;border:1px solid rgba(255,255,255,0.14);">
              <option value="1">1st Grade &amp; Under</option>
              <option value="2">2nd Grade</option>
              <option value="3">3rd Grade</option>
              <option value="4">4th Grade</option>
              <option value="5" selected>5th Grade</option>
              <option value="6">6th Grade</option>
              <option value="7">7th Grade</option>
              <option value="8">8th Grade</option>
              <option value="9">9th Grade (HS)</option>
              <option value="10">10th Grade (HS)</option>
              <option value="11">11th Grade (HS)</option>
              <option value="12">12th Grade (HS)</option>
            </select>
          </div>
          <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;">
            <div style="display:flex;gap:14px;flex-wrap:wrap;font-size:0.76rem;color:#cbd5e1;">
              <label style="display:flex;align-items:center;gap:6px;cursor:pointer;">
                <input id="v84-elig-cert" type="checkbox" checked />
                <span>Gov-Seal Birth Cert Verified</span>
              </label>
              <label style="display:flex;align-items:center;gap:6px;cursor:pointer;color:#fca5a5;">
                <input id="v84-elig-jrhigh" type="checkbox" />
                <span>On Dual Jr. High Roster</span>
              </label>
            </div>
            <button id="v84-elig-verify-add" type="button" class="primary-btn" style="padding:7px 14px;font-size:0.8rem;">Verify &amp; Log Athlete</button>
          </div>
        </div>

        <div style="display:flex;flex-direction:column;gap:7px;max-height:280px;overflow-y:auto;">
          ${
            st.records.length === 0
              ? `<div style="padding:13px;border-radius:12px;background:rgba(15,23,34,0.7);border:1px dashed rgba(255,255,255,0.14);color:#94a3b8;font-size:0.81rem;">
                  No athletes verified yet. Enter an athlete's real Date of Birth and grade above to compute their official ${esc(
                    st.seasonYear
                  )} division placement.
                </div>`
              : st.records
                  .map(
                    (r, idx) => `
                  <div style="padding:9px 11px;border-radius:11px;background:rgba(12,18,28,0.9);border:1px solid ${
                    r.eligible ? 'rgba(80,227,154,0.4)' : 'rgba(255,92,108,0.5)'
                  };display:flex;justify-content:space-between;align-items:center;gap:8px;">
                    <div>
                      <div style="font-weight:900;color:#fff;font-size:0.86rem;">
                        ${esc(r.name)} <span style="color:#94a3b8;font-weight:700;">• DOB ${esc(r.dob)} • Grade ${esc(
                      r.grade
                    )} (${esc(r.seasonYear)})</span>
                      </div>
                      <div style="font-size:0.76rem;font-weight:800;color:${r.eligible ? '#50e39a' : '#ff5c6c'};margin-top:2px;">
                        ${r.eligible ? '✓' : '✕'} ${esc(r.division)} (Cutoff Age: ${esc(r.ageAtCutoff)})
                      </div>
                      ${
                        Array.isArray(r.warnings) && r.warnings.length > 0
                          ? `<div style="font-size:0.72rem;color:#fcc934;margin-top:2px;">⚠ ${esc(r.warnings.join(' • '))}</div>`
                          : ''
                      }
                    </div>
                    <button type="button" data-v84-elig-del="${idx}" style="padding:4px 8px;border-radius:8px;background:transparent;color:#94a3b8;border:1px solid rgba(255,255,255,0.14);cursor:pointer;">✕</button>
                  </div>`
                  )
                  .join('')
          }
        </div>

        ${
          st.records.length > 0
            ? `<div style="display:flex;justify-content:flex-end;">
                <button id="v84-elig-csv" type="button" class="primary-btn" style="padding:7px 14px;font-size:0.79rem;">Export Eligibility Binder .CSV</button>
              </div>`
            : ''
        }
      </div>
    `;

    openModal('DOB & Grade-Cutoff Eligibility Verifier', html);

    document.getElementById('v84-elig-org')?.addEventListener('change', (e) => {
      st.orgId = e.target.value;
      saveJson(DOB_ELIGIBILITY_KEY, st);
      render();
    });
    document.getElementById('v84-elig-year')?.addEventListener('change', (e) => {
      st.seasonYear = e.target.value;
      saveJson(DOB_ELIGIBILITY_KEY, st);
      render();
    });

    document.getElementById('v84-elig-verify-add')?.addEventListener('click', () => {
      const name = document.getElementById('v84-elig-name')?.value?.trim() || '';
      const dob = document.getElementById('v84-elig-dob')?.value || '';
      const grade = parseInt(document.getElementById('v84-elig-grade')?.value || '5', 10);
      const cert = Boolean(document.getElementById('v84-elig-cert')?.checked);
      const jrHigh = Boolean(document.getElementById('v84-elig-jrhigh')?.checked);
      if (!name || !dob) {
        if (typeof opts.onNotify === 'function') opts.onNotify('Enter athlete name and Date of Birth first');
        return;
      }
      const res = evaluateYouthEligibility(st.orgId, st.seasonYear, dob, grade, jrHigh, cert);
      if (!res.valid) return;
      st.records.unshift({
        name,
        dob,
        grade,
        orgId: st.orgId,
        seasonYear: st.seasonYear,
        birthCertVerified: cert,
        ageAtCutoff: res.ageAtCutoff,
        eligible: res.eligible,
        division: res.division,
        warnings: res.warnings,
      });
      saveJson(DOB_ELIGIBILITY_KEY, st);
      render();
    });

    document.querySelectorAll('[data-v84-elig-del]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const idx = Number(btn.getAttribute('data-v84-elig-del'));
        st.records.splice(idx, 1);
        saveJson(DOB_ELIGIBILITY_KEY, st);
        render();
      });
    });

    document.getElementById('v84-elig-csv')?.addEventListener('click', () => {
      const rows = ['Athlete,DOB,Grade,Season,Organization,Cutoff_Age,Eligible,Assigned_Division,Birth_Cert_Verified,Notes'];
      st.records.forEach((r) => {
        rows.push(
          `"${String(r.name).replace(/"/g, '""')}","${r.dob}",${r.grade},"${r.seasonYear}","${r.orgId}",${
            r.ageAtCutoff
          },${r.eligible ? 'YES' : 'NO'},"${String(r.division).replace(/"/g, '""')}",${
            r.birthCertVerified ? 'VERIFIED' : 'PENDING'
          },"${String((r.warnings || []).join('; ')).replace(/"/g, '""')}"`
        );
      });
      downloadTextFile(rows.join('\n'), 'division-eligibility-binder.csv');
    });
  };

  render();
}

// ============================================================================
// 4. STRIPER / BALL-CARRIER & BAYFL FLAG 2-TD CAP GUARD (Hub 3: Coaching)
// ============================================================================

export function openStriperBallCarrierGuardModal(game, familyRoster, openModal, opts = {}) {
  const st = loadJson(STRIPER_GUARD_KEY, {
    sideFilter: 'home',
    stripersByKey: {},
    flagHalf1Tds: {},
    flagHalf2Tds: {},
    testCarrierKey: '',
    testAlignment: 'backfield_skill',
  });

  const keyFor = (p) => `${p.side || 'home'}::${p.jersey || ''}::${p.name}`;

  const render = () => {
    const players = normalizeRosterList(familyRoster, st.sideFilter);
    const isFlag2TdCap = String(game?.levelId || '') === 'bayfl_flag';
    const currentHalf = Number(game?.period || 1) <= 2 && !isFlag2TdCap ? 1 : Number(game?.period || 1) <= 1 ? 1 : 2;
    const selectedCarrier = players.find((p) => keyFor(p) === st.testCarrierKey) || players[0] || null;
    const carrierKey = selectedCarrier ? keyFor(selectedCarrier) : '';
    const isStriper = Boolean(carrierKey && st.stripersByKey[carrierKey]);
    const h1Tds = Number((carrierKey && st.flagHalf1Tds[carrierKey]) || 0);
    const h2Tds = Number((carrierKey && st.flagHalf2Tds[carrierKey]) || 0);
    const activeHalfTds = currentHalf === 1 ? h1Tds : h2Tds;

    let rulingOk = true;
    let rulingMsg = 'LEGAL BALL-CARRIER & ALIGNMENT';
    if (!selectedCarrier) {
      rulingMsg = 'Add athletes to your roster to test ball-carrier & striper legality.';
    } else if (isStriper && st.testAlignment !== 'interior_line') {
      rulingOk = false;
      rulingMsg = `ILLEGAL ALIGNMENT / BALL-CARRIER: #${selectedCarrier.jersey || '—'} ${selectedCarrier.name} is designated Helmet Striper (Interior Line Only — cannot align in backfield or advance a planned handoff/pass).`;
    } else if (h1Tds >= 2 && (isFlag2TdCap || activeHalfTds >= 2) && currentHalf === 1) {
      rulingOk = false;
      rulingMsg = `2-TD HALF CAP REACHED: #${selectedCarrier.jersey || '—'} ${selectedCarrier.name} already has ${h1Tds} TDs in the 1st Half (BAYFL Flag Max 2 TDs/player per half).`;
    } else if (h2Tds >= 2 && currentHalf === 2) {
      rulingOk = false;
      rulingMsg = `2-TD HALF CAP REACHED: #${selectedCarrier.jersey || '—'} ${selectedCarrier.name} already has ${h2Tds} TDs in the 2nd Half (BAYFL Flag Max 2 TDs/player per half).`;
    }

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:12px 14px;border-radius:14px;background:rgba(15,23,34,0.94);border:1px solid ${
          rulingOk ? 'rgba(80,227,154,0.42)' : 'rgba(255,92,108,0.6)'
        };">
          <div style="font-size:0.72rem;font-weight:900;letter-spacing:0.08em;color:#fcc934;text-transform:uppercase;">Youth Lineup &amp; Scoring Cap Guard</div>
          <div style="font-size:1.02rem;font-weight:900;color:${rulingOk ? '#50e39a' : '#ff5c6c'};margin-top:3px;">
            ${rulingOk ? '✓ ' : '⚠ '}${esc(rulingMsg)}
          </div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:8px;">
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.74rem;color:#94a3b8;font-weight:700;">
            Team Roster
            <select id="v84-str-side" style="padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);">
              <option value="home" ${st.sideFilter === 'home' ? 'selected' : ''}>Home (${esc(game?.homeName || 'Home')})</option>
              <option value="away" ${st.sideFilter === 'away' ? 'selected' : ''}>Away (${esc(game?.awayName || 'Away')})</option>
              <option value="all" ${st.sideFilter === 'all' ? 'selected' : ''}>All Athletes</option>
            </select>
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.74rem;color:#94a3b8;font-weight:700;">
            Pre-Snap Check Athlete
            <select id="v84-str-carrier" style="padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);">
              ${
                players.length === 0
                  ? '<option value="">No saved athletes</option>'
                  : players
                      .map(
                        (p) =>
                          `<option value="${esc(keyFor(p))}" ${keyFor(p) === carrierKey ? 'selected' : ''}>#${esc(
                            p.jersey || '—'
                          )} ${esc(p.name)}</option>`
                      )
                      .join('')
              }
            </select>
          </label>
          <label style="display:flex;flex-direction:column;gap:4px;font-size:0.74rem;color:#94a3b8;font-weight:700;">
            Planned Alignment / Role
            <select id="v84-str-align" style="padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);">
              <option value="backfield_skill" ${st.testAlignment === 'backfield_skill' ? 'selected' : ''}>QB / RB / WR / Ball-Carrier</option>
              <option value="kick_returner" ${st.testAlignment === 'kick_returner' ? 'selected' : ''}>Kick / Punt Returner</option>
              <option value="interior_line" ${st.testAlignment === 'interior_line' ? 'selected' : ''}>Interior Line (Tackle-to-Tackle)</option>
            </select>
          </label>
        </div>

        <div style="display:flex;flex-direction:column;gap:6px;max-height:290px;overflow-y:auto;">
          ${
            players.length === 0
              ? `<div style="padding:12px;border-radius:10px;background:rgba(15,23,34,0.75);color:#94a3b8;font-size:0.81rem;">No athletes on this side yet. Add players in the Players tab—all striper &amp; TD counters start cleanly at 0.</div>`
              : players
                  .map((p) => {
                    const k = keyFor(p);
                    const str = Boolean(st.stripersByKey[k]);
                    const t1 = Number(st.flagHalf1Tds[k] || 0);
                    const t2 = Number(st.flagHalf2Tds[k] || 0);
                    return `
                      <div style="padding:8px 10px;border-radius:10px;background:rgba(12,18,28,0.88);border:1px solid ${
                        str ? 'rgba(252,201,52,0.45)' : 'rgba(255,255,255,0.09)'
                      };display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
                        <div>
                          <div style="font-weight:800;color:#fff;font-size:0.85rem;">
                            #${esc(p.jersey || '—')} ${esc(p.name)} <span style="color:#94a3b8;">(${esc(
                      p.position || 'ATH'
                    )})</span>
                          </div>
                          <div style="font-size:0.73rem;color:${str ? '#fcc934' : '#94a3b8'};font-weight:700;">
                            ${str ? 'HELMET STRIPER (Line-Only Restricted)' : 'Full Ball-Carrier Eligible'} • 1H TDs: ${t1}/2 • 2H TDs: ${t2}/2
                          </div>
                        </div>
                        <div style="display:flex;align-items:center;gap:6px;">
                          <button type="button" data-v84-str-tog="${esc(k)}" style="padding:5px 9px;border-radius:8px;background:${
                      str ? 'rgba(252,201,52,0.22)' : '#16202c'
                    };color:${str ? '#fcc934' : '#cbd5e1'};border:1px solid rgba(252,201,52,0.35);cursor:pointer;font-size:0.74rem;font-weight:800;">
                            ${str ? 'Striper ON' : 'Set Striper'}
                          </button>
                          <button type="button" data-v84-td1="${esc(k)}" style="padding:5px 8px;border-radius:8px;background:#16202c;color:#38bdf8;border:1px solid rgba(56,189,248,0.35);cursor:pointer;font-size:0.73rem;font-weight:800;">1H TD (${t1})</button>
                          <button type="button" data-v84-td2="${esc(k)}" style="padding:5px 8px;border-radius:8px;background:#16202c;color:#50e39a;border:1px solid rgba(80,227,154,0.35);cursor:pointer;font-size:0.73rem;font-weight:800;">2H TD (${t2})</button>
                        </div>
                      </div>
                    `;
                  })
                  .join('')
          }
        </div>

        <div style="display:flex;justify-content:space-between;">
          <button id="v84-str-reset-tds" type="button" class="secondary-btn" style="padding:7px 12px;font-size:0.78rem;">Reset Game Half TDs to 0</button>
          <button id="v84-str-copy" type="button" class="primary-btn" style="padding:7px 14px;font-size:0.78rem;">Copy Restricted Jersey List</button>
        </div>
      </div>
    `;

    openModal('Striper & Ball-Carrier Lineup Guard', html);

    document.getElementById('v84-str-side')?.addEventListener('change', (e) => {
      st.sideFilter = e.target.value;
      saveJson(STRIPER_GUARD_KEY, st);
      render();
    });
    document.getElementById('v84-str-carrier')?.addEventListener('change', (e) => {
      st.testCarrierKey = e.target.value;
      saveJson(STRIPER_GUARD_KEY, st);
      render();
    });
    document.getElementById('v84-str-align')?.addEventListener('change', (e) => {
      st.testAlignment = e.target.value;
      saveJson(STRIPER_GUARD_KEY, st);
      render();
    });

    document.querySelectorAll('[data-v84-str-tog]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const k = btn.getAttribute('data-v84-str-tog');
        st.stripersByKey[k] = !st.stripersByKey[k];
        saveJson(STRIPER_GUARD_KEY, st);
        render();
      });
    });

    document.querySelectorAll('[data-v84-td1]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const k = btn.getAttribute('data-v84-td1');
        st.flagHalf1Tds[k] = (Number(st.flagHalf1Tds[k] || 0) + 1) % 4;
        saveJson(STRIPER_GUARD_KEY, st);
        render();
      });
    });

    document.querySelectorAll('[data-v84-td2]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const k = btn.getAttribute('data-v84-td2');
        st.flagHalf2Tds[k] = (Number(st.flagHalf2Tds[k] || 0) + 1) % 4;
        saveJson(STRIPER_GUARD_KEY, st);
        render();
      });
    });

    document.getElementById('v84-str-reset-tds')?.addEventListener('click', () => {
      st.flagHalf1Tds = {};
      st.flagHalf2Tds = {};
      saveJson(STRIPER_GUARD_KEY, st);
      render();
    });

    document.getElementById('v84-str-copy')?.addEventListener('click', () => {
      const restricted = players.filter((p) => st.stripersByKey[keyFor(p)]);
      const text =
        restricted.length === 0
          ? 'Restricted Helmet Stripers: None designated.'
          : 'Restricted Helmet Stripers (Interior Line Only): ' +
            restricted.map((p) => `#${p.jersey || '-'} ${p.name}`).join(', ');
      copyTextWithNotify(text, 'Restricted Jersey List', opts);
    });
  };

  render();
}

// ============================================================================
// 5. OFFICIAL PROTEST & RULE-CITATION BOOKMARK CARD (Hub 1: Game & Referee)
// ============================================================================

const PROTEST_RULE_CITATIONS = [
  {
    org: 'BAYFL',
    code: 'BAYFL Bylaws Art. XIV — Official Protest Procedure',
    detail: 'Rule-misapplication protest must be filed in writing within 24 hours ($100 fee; Appeals within 24 hrs w/ $250 refundable fee). Judgment calls are not protestable.',
  },
  {
    org: 'BAYFL',
    code: 'BAYFL Mighty Mites & JV Mites — No Blitzing (15-Yd Penalty)',
    detail: 'Max 6 defenders on LOS; LBs/DBs must remain stationary behind LOS until snap/handoff. Illegal blitz = 15-yard penalty.',
  },
  {
    org: 'BAYFL',
    code: 'BAYFL Mighty Mites JV & Mites JV — 20-Yard Walk-Off Punt',
    detail: 'Coach may declare a protected 20-yard Walk-Off Punt on 4th down (half-the-distance when inside opponent 40).',
  },
  {
    org: 'BAYFL',
    code: 'BAYFL Mercy Clock (22+ Optional / 35+ Mandatory PIAA)',
    detail: 'Continuous running clock option at 22+ point differential in 2nd Half; mandatory PIAA running clock at 35+ points.',
  },
  {
    org: 'BAYFL',
    code: 'BAYFL PAT Scoring — Kicked PAT (+2) & 5-Yd Try (+2)',
    detail: 'TD = 6 pts; Run/Pass PAT from standard spot = +1 pt; Run/Pass PAT from 5-yd line = +2 pts; Kicked PAT = +2 pts; FG = +3 pts.',
  },
  {
    org: 'NFHS',
    code: 'NFHS Rule 3-4 — Unfair Clock Tactics & Untimed Down',
    detail: 'A period must be extended for an untimed down if an accepted live-ball foul occurs on the last timed down (unless loss-of-down foul by offense).',
  },
  {
    org: 'NFHS',
    code: 'NFHS Rule 10-4 — Basic Spot & Half-the-Distance Limit',
    detail: 'No distance penalty may exceed half the distance from the enforcement spot to the offending team’s goal line.',
  },
  {
    org: 'NFL FLAG',
    code: 'NFL FLAG — 7-Second Pass Clock & 7-Yard Blitz Line',
    detail: 'QB has 7 seconds to release pass; any rusher must align at least 7 yards off the LOS at the snap.',
  },
];

export function openOfficialProtestBookmarkModal(game, openModal, opts = {}) {
  const st = loadJson(PROTEST_LOG_KEY, {
    orgFilter: 'ALL',
    bookmarks: [],
  });

  const render = () => {
    const lvl = getLevelById(game?.levelId);
    const filteredRules = PROTEST_RULE_CITATIONS.filter((r) => st.orgFilter === 'ALL' || r.org === st.orgFilter);
    const liveSnapshot = `Q${game?.period || 1} ${formatClockMmSs(game?.clockSeconds)} | ${game?.awayName || 'Away'} ${
      game?.awayScore ?? 0
    } - ${game?.homeName || 'Home'} ${game?.homeScore ?? 0} | Down ${game?.down || 1} & ${game?.toGo || 10} @ ${
      game?.ballOn ?? 25
    }-yd`;

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:12px 14px;border-radius:14px;background:linear-gradient(135deg,rgba(45,22,26,0.9),rgba(12,18,28,0.95));border:1px solid rgba(252,201,52,0.4);">
          <div style="font-size:0.72rem;font-weight:900;letter-spacing:0.08em;color:#fcc934;text-transform:uppercase;">Calm Sideline Rule Citation &amp; Game-State Timestamp</div>
          <div style="font-size:1.02rem;font-weight:900;color:#fff;margin-top:2px;">Official Protest &amp; Rule-Citation Bookmark Card</div>
          <div style="font-size:0.78rem;color:#cbd5e1;margin-top:4px;">
            Live Snapshot: <strong style="color:#50e39a;">${esc(liveSnapshot)}</strong> (${esc(lvl?.name || 'Active Rulebook')})
          </div>
        </div>

        <div style="display:flex;gap:6px;flex-wrap:wrap;">
          ${['ALL', 'BAYFL', 'NFHS', 'NFL FLAG']
            .map(
              (org) => `<button type="button" data-v84-prot-org="${org}" style="padding:6px 12px;border-radius:999px;font-size:0.76rem;font-weight:800;cursor:pointer;background:${
                st.orgFilter === org ? '#fcc934' : '#121b27'
              };color:${st.orgFilter === org ? '#10161e' : '#cbd5e1'};border:1px solid rgba(255,255,255,0.14);">${org}</button>`
            )
            .join('')}
        </div>

        <div style="display:flex;flex-direction:column;gap:6px;max-height:175px;overflow-y:auto;">
          ${filteredRules
            .map(
              (r, idx) => `
              <div style="padding:8px 10px;border-radius:10px;background:rgba(12,19,29,0.88);border:1px solid rgba(255,255,255,0.1);display:flex;justify-content:space-between;align-items:center;gap:8px;">
                <div>
                  <div style="font-size:0.81rem;font-weight:900;color:#fcc934;">${esc(r.code)}</div>
                  <div style="font-size:0.74rem;color:#cbd5e1;margin-top:2px;">${esc(r.detail)}</div>
                </div>
                <button type="button" data-v84-prot-use="${idx}" style="padding:5px 10px;border-radius:8px;background:#192738;color:#38bdf8;border:1px solid rgba(56,189,248,0.35);cursor:pointer;font-size:0.74rem;font-weight:800;white-space:nowrap;">Cite</button>
              </div>`
            )
            .join('')}
        </div>

        <div style="padding:10px 12px;border-radius:12px;background:rgba(15,23,34,0.9);border:1px solid rgba(255,255,255,0.12);display:flex;flex-direction:column;gap:7px;">
          <input id="v84-prot-rule" type="text" placeholder="Rule / Bylaw Citation (or tap Cite above)" style="padding:8px 10px;border-radius:9px;background:#0a1018;color:#fff;border:1px solid rgba(255,255,255,0.14);" />
          <div style="display:grid;grid-template-columns:1fr 1.6fr;gap:7px;">
            <input id="v84-prot-ref" type="text" placeholder="White-Hat / Crew Note" style="padding:8px 10px;border-radius:9px;background:#0a1018;color:#fff;border:1px solid rgba(255,255,255,0.14);" />
            <input id="v84-prot-note" type="text" placeholder="Factual ruling description (spotted at, ruling made)" style="padding:8px 10px;border-radius:9px;background:#0a1018;color:#fff;border:1px solid rgba(255,255,255,0.14);" />
          </div>
          <button id="v84-prot-bookmark" type="button" class="primary-btn" style="padding:8px 14px;font-size:0.81rem;">Bookmark Timestamped Protest Snapshot</button>
        </div>

        <div style="display:flex;flex-direction:column;gap:6px;max-height:175px;overflow-y:auto;">
          ${
            st.bookmarks.length === 0
              ? `<div style="font-size:0.79rem;color:#94a3b8;padding:8px;">No protest bookmarks logged for this session.</div>`
              : st.bookmarks
                  .map(
                    (b, idx) => `
                  <div style="padding:8px 10px;border-radius:10px;background:#0b111a;border:1px solid rgba(252,201,52,0.32);display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
                    <div>
                      <div style="font-size:0.73rem;color:#50e39a;font-weight:800;">${esc(b.timestamp)} • ${esc(b.snapshot)}</div>
                      <div style="font-size:0.83rem;font-weight:900;color:#fcc934;margin-top:2px;">${esc(b.citation)}</div>
                      <div style="font-size:0.76rem;color:#e2e8f0;margin-top:2px;">${esc(b.note)} ${
                      b.refName ? `(Crew: ${esc(b.refName)})` : ''
                    }</div>
                    </div>
                    <div style="display:flex;gap:5px;">
                      <button type="button" data-v84-prot-copy="${idx}" style="padding:4px 8px;border-radius:7px;background:#172434;color:#fff;border:1px solid rgba(255,255,255,0.14);cursor:pointer;font-size:0.72rem;">Copy</button>
                      <button type="button" data-v84-prot-del="${idx}" style="padding:4px 7px;border-radius:7px;background:transparent;color:#94a3b8;border:1px solid rgba(255,255,255,0.14);cursor:pointer;">✕</button>
                    </div>
                  </div>`
                  )
                  .join('')
          }
        </div>
      </div>
    `;

    openModal('Official Protest & Rule-Citation Card', html);

    document.querySelectorAll('[data-v84-prot-org]').forEach((btn) => {
      btn.addEventListener('click', () => {
        st.orgFilter = btn.getAttribute('data-v84-prot-org');
        saveJson(PROTEST_LOG_KEY, st);
        render();
      });
    });

    document.querySelectorAll('[data-v84-prot-use]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const rule = filteredRules[Number(btn.getAttribute('data-v84-prot-use'))];
        const inp = document.getElementById('v84-prot-rule');
        if (rule && inp) inp.value = rule.code;
      });
    });

    document.getElementById('v84-prot-bookmark')?.addEventListener('click', () => {
      const citation = document.getElementById('v84-prot-rule')?.value?.trim() || 'Rule Misapplication Bookmark';
      const refName = document.getElementById('v84-prot-ref')?.value?.trim() || '';
      const note = document.getElementById('v84-prot-note')?.value?.trim() || 'Logged live from sideline scorekeeper.';
      st.bookmarks.unshift({
        timestamp: new Date().toLocaleString(),
        snapshot: liveSnapshot,
        division: lvl?.name || game?.levelId || '',
        citation,
        refName,
        note,
      });
      saveJson(PROTEST_LOG_KEY, st);
      render();
    });

    document.querySelectorAll('[data-v84-prot-copy]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const b = st.bookmarks[Number(btn.getAttribute('data-v84-prot-copy'))];
        if (!b) return;
        const formal = [
          'OFFICIAL SIDELINE PROTEST / RULE BOOKMARK',
          `Logged: ${b.timestamp}`,
          `Division: ${b.division}`,
          `Game Situation: ${b.snapshot}`,
          `Cited Rule / Bylaw: ${b.citation}`,
          `Crew / Official: ${b.refName || 'N/A'}`,
          `Factual Description: ${b.note}`,
        ].join('\n');
        copyTextWithNotify(formal, '24-Hr Protest Filing Summary', opts);
      });
    });

    document.querySelectorAll('[data-v84-prot-del]').forEach((btn) => {
      btn.addEventListener('click', () => {
        st.bookmarks.splice(Number(btn.getAttribute('data-v84-prot-del')), 1);
        saveJson(PROTEST_LOG_KEY, st);
        render();
      });
    });
  };

  render();
}

// ============================================================================
// 6. CERTIFIED PRE-GAME ROSTER EXCHANGE SHEET (.PNG & PRINT) (Hub 5: Team Ops)
// ============================================================================

export function openCertifiedRosterExchangeModal(game, familyRoster, openModal, opts = {}) {
  const st = loadJson(ROSTER_EXCHANGE_KEY, {
    sideFilter: 'home',
    headCoach: '',
    safetyCoach: '',
    fieldLocation: '',
  });
  const striperSt = loadJson(STRIPER_GUARD_KEY, { stripersByKey: {} });
  const keyFor = (p) => `${p.side || 'home'}::${p.jersey || ''}::${p.name}`;

  const renderCanvasSheet = (players, teamName, opponentName, lvlName) => {
    const canvas = document.createElement('canvas');
    canvas.width = 1080;
    canvas.height = 1350;
    const ctx = canvas.getContext('2d');

    const grad = ctx.createLinearGradient(0, 0, 1080, 1350);
    grad.addColorStop(0, '#07111d');
    grad.addColorStop(1, '#0e1b2c');
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, 1080, 1350);

    // Gold top rule bar
    ctx.fillStyle = '#fcc934';
    ctx.fillRect(0, 0, 1080, 14);

    ctx.fillStyle = '#fcc934';
    ctx.font = '900 24px system-ui, -apple-system, sans-serif';
    ctx.fillText('OFFICIAL PRE-GAME CERTIFIED ROSTER EXCHANGE', 56, 68);

    ctx.fillStyle = '#ffffff';
    ctx.font = '900 46px system-ui, -apple-system, sans-serif';
    ctx.fillText(`${teamName.toUpperCase()} vs ${opponentName.toUpperCase()}`, 56, 124);

    ctx.fillStyle = '#94a3b8';
    ctx.font = '700 22px system-ui, -apple-system, sans-serif';
    const dateStr = new Date().toLocaleDateString();
    ctx.fillText(
      `${lvlName} • ${dateStr}${st.fieldLocation ? ` • ${st.fieldLocation}` : ''} • Active Roster: ${players.length}`,
      56,
      162
    );

    // Table header
    ctx.fillStyle = 'rgba(252,201,52,0.16)';
    ctx.fillRect(48, 190, 984, 48);
    ctx.fillStyle = '#fcc934';
    ctx.font = '900 21px system-ui, -apple-system, sans-serif';
    ctx.fillText('JERSEY', 68, 222);
    ctx.fillText('ATHLETE NAME', 190, 222);
    ctx.fillText('POS', 610, 222);
    ctx.fillText('PATCH / STRIPER', 730, 222);
    ctx.fillText('CHECK', 945, 222);

    const maxRows = Math.min(players.length, 24);
    for (let i = 0; i < maxRows; i++) {
      const p = players[i];
      const y = 246 + i * 38;
      if (i % 2 === 0) {
        ctx.fillStyle = 'rgba(255,255,255,0.035)';
        ctx.fillRect(48, y - 6, 984, 36);
      }
      const isStr = Boolean(striperSt.stripersByKey?.[keyFor(p)]);
      ctx.fillStyle = '#fcc934';
      ctx.font = '900 22px system-ui, -apple-system, sans-serif';
      ctx.fillText(`#${p.jersey || '—'}`, 68, y + 19);

      ctx.fillStyle = '#ffffff';
      ctx.font = '700 22px system-ui, -apple-system, sans-serif';
      ctx.fillText(String(p.name || '').slice(0, 26), 190, y + 19);

      ctx.fillStyle = '#cbd5e1';
      ctx.fillText(String(p.position || 'ATH').slice(0, 8), 610, y + 19);

      ctx.fillStyle = isStr ? '#fcc934' : '#50e39a';
      ctx.font = '800 19px system-ui, -apple-system, sans-serif';
      ctx.fillText(isStr ? 'STRIPER (LINE)' : 'ELIGIBLE', 730, y + 19);

      ctx.strokeStyle = '#50e39a';
      ctx.lineWidth = 2.5;
      ctx.strokeRect(958, y - 1, 24, 24);
    }

    if (players.length === 0) {
      ctx.fillStyle = '#94a3b8';
      ctx.font = '700 24px system-ui, -apple-system, sans-serif';
      ctx.fillText('No saved players on this roster yet — add players in the Players tab.', 68, 300);
    } else if (players.length > maxRows) {
      ctx.fillStyle = '#fcc934';
      ctx.font = '700 20px system-ui, -apple-system, sans-serif';
      ctx.fillText(`+ ${players.length - maxRows} additional verified athletes on full .CSV / Print sheet`, 68, 246 + maxRows * 38 + 20);
    }

    // Footer Signature Block
    const sigY = 1215;
    ctx.strokeStyle = 'rgba(255,255,255,0.28)';
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.moveTo(56, sigY);
    ctx.lineTo(500, sigY);
    ctx.moveTo(560, sigY);
    ctx.lineTo(1020, sigY);
    ctx.stroke();

    ctx.fillStyle = '#cbd5e1';
    ctx.font = '700 20px system-ui, -apple-system, sans-serif';
    ctx.fillText(`Head Coach: ${st.headCoach || '______________________'}`, 56, sigY + 34);
    ctx.fillText(`Opponent / Official Check-In: ${st.safetyCoach || '__________________'}`, 560, sigY + 34);

    ctx.fillStyle = '#64748b';
    ctx.font = '700 18px system-ui, -apple-system, sans-serif';
    ctx.fillText('Certified via Sideline Family • Official Pre-Game Weigh-In, MPR & Birth-Cert Exchange', 56, 1310);

    return canvas;
  };

  const render = () => {
    const lvl = getLevelById(game?.levelId);
    const players = normalizeRosterList(familyRoster, st.sideFilter);
    const teamName = st.sideFilter === 'away' ? game?.awayName || 'Away' : game?.homeName || 'Home';
    const oppName = st.sideFilter === 'away' ? game?.homeName || 'Home' : game?.awayName || 'Away';

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:12px 14px;border-radius:14px;background:linear-gradient(135deg,rgba(18,38,34,0.92),rgba(12,18,28,0.95));border:1px solid rgba(80,227,154,0.35);">
          <div style="font-size:0.72rem;font-weight:900;letter-spacing:0.08em;color:#50e39a;text-transform:uppercase;">Pre-Game Weigh-In &amp; Opponent Check-In</div>
          <div style="font-size:1.02rem;font-weight:900;color:#fff;margin-top:2px;">Certified Pre-Game Roster Exchange Sheet</div>
          <div style="font-size:0.77rem;color:#cbd5e1;margin-top:4px;">
            Numeric jersey-sorted check-in sheet with Helmet-Striper designations &amp; coach sign-off lines. Exports 1080×1350 .PNG, Print view, or .CSV.
          </div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(145px,1fr));gap:8px;">
          <select id="v84-rex-side" style="padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);">
            <option value="home" ${st.sideFilter === 'home' ? 'selected' : ''}>Home (${esc(game?.homeName || 'Home')})</option>
            <option value="away" ${st.sideFilter === 'away' ? 'selected' : ''}>Away (${esc(game?.awayName || 'Away')})</option>
          </select>
          <input id="v84-rex-coach" type="text" value="${esc(st.headCoach)}" placeholder="Head Coach Name" style="padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);" />
          <input id="v84-rex-field" type="text" value="${esc(st.fieldLocation)}" placeholder="Field / Stadium Name" style="padding:8px 10px;border-radius:10px;background:#0f1722;color:#fff;border:1px solid rgba(255,255,255,0.14);" />
        </div>

        <div style="border-radius:12px;background:rgba(12,18,28,0.9);border:1px solid rgba(255,255,255,0.1);padding:10px;max-height:260px;overflow-y:auto;">
          <div style="font-size:0.78rem;font-weight:900;color:#fcc934;margin-bottom:6px;">
            ${esc(teamName)} Certified Roster (${players.length} Athletes • Sorted by Jersey #)
          </div>
          ${
            players.length === 0
              ? `<div style="font-size:0.8rem;color:#94a3b8;">No athletes saved for ${esc(teamName)} yet. Add your real roster in the Players tab.</div>`
              : `<table style="width:100%;border-collapse:collapse;font-size:0.79rem;color:#e2e8f0;">
                  <thead>
                    <tr style="border-bottom:1px solid rgba(255,255,255,0.12);text-align:left;color:#94a3b8;">
                      <th style="padding:5px;">#</th>
                      <th style="padding:5px;">Athlete</th>
                      <th style="padding:5px;">Pos</th>
                      <th style="padding:5px;">Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    ${players
                      .map((p) => {
                        const isStr = Boolean(striperSt.stripersByKey?.[keyFor(p)]);
                        return `<tr style="border-bottom:1px solid rgba(255,255,255,0.05);">
                          <td style="padding:5px;font-weight:900;color:#fcc934;">#${esc(p.jersey || '—')}</td>
                          <td style="padding:5px;font-weight:700;color:#fff;">${esc(p.name)}</td>
                          <td style="padding:5px;color:#94a3b8;">${esc(p.position || 'ATH')}</td>
                          <td style="padding:5px;font-weight:800;color:${isStr ? '#fcc934' : '#50e39a'};">${
                          isStr ? 'STRIPER (LINE)' : 'ELIGIBLE'
                        }</td>
                        </tr>`;
                      })
                      .join('')}
                  </tbody>
                </table>`
          }
        </div>

        <div style="display:flex;justify-content:flex-end;gap:8px;flex-wrap:wrap;">
          <button id="v84-rex-copy" type="button" class="secondary-btn" style="padding:7px 12px;font-size:0.78rem;">Copy Text Sheet</button>
          <button id="v84-rex-print" type="button" class="secondary-btn" style="padding:7px 12px;font-size:0.78rem;">Print Sheet</button>
          <button id="v84-rex-png" type="button" class="primary-btn" style="padding:7px 14px;font-size:0.79rem;">Download 1080×1350 .PNG</button>
        </div>
      </div>
    `;

    openModal('Certified Pre-Game Roster Exchange Sheet', html);

    const syncInputs = () => {
      st.sideFilter = document.getElementById('v84-rex-side')?.value || 'home';
      st.headCoach = document.getElementById('v84-rex-coach')?.value?.trim() || '';
      st.fieldLocation = document.getElementById('v84-rex-field')?.value?.trim() || '';
      saveJson(ROSTER_EXCHANGE_KEY, st);
    };

    document.getElementById('v84-rex-side')?.addEventListener('change', () => {
      syncInputs();
      render();
    });
    document.getElementById('v84-rex-coach')?.addEventListener('change', syncInputs);
    document.getElementById('v84-rex-field')?.addEventListener('change', syncInputs);

    document.getElementById('v84-rex-copy')?.addEventListener('click', () => {
      syncInputs();
      const lines = [
        `CERTIFIED PRE-GAME ROSTER EXCHANGE • ${teamName} vs ${oppName} (${lvl?.name || 'Official'})`,
        st.headCoach ? `Head Coach: ${st.headCoach}` : '',
        ...players.map((p) => {
          const isStr = Boolean(striperSt.stripersByKey?.[keyFor(p)]);
          return `#${p.jersey || '-'} ${p.name} (${p.position || 'ATH'})${isStr ? ' [STRIPER - LINE ONLY]' : ''}`;
        }),
      ].filter(Boolean);
      copyTextWithNotify(lines.join('\n'), 'Certified Roster Exchange Sheet', opts);
    });

    document.getElementById('v84-rex-png')?.addEventListener('click', () => {
      syncInputs();
      const canvas = renderCanvasSheet(players, teamName, oppName, lvl?.name || 'Official Division');
      downloadCanvasPng(canvas, `certified-roster-exchange-${teamName.toLowerCase().replace(/[^a-z0-9]+/g, '-')}.png`, () => {
        if (typeof opts.onNotify === 'function') opts.onNotify('Downloaded Certified Roster Exchange .PNG');
      });
    });

    document.getElementById('v84-rex-print')?.addEventListener('click', () => {
      syncInputs();
      const canvas = renderCanvasSheet(players, teamName, oppName, lvl?.name || 'Official Division');
      const dataUrl = canvas.toDataURL('image/png');
      const w = window.open('', '_blank', 'noopener,noreferrer,width=820,height=980');
      if (w) {
        w.document.write(
          `<html><head><title>Certified Pre-Game Roster Exchange</title></head><body style="margin:0;background:#fff;display:flex;justify-content:center;"><img src="${dataUrl}" style="max-width:100%;height:auto;" onload="window.print();" /></body></html>`
        );
        w.document.close();
      }
    });
  };

  render();
}
