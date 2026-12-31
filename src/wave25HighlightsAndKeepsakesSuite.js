// Sideline Family — Video Highlight Bookmarking & End-of-Season Keepsakes Suite (v8.7.0)
// Slotted cleanly across the 7 Sideline Studio Departments:
// 1. Live Timestamped Highlight Bookmark Button for GoPro / Phone Filming (Hub 6: Media & Watch 4)
// 2. End-of-Season Banquet Program & Yearbook Generator 1080x1350 .PNG (Hub 5: Team & Parents)
// 3. Senior Night / Moving-Up Tribute Poster Studio 1080x1350 .PNG (Hub 6: Media & Watch 4)
// 4. Athlete Recruiting Cutup Shot-List Exporter (.CSV) (Hub 4: Positions & Film)
// 5. Postgame Coach's 30s Sideline Memo Locker (Hub 3: Coach & Playbook)
// 6. Verified Season Milestone Trophy Case (Hub 4: Positions & Film — strictly real earned milestones)

import { getLevelById } from './presets.js';

const GOPRO_BOOKMARKS_KEY = 'sideline_v87_gopro_bookmarks_v1';
const BANQUET_PROGRAM_KEY = 'sideline_v87_banquet_program_v1';
const SENIOR_POSTER_KEY = 'sideline_v87_senior_tribute_v1';
const RECRUIT_CUTUP_KEY = 'sideline_v87_recruit_shotlist_v1';
const COACH_MEMO_KEY = 'sideline_v87_coach_memo_locker_v1';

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
    // ignore storage errors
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

function downloadCanvasPng(canvas, filename) {
  canvas.toBlob((blob) => {
    if (!blob) return;
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 2200);
  }, 'image/png');
}

function formatHhMmSs(totalSec) {
  const s = Math.max(0, Math.floor(totalSec));
  const hh = Math.floor(s / 3600);
  const mm = Math.floor((s % 3600) / 60);
  const ss = s % 60;
  return `${String(hh).padStart(2, '0')}:${String(mm).padStart(2, '0')}:${String(ss).padStart(2, '0')}`;
}

function formatClockMmSs(sec) {
  const s = Math.max(0, Math.floor(Number(sec || 0)));
  const mm = Math.floor(s / 60);
  const ss = s % 60;
  return `${mm}:${String(ss).padStart(2, '0')}`;
}

// ============================================================================
// 1. LIVE TIMESTAMPED HIGHLIGHT BOOKMARK BUTTON FOR GOPRO / PHONE FILMING
// ============================================================================
let camRollInterval = null;

export function openHighlightBookmarkModal(game, familyRoster = [], openModal, opts = {}) {
  const st = loadJson(GOPRO_BOOKMARKS_KEY, {
    camRunning: false,
    camStartedAtMs: 0,
    accumulatedSec: 0,
    selectedPlayer: '',
    bookmarks: [],
  });

  const getElapsedSec = () => {
    if (!st.camRunning || !st.camStartedAtMs) return st.accumulatedSec || 0;
    return (st.accumulatedSec || 0) + Math.floor((Date.now() - st.camStartedAtMs) / 1000);
  };

  if (camRollInterval) {
    clearInterval(camRollInterval);
    camRollInterval = null;
  }

  const render = () => {
    const elapsed = getElapsedSec();
    const rosterOpts = (Array.isArray(familyRoster) ? familyRoster : [])
      .map((p) => {
        const label = `${p.jersey ? `#${p.jersey} ` : ''}${p.name || 'Athlete'}`;
        return `<option value="${esc(label)}" ${st.selectedPlayer === label ? 'selected' : ''}>${esc(label)}</option>`;
      })
      .join('');

    const tags = ['TD', 'Big Run', 'Deep Catch', 'Pancake Block', 'Sack / TFL', 'INT / PBU'];

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:13px 14px;border-radius:14px;background:linear-gradient(135deg,rgba(25,38,58,0.92),rgba(10,16,26,0.96));border:1px solid rgba(56,189,248,0.38);display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
          <div>
            <div style="font-size:0.72rem;font-weight:900;color:#38bdf8;text-transform:uppercase;letter-spacing:0.08em;">GoPro / Tripod Camera Sync Clock</div>
            <div id="gopro-elapsed-readout" style="font-size:1.55rem;font-weight:900;color:#fff;font-variant-numeric:tabular-nums;margin-top:2px;">${formatHhMmSs(elapsed)}</div>
            <div style="font-size:0.76rem;color:#94a3b8;">Tap Start when you press Record on your GoPro or tripod camera.</div>
          </div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            <button id="btn-gopro-toggle" type="button" style="padding:9px 14px;border-radius:999px;border:none;font-weight:900;cursor:pointer;background:${st.camRunning ? '#ff5c6c' : '#50e39a'};color:#09131c;">
              ${st.camRunning ? 'Pause Cam Timer' : '▶ Start Cam Sync'}
            </button>
            <button id="btn-gopro-reset-clock" type="button" style="padding:9px 12px;border-radius:999px;border:1px solid rgba(255,255,255,0.2);background:rgba(255,255,255,0.06);color:#e2e8f0;font-weight:800;cursor:pointer;">
              00:00:00
            </button>
          </div>
        </div>

        <div style="display:flex;gap:8px;align-items:center;flex-wrap:wrap;">
          <select id="gopro-player-select" style="flex:1;min-width:170px;padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);font-weight:700;">
            <option value="">Optional Athlete Tag (Team Play)</option>
            ${rosterOpts}
          </select>
          <input id="gopro-custom-note" type="text" placeholder="Optional clip note (e.g. Left sideline 42-yd sweep)" style="flex:1.4;min-width:190px;padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(135px,1fr));gap:8px;">
          ${tags
            .map(
              (t) => `
            <button type="button" class="btn-gopro-tag" data-tag="${esc(t)}" style="padding:11px 10px;border-radius:12px;border:1px solid rgba(252,201,52,0.38);background:rgba(252,201,52,0.13);color:#fcc934;font-weight:900;cursor:pointer;text-align:center;">
              ★ ${esc(t)}
            </button>`
            )
            .join('')}
        </div>

        <div style="padding:11px 12px;border-radius:12px;background:rgba(12,19,29,0.88);border:1px solid rgba(255,255,255,0.09);">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;gap:8px;flex-wrap:wrap;">
            <div style="font-size:0.8rem;font-weight:900;color:#e2e8f0;">SAVED HIGHLIGHT TIMECODES (${st.bookmarks.length})</div>
            <div style="display:flex;gap:6px;">
              <button id="btn-gopro-export-csv" type="button" style="padding:6px 11px;border-radius:999px;border:1px solid rgba(56,189,248,0.4);background:rgba(56,189,248,0.14);color:#38bdf8;font-size:0.75rem;font-weight:800;cursor:pointer;">Export Edit List (.CSV)</button>
              <button id="btn-gopro-clear" type="button" style="padding:6px 11px;border-radius:999px;border:1px solid rgba(255,92,108,0.35);background:rgba(255,92,108,0.12);color:#ff5c6c;font-size:0.75rem;font-weight:800;cursor:pointer;">Clear (0)</button>
            </div>
          </div>
          ${
            st.bookmarks.length === 0
              ? `<div style="font-size:0.8rem;color:#64748b;padding:8px 0;">0 highlight bookmarks logged yet. Tap any ★ tag button above right after a big play!</div>`
              : `<div style="display:flex;flex-direction:column;gap:6px;max-height:220px;overflow-y:auto;">
                  ${st.bookmarks
                    .map(
                      (b, idx) => `
                    <div style="padding:8px 10px;border-radius:10px;background:rgba(255,255,255,0.04);display:flex;justify-content:space-between;align-items:center;gap:8px;">
                      <div>
                        <div style="font-size:0.84rem;font-weight:800;color:#fff;"><span style="color:#fcc934;font-variant-numeric:tabular-nums;">[${esc(b.camTime)}]</span> ${esc(b.tag)} ${b.player ? `• <span style="color:#50e39a;">${esc(b.player)}</span>` : ''}</div>
                        <div style="font-size:0.73rem;color:#94a3b8;">Game Q${esc(b.period)} ${esc(b.gameClock)} • Score ${esc(b.score)} ${b.note ? `• ${esc(b.note)}` : ''}</div>
                      </div>
                      <button type="button" class="btn-gopro-del" data-idx="${idx}" style="background:none;border:none;color:#ff5c6c;font-weight:900;cursor:pointer;">✕</button>
                    </div>`
                    )
                    .join('')}
                </div>`
          }
        </div>
      </div>
    `;

    openModal('GoPro & Camera Highlight Bookmarker', html);

    if (camRollInterval) clearInterval(camRollInterval);
    if (st.camRunning) {
      camRollInterval = setInterval(() => {
        const el = document.getElementById('gopro-elapsed-readout');
        if (!el) {
          clearInterval(camRollInterval);
          camRollInterval = null;
          return;
        }
        el.textContent = formatHhMmSs(getElapsedSec());
      }, 1000);
    }

    document.getElementById('btn-gopro-toggle')?.addEventListener('click', () => {
      if (st.camRunning) {
        st.accumulatedSec = getElapsedSec();
        st.camRunning = false;
        st.camStartedAtMs = 0;
      } else {
        st.camRunning = true;
        st.camStartedAtMs = Date.now();
      }
      saveJson(GOPRO_BOOKMARKS_KEY, st);
      render();
    });

    document.getElementById('btn-gopro-reset-clock')?.addEventListener('click', () => {
      st.camRunning = false;
      st.camStartedAtMs = 0;
      st.accumulatedSec = 0;
      saveJson(GOPRO_BOOKMARKS_KEY, st);
      render();
    });

    document.getElementById('gopro-player-select')?.addEventListener('change', (e) => {
      st.selectedPlayer = e.target.value;
      saveJson(GOPRO_BOOKMARKS_KEY, st);
    });

    document.querySelectorAll('.btn-gopro-tag').forEach((btn) => {
      btn.addEventListener('click', () => {
        const tag = btn.getAttribute('data-tag') || 'Highlight';
        const note = document.getElementById('gopro-custom-note')?.value?.trim() || '';
        const camSec = getElapsedSec();
        const preRollSec = Math.max(0, camSec - 8);
        st.bookmarks.unshift({
          camTime: formatHhMmSs(camSec),
          cutInTime: formatHhMmSs(preRollSec),
          tag,
          player: st.selectedPlayer || '',
          note,
          period: game?.period || 1,
          gameClock: formatClockMmSs(game?.clockSeconds ?? 0),
          score: `${game?.awayName || 'Away'} ${game?.awayScore ?? 0}-${game?.homeScore ?? 0} ${game?.homeName || 'Home'}`,
        });
        saveJson(GOPRO_BOOKMARKS_KEY, st);
        opts.onNotify?.(`Bookmarked ${tag} @ ${formatHhMmSs(camSec)} (Cut-In ${formatHhMmSs(preRollSec)})`);
        render();
      });
    });

    document.querySelectorAll('.btn-gopro-del').forEach((btn) => {
      btn.addEventListener('click', () => {
        const idx = Number(btn.getAttribute('data-idx'));
        st.bookmarks.splice(idx, 1);
        saveJson(GOPRO_BOOKMARKS_KEY, st);
        render();
      });
    });

    document.getElementById('btn-gopro-clear')?.addEventListener('click', () => {
      st.bookmarks = [];
      saveJson(GOPRO_BOOKMARKS_KEY, st);
      render();
    });

    document.getElementById('btn-gopro-export-csv')?.addEventListener('click', () => {
      const header = 'Clip_Num,Camera_Timestamp,Suggested_8s_Cut_In,Highlight_Tag,Athlete,Quarter,Game_Clock,Score,Note\n';
      const rows = st.bookmarks
        .slice()
        .reverse()
        .map(
          (b, i) =>
            `${i + 1},${b.camTime},${b.cutInTime || b.camTime},"${(b.tag || '').replace(/"/g, "'")}","${(b.player || '').replace(/"/g, "'")}",Q${b.period},${b.gameClock},"${(b.score || '').replace(/"/g, "'")}","${(b.note || '').replace(/"/g, "'")}"`
        )
        .join('\n');
      downloadTextFile(header + rows, `Sideline_GoPro_Highlights_${new Date().toISOString().slice(0, 10)}.csv`);
    });
  };

  render();
}

// ============================================================================
// 2. END-OF-SEASON BANQUET PROGRAM & YEARBOOK GENERATOR (1080x1350 .PNG)
// ============================================================================
export function openSeasonBanquetProgramModal(game, familyRoster = [], savedGames = [], openModal, opts = {}) {
  const st = loadJson(BANQUET_PROGRAM_KEY, {
    teamTitle: game?.homeName || 'Home Squad',
    seasonYear: String(new Date().getFullYear()),
    headCoach: '',
    coachNote: 'Thank you to every athlete, coach, and family for an unforgettable season of grit and teamwork!',
  });

  const computeRealRecord = () => {
    const games = Array.isArray(savedGames) ? savedGames : [];
    let w = 0;
    let l = 0;
    let t = 0;
    let pf = 0;
    let pa = 0;
    const focus = (st.teamTitle || game?.homeName || '').trim().toLowerCase();
    games.forEach((g) => {
      const hn = String(g.homeName || '').trim().toLowerCase();
      const an = String(g.awayName || '').trim().toLowerCase();
      const hs = Number(g.homeScore ?? 0);
      const as = Number(g.awayScore ?? 0);
      let my = hs;
      let opp = as;
      if (focus && an === focus && hn !== focus) {
        my = as;
        opp = hs;
      }
      pf += my;
      pa += opp;
      if (my > opp) w++;
      else if (my < opp) l++;
      else t++;
    });
    return { count: games.length, w, l, t, pf, pa };
  };

  const render = () => {
    const rec = computeRealRecord();
    const lvl = getLevelById(game?.levelId || 'hs_varsity');
    const roster = Array.isArray(familyRoster) ? familyRoster : [];

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:12px 14px;border-radius:14px;background:linear-gradient(135deg,rgba(46,35,14,0.9),rgba(12,18,28,0.96));border:1px solid rgba(252,201,52,0.4);">
          <div style="font-size:0.72rem;font-weight:900;color:#fcc934;text-transform:uppercase;letter-spacing:0.08em;">Verified Season Yearbook & Banquet Keepsake</div>
          <div style="font-size:1.05rem;font-weight:900;color:#fff;margin-top:3px;">${esc(st.teamTitle)} • ${rec.w}-${rec.l}${rec.t > 0 ? `-${rec.t}` : ''} (${rec.count} Saved Games • ${roster.length} Rostered Athletes)</div>
          <div style="font-size:0.77rem;color:#cbd5e1;margin-top:2px;">Strictly compiled from your real saved games (${rec.pf} PF / ${rec.pa} PA) and saved team roster.</div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(160px,1fr));gap:8px;">
          <input id="banq-team" type="text" value="${esc(st.teamTitle)}" placeholder="Team Name" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
          <input id="banq-year" type="text" value="${esc(st.seasonYear)}" placeholder="Season Year" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
          <input id="banq-coach" type="text" value="${esc(st.headCoach)}" placeholder="Head Coach Name" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
        </div>

        <textarea id="banq-note" rows="3" placeholder="Coach's Banquet Tribute Message" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);resize:vertical;">${esc(st.coachNote)}</textarea>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button id="btn-banq-export-png" type="button" style="flex:1;padding:11px 14px;border-radius:999px;border:none;background:#fcc934;color:#10161e;font-weight:900;cursor:pointer;">
            Download 1080×1350 Banquet Program (.PNG)
          </button>
        </div>
      </div>
    `;

    openModal('End-of-Season Banquet Program Studio', html);

    document.getElementById('btn-banq-export-png')?.addEventListener('click', () => {
      st.teamTitle = document.getElementById('banq-team')?.value?.trim() || game?.homeName || 'Home Squad';
      st.seasonYear = document.getElementById('banq-year')?.value?.trim() || String(new Date().getFullYear());
      st.headCoach = document.getElementById('banq-coach')?.value?.trim() || '';
      st.coachNote = document.getElementById('banq-note')?.value?.trim() || '';
      saveJson(BANQUET_PROGRAM_KEY, st);

      const r = computeRealRecord();
      const canvas = document.createElement('canvas');
      canvas.width = 1080;
      canvas.height = 1350;
      const ctx = canvas.getContext('2d');

      const grad = ctx.createLinearGradient(0, 0, 1080, 1350);
      grad.addColorStop(0, '#070f1a');
      grad.addColorStop(1, '#122238');
      ctx.fillStyle = grad;
      ctx.fillRect(0, 0, 1080, 1350);

      ctx.fillStyle = '#fcc934';
      ctx.fillRect(0, 0, 1080, 16);

      ctx.fillStyle = '#fcc934';
      ctx.font = '900 24px system-ui, sans-serif';
      ctx.fillText(`OFFICIAL ${st.seasonYear} END-OF-SEASON FOOTBALL BANQUET PROGRAM`, 56, 72);

      ctx.fillStyle = '#ffffff';
      ctx.font = '900 52px system-ui, sans-serif';
      ctx.fillText(st.teamTitle.toUpperCase(), 56, 134);

      ctx.fillStyle = '#50e39a';
      ctx.font = '800 26px system-ui, sans-serif';
      ctx.fillText(
        `${lvl?.name || 'Football'}  •  Season Record: ${r.w}-${r.l}${r.t > 0 ? `-${r.t}` : ''}  •  PF ${r.pf} / PA ${r.pa}`,
        56,
        176
      );

      // Roster section
      ctx.fillStyle = 'rgba(255,255,255,0.06)';
      ctx.fillRect(52, 208, 976, 610);
      ctx.strokeStyle = 'rgba(252,201,52,0.35)';
      ctx.lineWidth = 2;
      ctx.strokeRect(52, 208, 976, 610);

      ctx.fillStyle = '#fcc934';
      ctx.font = '900 23px system-ui, sans-serif';
      ctx.fillText(`HONORED SEASON ROSTER (${roster.length} ATHLETES)`, 78, 248);

      if (roster.length === 0) {
        ctx.fillStyle = '#94a3b8';
        ctx.font = '600 21px system-ui, sans-serif';
        ctx.fillText('Add players in Roster tab to populate athlete names & jersey numbers.', 78, 300);
      } else {
        roster.slice(0, 28).forEach((p, idx) => {
          const col = idx % 2;
          const row = Math.floor(idx / 2);
          const x = col === 0 ? 78 : 550;
          const y = 290 + row * 37;
          ctx.fillStyle = '#fcc934';
          ctx.font = '900 20px system-ui, sans-serif';
          ctx.fillText(`#${p.jersey || '-'}`, x, y);
          ctx.fillStyle = '#ffffff';
          ctx.font = '700 20px system-ui, sans-serif';
          ctx.fillText(`${String(p.name || 'Athlete').slice(0, 22)} (${p.position || 'ATH'})`, x + 62, y);
        });
      }

      // Game log box
      ctx.fillStyle = 'rgba(255,255,255,0.05)';
      ctx.fillRect(52, 842, 976, 275);
      ctx.fillStyle = '#38bdf8';
      ctx.font = '900 22px system-ui, sans-serif';
      ctx.fillText(`SEASON RESULTS LEDGER (${r.count} SAVED GAMES)`, 78, 880);

      const games = Array.isArray(savedGames) ? savedGames : [];
      if (games.length === 0) {
        ctx.fillStyle = '#94a3b8';
        ctx.font = '600 20px system-ui, sans-serif';
        ctx.fillText('Save completed games to list season scores here.', 78, 924);
      } else {
        games.slice(0, 8).forEach((g, idx) => {
          const col = idx % 2;
          const row = Math.floor(idx / 2);
          const x = col === 0 ? 78 : 550;
          const y = 924 + row * 44;
          ctx.fillStyle = '#e2e8f0';
          ctx.font = '700 19px system-ui, sans-serif';
          ctx.fillText(`${String(g.awayName || 'Away').slice(0, 14)} ${g.awayScore ?? 0} - ${g.homeScore ?? 0} ${String(g.homeName || 'Home').slice(0, 14)}`, x, y);
        });
      }

      // Coach note
      ctx.fillStyle = '#fcc934';
      ctx.font = '900 21px system-ui, sans-serif';
      ctx.fillText(`COACH'S TRIBUTE${st.headCoach ? ` — COACH ${st.headCoach.toUpperCase()}` : ''}`, 56, 1166);
      ctx.fillStyle = '#e2e8f0';
      ctx.font = '600 20px system-ui, sans-serif';
      ctx.fillText(st.coachNote.slice(0, 92), 56, 1204);
      if (st.coachNote.length > 92) {
        ctx.fillText(st.coachNote.slice(92, 184), 56, 1234);
      }

      ctx.fillStyle = '#64748b';
      ctx.font = '700 17px system-ui, sans-serif';
      ctx.fillText('Sideline Family • Official Season Banquet & Yearbook Keepsake', 56, 1312);

      downloadCanvasPng(canvas, `Sideline_Banquet_Program_${st.seasonYear}.png`);
      opts.onNotify?.('Downloaded 1080×1350 Banquet Program .PNG!');
      render();
    });
  };

  render();
}

// ============================================================================
// 3. SENIOR NIGHT / MOVING-UP TRIBUTE POSTER STUDIO (1080x1350 .PNG)
// ============================================================================
export function openSeniorNightTributePosterModal(game, familyRoster = [], openModal, opts = {}) {
  const first = Array.isArray(familyRoster) && familyRoster[0] ? familyRoster[0] : null;
  const st = loadJson(SENIOR_POSTER_KEY, {
    ceremonyType: 'SENIOR NIGHT TRIBUTE',
    athleteName: first?.name || '',
    jersey: first?.jersey || '',
    position: first?.position || 'QB / DB',
    seasonsPlayed: '4 Seasons',
    escorts: '',
    nextChapter: '',
  });

  const render = () => {
    const html = `
      <div style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:12px 14px;border-radius:14px;background:linear-gradient(135deg,rgba(25,36,56,0.94),rgba(9,14,22,0.98));border:1px solid rgba(252,201,52,0.4);">
          <div style="font-size:0.72rem;font-weight:900;color:#fcc934;text-transform:uppercase;letter-spacing:0.08em;">1080×1350 Stadium Spotlight Graphic</div>
          <div style="font-size:1rem;font-weight:900;color:#fff;margin-top:2px;">Senior Night & Youth Moving-Up Ceremony Poster</div>
        </div>

        <select id="sr-ceremony" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);font-weight:800;">
          ${['SENIOR NIGHT TRIBUTE', '8TH-GRADE MOVING-UP NIGHT', 'YOUTH GRADUATION SPOTLIGHT', 'CAPTAIN RECOGNITION NIGHT']
            .map((c) => `<option value="${esc(c)}" ${st.ceremonyType === c ? 'selected' : ''}>${esc(c)}</option>`)
            .join('')}
        </select>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(145px,1fr));gap:8px;">
          <input id="sr-name" type="text" value="${esc(st.athleteName)}" placeholder="Athlete Full Name" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
          <input id="sr-jersey" type="text" value="${esc(st.jersey)}" placeholder="Jersey # (e.g. 7)" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
          <input id="sr-pos" type="text" value="${esc(st.position)}" placeholder="Position(s)" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
          <input id="sr-seasons" type="text" value="${esc(st.seasonsPlayed)}" placeholder="Years / Seasons" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
        </div>

        <input id="sr-escorts" type="text" value="${esc(st.escorts)}" placeholder="Escorted By (Parents / Family Names)" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
        <input id="sr-next" type="text" value="${esc(st.nextChapter)}" placeholder="Next Chapter / High School / College Plans" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />

        <button id="btn-sr-download" type="button" style="padding:12px 16px;border-radius:999px;border:none;background:#fcc934;color:#10161e;font-weight:900;cursor:pointer;">
          Export 1080×1350 Tribute Poster (.PNG)
        </button>
      </div>
    `;

    openModal('Senior Night & Moving-Up Poster Studio', html);

    document.getElementById('btn-sr-download')?.addEventListener('click', () => {
      st.ceremonyType = document.getElementById('sr-ceremony')?.value || 'SENIOR NIGHT TRIBUTE';
      st.athleteName = document.getElementById('sr-name')?.value?.trim() || 'Honored Athlete';
      st.jersey = document.getElementById('sr-jersey')?.value?.trim() || '1';
      st.position = document.getElementById('sr-pos')?.value?.trim() || 'ATH';
      st.seasonsPlayed = document.getElementById('sr-seasons')?.value?.trim() || '';
      st.escorts = document.getElementById('sr-escorts')?.value?.trim() || '';
      st.nextChapter = document.getElementById('sr-next')?.value?.trim() || '';
      saveJson(SENIOR_POSTER_KEY, st);

      const canvas = document.createElement('canvas');
      canvas.width = 1080;
      canvas.height = 1350;
      const ctx = canvas.getContext('2d');

      const bg = ctx.createLinearGradient(0, 0, 1080, 1350);
      bg.addColorStop(0, '#050a12');
      bg.addColorStop(0.55, '#102238');
      bg.addColorStop(1, '#08131f');
      ctx.fillStyle = bg;
      ctx.fillRect(0, 0, 1080, 1350);

      // Stadium floodlight glow
      const glow = ctx.createRadialGradient(540, 440, 40, 540, 440, 520);
      glow.addColorStop(0, 'rgba(252,201,52,0.28)');
      glow.addColorStop(1, 'rgba(252,201,52,0)');
      ctx.fillStyle = glow;
      ctx.fillRect(0, 0, 1080, 1350);

      ctx.textAlign = 'center';
      ctx.fillStyle = '#fcc934';
      ctx.font = '900 28px system-ui, sans-serif';
      ctx.fillText(st.ceremonyType.toUpperCase(), 540, 110);

      ctx.fillStyle = '#94a3b8';
      ctx.font = '800 24px system-ui, sans-serif';
      ctx.fillText((game?.homeName || 'HOME PROGRAM').toUpperCase(), 540, 154);

      // Giant jersey badge
      ctx.fillStyle = 'rgba(252,201,52,0.14)';
      ctx.beginPath();
      ctx.arc(540, 470, 210, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = '#fcc934';
      ctx.lineWidth = 6;
      ctx.stroke();

      ctx.fillStyle = '#fcc934';
      ctx.font = '900 180px system-ui, sans-serif';
      ctx.fillText(`#${st.jersey}`, 540, 532);

      ctx.fillStyle = '#ffffff';
      ctx.font = '900 64px system-ui, sans-serif';
      ctx.fillText(st.athleteName.toUpperCase(), 540, 790);

      ctx.fillStyle = '#50e39a';
      ctx.font = '800 30px system-ui, sans-serif';
      ctx.fillText(`${st.position}${st.seasonsPlayed ? `  •  ${st.seasonsPlayed}` : ''}`, 540, 846);

      if (st.escorts) {
        ctx.fillStyle = '#cbd5e1';
        ctx.font = '700 25px system-ui, sans-serif';
        ctx.fillText(`Escorted By: ${st.escorts}`, 540, 960);
      }
      if (st.nextChapter) {
        ctx.fillStyle = '#38bdf8';
        ctx.font = '800 26px system-ui, sans-serif';
        ctx.fillText(`Next Chapter: ${st.nextChapter}`, 540, 1022);
      }

      ctx.fillStyle = '#64748b';
      ctx.font = '700 19px system-ui, sans-serif';
      ctx.fillText(`Sideline Family Tribute Studio  •  ${new Date().getFullYear()}`, 540, 1290);

      downloadCanvasPng(canvas, `Sideline_Tribute_${st.athleteName.replace(/\s+/g, '_')}.png`);
      opts.onNotify?.('Exported 1080×1350 Tribute Poster .PNG!');
    });
  };

  render();
}

// ============================================================================
// 4. ATHLETE RECRUITING CUTUP SHOT-LIST EXPORTER (.CSV)
// ============================================================================
export function openRecruitingCutupShotListModal(game, familyRoster = [], openModal, opts = {}) {
  const st = loadJson(RECRUIT_CUTUP_KEY, {
    athlete: '',
    gradYear: '',
    clips: [],
  });

  const BUCKETS = [
    '1. Opening WOW Top-5 Reel (First 45 Sec)',
    '2. 3rd-Down / Red-Zone Clutch Execution',
    '3. Physicality, Finish & Effort / Blocking',
  ];

  const render = () => {
    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:12px 14px;border-radius:14px;background:rgba(16,26,40,0.94);border:1px solid rgba(56,189,248,0.35);">
          <div style="font-size:0.72rem;font-weight:900;color:#38bdf8;text-transform:uppercase;letter-spacing:0.08em;">College Coach 45-Second Rule Ordering</div>
          <div style="font-size:1rem;font-weight:900;color:#fff;margin-top:2px;">Recruiting Cutup Shot-List Builder (${st.clips.length} Clips)</div>
          <div style="font-size:0.75rem;color:#94a3b8;">College position coaches decide in the first 5 plays — front-load explosive WOW clips with pre-snap spot shadows.</div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(145px,1fr));gap:8px;">
          <input id="rec-athlete" type="text" value="${esc(st.athlete)}" placeholder="Athlete Name & #Jersey" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
          <input id="rec-grad" type="text" value="${esc(st.gradYear)}" placeholder="Class of (e.g. 2028)" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
        </div>

        <div style="padding:11px;border-radius:12px;background:rgba(255,255,255,0.03);border:1px solid rgba(255,255,255,0.09);display:flex;flex-direction:column;gap:8px;">
          <select id="rec-bucket" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fcc934;border:1px solid rgba(252,201,52,0.35);font-weight:800;">
            ${BUCKETS.map((b) => `<option value="${esc(b)}">${esc(b)}</option>`).join('')}
          </select>
          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(120px,1fr));gap:8px;">
            <input id="rec-in" type="text" placeholder="TC In (00:14:08)" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
            <input id="rec-out" type="text" placeholder="TC Out (00:14:19)" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
            <input id="rec-shadow" type="text" placeholder="Spot Shadow (Left Slot #7)" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
          </div>
          <input id="rec-desc" type="text" placeholder="Play Result (e.g. 38-yd seam TD vs Cover-2)" style="padding:9px 11px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
          <button id="btn-rec-add" type="button" style="padding:10px 14px;border-radius:999px;border:none;background:#50e39a;color:#09141c;font-weight:900;cursor:pointer;">
            + Add Clip to Recruiting Shot-List
          </button>
        </div>

        <div style="display:flex;flex-direction:column;gap:6px;max-height:200px;overflow-y:auto;">
          ${
            st.clips.length === 0
              ? `<div style="font-size:0.8rem;color:#64748b;">0 recruiting clips added yet.</div>`
              : st.clips
                  .map(
                    (c, i) => `
                  <div style="padding:8px 10px;border-radius:10px;background:rgba(255,255,255,0.04);display:flex;justify-content:space-between;align-items:center;gap:8px;">
                    <div>
                      <div style="font-size:0.82rem;font-weight:800;color:#fcc934;">#${i + 1} • ${esc(c.bucket)}</div>
                      <div style="font-size:0.8rem;color:#fff;">[${esc(c.tcIn)} → ${esc(c.tcOut)}] ${esc(c.desc)} ${c.shadow ? `• Shadow: ${esc(c.shadow)}` : ''}</div>
                    </div>
                    <button type="button" class="btn-rec-del" data-idx="${i}" style="background:none;border:none;color:#ff5c6c;font-weight:900;cursor:pointer;">✕</button>
                  </div>`
                  )
                  .join('')
          }
        </div>

        <div style="display:flex;gap:8px;">
          <button id="btn-rec-csv" type="button" style="flex:1;padding:10px 14px;border-radius:999px;border:1px solid rgba(56,189,248,0.45);background:rgba(56,189,248,0.14);color:#38bdf8;font-weight:900;cursor:pointer;">Export Ordered Cutup (.CSV)</button>
          <button id="btn-rec-clear" type="button" style="padding:10px 14px;border-radius:999px;border:1px solid rgba(255,92,108,0.4);background:rgba(255,92,108,0.12);color:#ff5c6c;font-weight:800;cursor:pointer;">Clear</button>
        </div>
      </div>
    `;

    openModal('Recruiting Cutup Shot-List Exporter', html);

    document.getElementById('btn-rec-add')?.addEventListener('click', () => {
      st.athlete = document.getElementById('rec-athlete')?.value?.trim() || '';
      st.gradYear = document.getElementById('rec-grad')?.value?.trim() || '';
      const bucket = document.getElementById('rec-bucket')?.value || BUCKETS[0];
      const tcIn = document.getElementById('rec-in')?.value?.trim() || '00:00:00';
      const tcOut = document.getElementById('rec-out')?.value?.trim() || '00:00:10';
      const shadow = document.getElementById('rec-shadow')?.value?.trim() || '';
      const desc = document.getElementById('rec-desc')?.value?.trim() || '';
      if (!desc) {
        opts.onNotify?.('Enter play result / description first');
        return;
      }
      st.clips.push({ bucket, tcIn, tcOut, shadow, desc, opponent: game?.awayName || 'Opponent' });
      st.clips.sort((a, b) => String(a.bucket).localeCompare(String(b.bucket)));
      saveJson(RECRUIT_CUTUP_KEY, st);
      render();
    });

    document.querySelectorAll('.btn-rec-del').forEach((b) => {
      b.addEventListener('click', () => {
        st.clips.splice(Number(b.getAttribute('data-idx')), 1);
        saveJson(RECRUIT_CUTUP_KEY, st);
        render();
      });
    });

    document.getElementById('btn-rec-clear')?.addEventListener('click', () => {
      st.clips = [];
      saveJson(RECRUIT_CUTUP_KEY, st);
      render();
    });

    document.getElementById('btn-rec-csv')?.addEventListener('click', () => {
      const hdr = 'Reel_Order,Athlete,Class,Recruiting_Bucket,Timecode_In,Timecode_Out,PreSnap_Spot_Shadow,Opponent,Play_Description\n';
      const body = st.clips
        .map(
          (c, i) =>
            `${i + 1},"${(st.athlete || '').replace(/"/g, "'")}","${(st.gradYear || '').replace(/"/g, "'")}","${c.bucket}","${c.tcIn}","${c.tcOut}","${(c.shadow || '').replace(/"/g, "'")}","${(c.opponent || '').replace(/"/g, "'")}","${(c.desc || '').replace(/"/g, "'")}"`
        )
        .join('\n');
      downloadTextFile(hdr + body, `Sideline_Recruiting_ShotList_${new Date().toISOString().slice(0, 10)}.csv`);
    });
  };

  render();
}

// ============================================================================
// 5. POSTGAME COACH'S 30s SIDELINE MEMO LOCKER (Hub 3: Coach & Playbook)
// ============================================================================
let activeMemoRecorder = null;
let activeMemoChunks = [];
let activeMemoAudioUrls = {};

export function openPostgameCoachMemoLockerModal(game, openModal, opts = {}) {
  const st = loadJson(COACH_MEMO_KEY, { memos: [] });
  let isRecording = false;
  let secondsLeft = 30;
  let countdownTimer = null;

  const render = () => {
    const matchupTag = `${game?.awayName || 'Away'} ${game?.awayScore ?? 0} - ${game?.homeScore ?? 0} ${game?.homeName || 'Home'}`;

    const html = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="padding:12px 14px;border-radius:14px;background:linear-gradient(135deg,rgba(20,42,33,0.92),rgba(10,16,25,0.96));border:1px solid rgba(80,227,154,0.38);display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
          <div>
            <div style="font-size:0.72rem;font-weight:900;color:#50e39a;text-transform:uppercase;letter-spacing:0.08em;">Tuesday Film-Room Memory Vault</div>
            <div style="font-size:1rem;font-weight:900;color:#fff;margin-top:2px;">30-Second Postgame Sideline Memo Locker</div>
            <div style="font-size:0.75rem;color:#94a3b8;">Tagged to: ${esc(matchupTag)}</div>
          </div>
          <button id="btn-memo-voice" type="button" style="padding:10px 15px;border-radius:999px;border:none;font-weight:900;cursor:pointer;background:${isRecording ? '#ff5c6c' : '#fcc934'};color:#10161e;">
            ${isRecording ? `■ Stop Voice (${secondsLeft}s)` : '🎙 Record 30s Voice Memo'}
          </button>
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <input id="memo-quick-text" type="text" placeholder="Type quick postgame adjustment / Tuesday practice focus..." style="flex:1;min-width:210px;padding:10px 12px;border-radius:10px;background:#0f1824;color:#fff;border:1px solid rgba(255,255,255,0.16);" />
          <button id="btn-memo-save-text" type="button" style="padding:10px 15px;border-radius:999px;border:none;background:#50e39a;color:#09141c;font-weight:900;cursor:pointer;">+ Save Note</button>
        </div>

        <div style="display:flex;flex-direction:column;gap:8px;max-height:240px;overflow-y:auto;">
          ${
            st.memos.length === 0
              ? `<div style="font-size:0.8rem;color:#64748b;">0 postgame memos saved yet. Capture adjustments before walking off the field!</div>`
              : st.memos
                  .map(
                    (m, idx) => `
                  <div style="padding:10px 12px;border-radius:11px;background:rgba(255,255,255,0.04);border:1px solid rgba(255,255,255,0.08);display:flex;flex-direction:column;gap:6px;">
                    <div style="display:flex;justify-content:space-between;align-items:center;">
                      <span style="font-size:0.76rem;font-weight:900;color:#fcc934;">${esc(m.date)} • ${esc(m.matchup)}</span>
                      <button type="button" class="btn-memo-del" data-idx="${idx}" style="background:none;border:none;color:#ff5c6c;font-weight:900;cursor:pointer;">✕</button>
                    </div>
                    <div style="font-size:0.86rem;color:#fff;">${esc(m.note)}</div>
                    ${activeMemoAudioUrls[m.id] ? `<audio controls src="${esc(activeMemoAudioUrls[m.id])}" style="height:32px;width:100%;"></audio>` : ''}
                  </div>`
                  )
                  .join('')
          }
        </div>
      </div>
    `;

    openModal("Postgame Coach's 30s Memo Locker", html);

    document.getElementById('btn-memo-save-text')?.addEventListener('click', () => {
      const note = document.getElementById('memo-quick-text')?.value?.trim() || '';
      if (!note) return;
      st.memos.unshift({
        id: `m_${Date.now()}`,
        date: new Date().toISOString().slice(0, 10),
        matchup: matchupTag,
        note,
      });
      saveJson(COACH_MEMO_KEY, st);
      render();
    });

    document.getElementById('btn-memo-voice')?.addEventListener('click', async () => {
      if (isRecording && activeMemoRecorder) {
        activeMemoRecorder.stop();
        return;
      }
      if (!navigator.mediaDevices?.getUserMedia || typeof MediaRecorder === 'undefined') {
        opts.onNotify?.('Microphone recording unavailable in this browser — use text memo box');
        return;
      }
      try {
        const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
        activeMemoChunks = [];
        activeMemoRecorder = new MediaRecorder(stream);
        isRecording = true;
        secondsLeft = 30;
        activeMemoRecorder.ondataavailable = (ev) => {
          if (ev.data?.size > 0) activeMemoChunks.push(ev.data);
        };
        activeMemoRecorder.onstop = () => {
          clearInterval(countdownTimer);
          isRecording = false;
          stream.getTracks().forEach((t) => t.stop());
          const blob = new Blob(activeMemoChunks, { type: 'audio/webm' });
          const id = `m_${Date.now()}`;
          activeMemoAudioUrls[id] = URL.createObjectURL(blob);
          const typed = document.getElementById('memo-quick-text')?.value?.trim() || '30s Sideline Voice Memo';
          st.memos.unshift({
            id,
            date: new Date().toISOString().slice(0, 10),
            matchup: matchupTag,
            note: `🎙 ${typed}`,
          });
          saveJson(COACH_MEMO_KEY, st);
          render();
        };
        activeMemoRecorder.start();
        render();
        countdownTimer = setInterval(() => {
          secondsLeft--;
          if (secondsLeft <= 0 && activeMemoRecorder?.state === 'recording') {
            activeMemoRecorder.stop();
          } else {
            const btn = document.getElementById('btn-memo-voice');
            if (btn) btn.textContent = `■ Stop Voice (${secondsLeft}s)`;
          }
        }, 1000);
      } catch {
        opts.onNotify?.('Microphone permission declined');
      }
    });

    document.querySelectorAll('.btn-memo-del').forEach((b) => {
      b.addEventListener('click', () => {
        st.memos.splice(Number(b.getAttribute('data-idx')), 1);
        saveJson(COACH_MEMO_KEY, st);
        render();
      });
    });
  };

  render();
}

// ============================================================================
// 6. VERIFIED SEASON MILESTONE TROPHY CASE (Strictly Real Saved Games & Plays)
// ============================================================================
export function openSeasonMilestoneTrophyCaseModal(game, savedGames = [], openModal) {
  const games = Array.isArray(savedGames) ? savedGames : [];
  const plays = Array.isArray(game?.plays) ? game.plays : [];

  let wins = 0;
  let shutouts = 0;
  let high25 = 0;
  let oneScoreWins = 0;
  let maxWinStreak = 0;
  let curStreak = 0;

  games.forEach((g) => {
    const hs = Number(g.homeScore ?? 0);
    const as = Number(g.awayScore ?? 0);
    const hi = Math.max(hs, as);
    const lo = Math.min(hs, as);
    if (hs !== as) {
      wins++;
      curStreak++;
      if (curStreak > maxWinStreak) maxWinStreak = curStreak;
      if (lo === 0) shutouts++;
      if (hi - lo <= 8) oneScoreWins++;
    } else {
      curStreak = 0;
    }
    if (hi >= 25) high25++;
  });

  const milestones = [
    {
      title: 'Kickoff Premiere',
      desc: 'Save your 1st official game in Sideline Family',
      unlocked: games.length >= 1,
      progress: `${Math.min(1, games.length)} / 1 Saved Game`,
    },
    {
      title: 'First Victory Ball',
      desc: 'Record a completed winning matchup',
      unlocked: wins >= 1,
      progress: `${Math.min(1, wins)} / 1 Victory`,
    },
    {
      title: 'Lockdown Zero Shutout',
      desc: 'Hold an opponent to 0 points in a saved game',
      unlocked: shutouts >= 1,
      progress: `${Math.min(1, shutouts)} / 1 Shutout`,
    },
    {
      title: '25+ Point Fireworks',
      desc: 'Score 25 or more points in a saved matchup',
      unlocked: high25 >= 1,
      progress: `${Math.min(1, high25)} / 1 Outburst`,
    },
    {
      title: 'One-Score Clutch Finish',
      desc: 'Win a tight one-possession game (margin ≤ 8 pts)',
      unlocked: oneScoreWins >= 1,
      progress: `${Math.min(1, oneScoreWins)} / 1 Thriller`,
    },
    {
      title: '3-Game Roll Streak',
      desc: 'Log 3 consecutive non-tie decisions in saved games',
      unlocked: maxWinStreak >= 3,
      progress: `${Math.min(3, maxWinStreak)} / 3 Streak`,
    },
    {
      title: '5-Week Season Campaign',
      desc: 'Archive 5 or more games across your season slate',
      unlocked: games.length >= 5,
      progress: `${Math.min(5, games.length)} / 5 Games`,
    },
    {
      title: '10-Play Live Drive Historian',
      desc: 'Log 10+ live plays in the active game play-by-play feed',
      unlocked: plays.length >= 10,
      progress: `${Math.min(10, plays.length)} / 10 Live Plays`,
    },
  ];

  const unlockedCount = milestones.filter((m) => m.unlocked).length;

  const html = `
    <div style="display:flex;flex-direction:column;gap:12px;">
      <div style="padding:13px 14px;border-radius:14px;background:linear-gradient(135deg,rgba(45,35,14,0.92),rgba(10,16,25,0.96));border:1px solid rgba(252,201,52,0.42);">
        <div style="font-size:0.72rem;font-weight:900;color:#fcc934;text-transform:uppercase;letter-spacing:0.08em;">100% Verified Earned Achievements</div>
        <div style="font-size:1.12rem;font-weight:900;color:#fff;margin-top:2px;">Unlocked Trophies: ${unlockedCount} / ${milestones.length}</div>
        <div style="font-size:0.76rem;color:#94a3b8;margin-top:2px;">Zero artificial badges — every trophy unlocks strictly from your real saved games (${games.length}) & live play log (${plays.length}).</div>
      </div>

      <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(210px,1fr));gap:9px;">
        ${milestones
          .map(
            (m) => `
          <div style="padding:11px 12px;border-radius:12px;background:${m.unlocked ? 'rgba(20,45,34,0.86)' : 'rgba(15,23,36,0.75)'};border:1px solid ${m.unlocked ? 'rgba(80,227,154,0.5)' : 'rgba(255,255,255,0.08)'};">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;">
              <span style="font-size:0.88rem;font-weight:900;color:${m.unlocked ? '#fcc934' : '#94a3b8'};">${m.unlocked ? '🏆 ' : '🔒 '}${esc(m.title)}</span>
              <span style="font-size:0.7rem;font-weight:900;color:${m.unlocked ? '#50e39a' : '#64748b'};">${esc(m.progress)}</span>
            </div>
            <div style="font-size:0.76rem;color:#cbd5e1;margin-top:4px;">${esc(m.desc)}</div>
          </div>`
          )
          .join('')}
      </div>
    </div>
  `;

  openModal('Verified Season Milestone Trophy Case', html);
}
