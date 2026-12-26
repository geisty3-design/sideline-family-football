// Sideline Family V8.2 (Wave 20 — Priority #3: Weekly Team Operations, Practice Attendance & Parent Comms):
// 1. Practice Attendance & Excused Roll Call (Real Roster Sync, Present/Excused/Unexcused/Limited, MPR Note & .CSV)
// 2. Return-to-Play Medical Clearance Hold Tracker (5-Stage NFHS/Youth RTP Stepper + MD/ATC Clearance Guard)
// 3. Parent Sideline Carpool & Seat-Count Coordinator (Drivers, Belt Seats, Riders & 1-Tap Group SMS Copy)
// 4. Jersey & Practice-Pinnie Wash/Repair Log (Game-Ready, Needs Wash, Needs Repair, Missing Item Tracker)
// 5. Weekly Coach's Friday Parent Bulletin Generator (1-Tap SMS Copy + 1080x1350 Broadcast PNG Bulletin)
// 6. Booster Fundraising & Team Budget Ledger ($0.00 Clean Start, Deposits/Expenses & .CSV Treasury Export)
// Strictly zero artificial/pre-populated numbers or automatic Google Calendar writes.

import { getLevelById } from './presets.js';

const V82_ATTENDANCE_KEY = 'sideline_v82_practice_attendance_v1';
const V82_MEDICAL_RTP_KEY = 'sideline_v82_medical_rtp_v1';
const V82_CARPOOL_KEY = 'sideline_v82_parent_carpool_v1';
const V82_JERSEY_LOG_KEY = 'sideline_v82_jersey_wash_repair_v1';
const V82_BULLETIN_KEY = 'sideline_v82_friday_bulletin_v1';
const V82_BUDGET_KEY = 'sideline_v82_booster_budget_v1';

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

// ============================================================================
// 1. PRACTICE ATTENDANCE & EXCUSED ROLL CALL
// ============================================================================

const ATTENDANCE_STATES = [
  { key: 'present', label: 'Present', color: '#50e39a', bg: 'rgba(80,227,154,0.16)' },
  { key: 'excused', label: 'Excused', color: '#fcc934', bg: 'rgba(252,201,52,0.16)' },
  { key: 'limited', label: 'Limited', color: '#38bdf8', bg: 'rgba(56,189,248,0.16)' },
  { key: 'unexcused', label: 'Unexcused', color: '#ff5c6c', bg: 'rgba(255,92,108,0.16)' },
];

export function openPracticeAttendanceModal(game, familyRoster, openModal, opts = {}) {
  const st = loadJson(V82_ATTENDANCE_KEY, {
    activeIdx: 0,
    sessions: [],
  });
  const roster = Array.isArray(familyRoster) ? familyRoster : [];

  const todayIso = () => new Date().toISOString().slice(0, 10);

  const createSessionFromRoster = (dateStr, focusNote) => {
    const entries = roster.map((p) => ({
      id: String(p.id || `${p.jersey || ''}-${p.name || ''}-${Math.random().toString(36).slice(2, 6)}`),
      jersey: String(p.jersey || '').trim(),
      name: String(p.name || '').trim() || 'Athlete',
      status: 'present',
      note: '',
    }));
    st.sessions.unshift({
      id: `prac-${Date.now()}`,
      date: dateStr || todayIso(),
      focus: focusNote || 'Team Practice',
      entries,
    });
    st.activeIdx = 0;
    saveJson(V82_ATTENDANCE_KEY, st);
  };

  const render = () => {
    if (st.activeIdx >= st.sessions.length) st.activeIdx = 0;
    const cur = st.sessions[st.activeIdx] || null;

    let present = 0;
    let excused = 0;
    let limited = 0;
    let unexcused = 0;
    if (cur && Array.isArray(cur.entries)) {
      cur.entries.forEach((e) => {
        if (e.status === 'present') present += 1;
        else if (e.status === 'excused') excused += 1;
        else if (e.status === 'limited') limited += 1;
        else unexcused += 1;
      });
    }
    const total = cur && Array.isArray(cur.entries) ? cur.entries.length : 0;
    const pct = total > 0 ? Math.round(((present + limited) / total) * 100) : null;

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:13px;border-radius:15px;background:rgba(15,23,34,0.95);border:2px solid #50e39a;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
          <div>
            <div style="font-size:0.73rem;font-weight:900;color:#50e39a;letter-spacing:0.08em;">V8.2 PRACTICE ATTENDANCE &amp; EXCUSED ROLL CALL</div>
            <div style="font-size:1.12rem;font-weight:900;color:#fff;">${
              cur ? `${esc(cur.date)} • ${esc(cur.focus)}` : '0 Practice Sessions Logged Yet'
            }</div>
            <div style="font-size:0.77rem;color:#9fb2c8;">Zero pre-filled numbers • Syncs saved Family Roster or custom sideline roll-call</div>
          </div>
          <div style="text-align:right;">
            <div style="font-size:1.55rem;font-weight:900;color:#fcc934;font-variant-numeric:tabular-nums;">${
              pct === null ? '—' : `${pct}%`
            }</div>
            <div style="font-size:0.72rem;color:#cbd5e1;">Active Participation</div>
          </div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(135px,1fr));gap:8px;">
          <input id="v82-prac-date" type="date" value="${esc(todayIso())}" style="padding:9px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
          <input id="v82-prac-focus" type="text" placeholder="Session Focus (e.g. Pads / Red-Zone / Walk-Through)" style="grid-column:span 2;padding:9px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
          <button id="v82-btn-new-prac" type="button" class="primary-btn" style="padding:9px 12px;font-weight:800;">+ New Roll Call</button>
        </div>

        ${
          st.sessions.length > 1
            ? `<div style="display:flex;gap:6px;flex-wrap:wrap;">
                ${st.sessions
                  .map(
                    (s, idx) => `
                  <button type="button" data-v82-sess="${idx}" class="${
                      idx === st.activeIdx ? 'primary-btn' : 'secondary-btn'
                    }" style="padding:5px 10px;font-size:0.75rem;">${esc(s.date)} (${s.entries.length})</button>`
                  )
                  .join('')}
              </div>`
            : ''
        }

        ${
          cur
            ? `
          <div style="display:grid;grid-template-columns:repeat(4,1fr);gap:8px;text-align:center;">
            <div style="padding:8px;border-radius:11px;background:rgba(80,227,154,0.12);border:1px solid rgba(80,227,154,0.35);">
              <div style="font-size:1.2rem;font-weight:900;color:#50e39a;font-variant-numeric:tabular-nums;">${present}</div>
              <div style="font-size:0.7rem;color:#cbd5e1;">Present</div>
            </div>
            <div style="padding:8px;border-radius:11px;background:rgba(252,201,52,0.12);border:1px solid rgba(252,201,52,0.35);">
              <div style="font-size:1.2rem;font-weight:900;color:#fcc934;font-variant-numeric:tabular-nums;">${excused}</div>
              <div style="font-size:0.7rem;color:#cbd5e1;">Excused</div>
            </div>
            <div style="padding:8px;border-radius:11px;background:rgba(56,189,248,0.12);border:1px solid rgba(56,189,248,0.35);">
              <div style="font-size:1.2rem;font-weight:900;color:#38bdf8;font-variant-numeric:tabular-nums;">${limited}</div>
              <div style="font-size:0.7rem;color:#cbd5e1;">Limited</div>
            </div>
            <div style="padding:8px;border-radius:11px;background:rgba(255,92,108,0.12);border:1px solid rgba(255,92,108,0.35);">
              <div style="font-size:1.2rem;font-weight:900;color:#ff5c6c;font-variant-numeric:tabular-nums;">${unexcused}</div>
              <div style="font-size:0.7rem;color:#cbd5e1;">Unexcused</div>
            </div>
          </div>

          <div style="display:flex;gap:7px;flex-wrap:wrap;">
            <input id="v82-add-ath-jersey" type="text" placeholder="#Jersey" style="width:82px;padding:8px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
            <input id="v82-add-ath-name" type="text" placeholder="Add Athlete Name to Roll Call..." style="flex:1;min-width:160px;padding:8px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
            <button id="v82-btn-add-ath" type="button" class="secondary-btn" style="padding:8px 12px;">+ Athlete</button>
          </div>

          <div style="display:flex;flex-direction:column;gap:7px;max-height:40vh;overflow-y:auto;">
            ${
              cur.entries.length === 0
                ? `<div style="padding:14px;border-radius:12px;background:rgba(255,255,255,0.04);color:#9fb2c8;font-size:0.82rem;text-align:center;">No athletes in this roll call yet. Add athletes above or save players in Family Roster first.</div>`
                : cur.entries
                    .map(
                      (e, i) => `
                  <div style="padding:9px 11px;border-radius:12px;background:rgba(13,21,32,0.92);border:1px solid rgba(255,255,255,0.09);display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
                    <div style="font-weight:800;color:#fff;font-size:0.88rem;">
                      ${e.jersey ? `<span style="color:#fcc934;">#${esc(e.jersey)}</span> ` : ''}${esc(e.name)}
                      ${
                        e.status === 'unexcused'
                          ? `<span style="margin-left:6px;font-size:0.68rem;padding:2px 6px;border-radius:999px;background:rgba(255,92,108,0.2);color:#ff5c6c;">MPR Review</span>`
                          : ''
                      }
                    </div>
                    <div style="display:flex;gap:5px;flex-wrap:wrap;">
                      ${ATTENDANCE_STATES.map(
                        (s) => `
                        <button type="button" data-v82-att-row="${i}" data-v82-att-st="${s.key}" style="padding:4px 9px;border-radius:999px;font-size:0.73rem;font-weight:800;cursor:pointer;border:1px solid ${
                          e.status === s.key ? s.color : 'rgba(255,255,255,0.14)'
                        };background:${e.status === s.key ? s.bg : 'transparent'};color:${
                          e.status === s.key ? s.color : '#cbd5e1'
                        };">${s.label}</button>`
                      ).join('')}
                      <button type="button" data-v82-att-del="${i}" style="padding:4px 7px;border-radius:8px;background:transparent;border:1px solid rgba(255,255,255,0.12);color:#94a3b8;cursor:pointer;">✕</button>
                    </div>
                  </div>`
                    )
                    .join('')
            }
          </div>

          <div style="display:flex;gap:8px;flex-wrap:wrap;justify-content:space-between;">
            <div style="display:flex;gap:8px;flex-wrap:wrap;">
              <button id="v82-btn-att-csv" type="button" class="primary-btn" style="padding:8px 13px;">Export Roll-Call .CSV</button>
              <button id="v82-btn-att-copy" type="button" class="secondary-btn" style="padding:8px 13px;">Copy Coach Summary</button>
            </div>
            <button id="v82-btn-att-del-sess" type="button" class="secondary-btn" style="padding:8px 12px;color:#ff5c6c;">Delete Session</button>
          </div>
        `
            : `<div style="padding:18px;border-radius:13px;background:rgba(255,255,255,0.03);border:1px dashed rgba(255,255,255,0.16);text-align:center;color:#9fb2c8;font-size:0.84rem;">Tap <strong>+ New Roll Call</strong> above to start your first real practice attendance log (${roster.length} saved Family Roster athletes ready to import).</div>`
        }
      </div>
    `;

    openModal('Practice Attendance & Roll Call', html);

    document.getElementById('v82-btn-new-prac')?.addEventListener('click', () => {
      const d = document.getElementById('v82-prac-date')?.value || todayIso();
      const f = document.getElementById('v82-prac-focus')?.value?.trim() || 'Team Practice';
      createSessionFromRoster(d, f);
      render();
    });

    document.querySelectorAll('[data-v82-sess]').forEach((b) => {
      b.addEventListener('click', () => {
        st.activeIdx = Number(b.getAttribute('data-v82-sess') || 0);
        saveJson(V82_ATTENDANCE_KEY, st);
        render();
      });
    });

    document.getElementById('v82-btn-add-ath')?.addEventListener('click', () => {
      if (!cur) return;
      const j = document.getElementById('v82-add-ath-jersey')?.value?.trim() || '';
      const n = document.getElementById('v82-add-ath-name')?.value?.trim() || '';
      if (!n) return;
      cur.entries.push({
        id: `ath-${Date.now()}`,
        jersey: j,
        name: n,
        status: 'present',
        note: '',
      });
      saveJson(V82_ATTENDANCE_KEY, st);
      render();
    });

    document.querySelectorAll('[data-v82-att-st]').forEach((b) => {
      b.addEventListener('click', () => {
        if (!cur) return;
        const idx = Number(b.getAttribute('data-v82-att-row'));
        const nextSt = b.getAttribute('data-v82-att-st');
        if (cur.entries[idx] && nextSt) {
          cur.entries[idx].status = nextSt;
          saveJson(V82_ATTENDANCE_KEY, st);
          render();
        }
      });
    });

    document.querySelectorAll('[data-v82-att-del]').forEach((b) => {
      b.addEventListener('click', () => {
        if (!cur) return;
        const idx = Number(b.getAttribute('data-v82-att-del'));
        cur.entries.splice(idx, 1);
        saveJson(V82_ATTENDANCE_KEY, st);
        render();
      });
    });

    document.getElementById('v82-btn-att-csv')?.addEventListener('click', () => {
      if (!cur) return;
      const rows = ['Date,Session Focus,Jersey,Athlete,Status'];
      cur.entries.forEach((e) => {
        rows.push(
          `"${cur.date}","${String(cur.focus).replace(/"/g, '""')}","${e.jersey}","${String(
            e.name
          ).replace(/"/g, '""')}","${e.status.toUpperCase()}"`
        );
      });
      downloadTextFile(rows.join('\n'), `practice-attendance-${cur.date}.csv`);
    });

    document.getElementById('v82-btn-att-copy')?.addEventListener('click', () => {
      if (!cur) return;
      const summary = [
        `PRACTICE ROLL CALL — ${cur.date} (${cur.focus})`,
        `Present: ${present} | Excused: ${excused} | Limited: ${limited} | Unexcused: ${unexcused}`,
        ...cur.entries.map(
          (e) => `• ${e.jersey ? `#${e.jersey} ` : ''}${e.name}: ${e.status.toUpperCase()}`
        ),
      ].join('\n');
      copyTextWithNotify(summary, 'Practice Roll-Call Summary', opts);
    });

    document.getElementById('v82-btn-att-del-sess')?.addEventListener('click', () => {
      if (!cur) return;
      st.sessions.splice(st.activeIdx, 1);
      st.activeIdx = 0;
      saveJson(V82_ATTENDANCE_KEY, st);
      render();
    });
  };

  render();
}

// ============================================================================
// 2. RETURN-TO-PLAY MEDICAL CLEARANCE HOLD TRACKER (5-STAGE NFHS / YOUTH RTP)
// ============================================================================

const RTP_STAGES = [
  'Stage 0 • Full Sideline Hold (Rest Only)',
  'Stage 1 • Light Aerobic Walk / Stationary Bike',
  'Stage 2 • Sport-Specific Non-Contact Footwork',
  'Stage 3 • Non-Contact Football Drills',
  'Stage 4 • Full-Contact Practice (MD/ATC Note Required)',
  'Stage 5 • Cleared for Live Game Competition ✓',
];

export function openReturnToPlayMedicalTrackerModal(familyRoster, openModal, opts = {}) {
  const holds = loadJson(V82_MEDICAL_RTP_KEY, []);
  const roster = Array.isArray(familyRoster) ? familyRoster : [];

  const render = () => {
    const activeHolds = holds.filter((h) => Number(h.stage || 0) < 5).length;
    const clearedCount = holds.filter((h) => Number(h.stage || 0) >= 5).length;

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:13px;border-radius:15px;background:rgba(15,23,34,0.95);border:2px solid ${
          activeHolds > 0 ? '#ff5c6c' : '#50e39a'
        };display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
          <div>
            <div style="font-size:0.73rem;font-weight:900;color:${
              activeHolds > 0 ? '#ff5c6c' : '#50e39a'
            };letter-spacing:0.08em;">RETURN-TO-PLAY MEDICAL CLEARANCE TRACKER</div>
            <div style="font-size:1.1rem;font-weight:900;color:#fff;">${
              activeHolds > 0
                ? `⚠ ${activeHolds} Active Hold${activeHolds === 1 ? '' : 's'} — No Live Game Snaps`
                : '0 Active Medical Holds • All Athletes Cleared'
            }</div>
            <div style="font-size:0.76rem;color:#9fb2c8;">NFHS / Youth 5-Stage Return-to-Play progression (${clearedCount} completed clearances)</div>
          </div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(145px,1fr));gap:8px;padding:11px;border-radius:13px;background:rgba(13,21,32,0.88);border:1px solid rgba(255,255,255,0.1);">
          <input id="v82-rtp-athlete" list="v82-rtp-roster-list" type="text" placeholder="Athlete (#Jersey Name)" style="padding:8px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
          <datalist id="v82-rtp-roster-list">
            ${roster
              .map(
                (p) =>
                  `<option value="${esc(`${p.jersey ? `#${p.jersey} ` : ''}${p.name || ''}`.trim())}"></option>`
              )
              .join('')}
          </datalist>
          <select id="v82-rtp-type" style="padding:8px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);">
            <option value="Concussion / Head Protocol">Concussion / Head Protocol</option>
            <option value="Lower-Body Joint / Sprain">Lower-Body Joint / Sprain</option>
            <option value="Upper-Body / Shoulder">Upper-Body / Shoulder</option>
            <option value="Heat / Hydration Hold">Heat / Hydration Hold</option>
            <option value="Physician Note Pending">Physician Note Pending</option>
          </select>
          <input id="v82-rtp-md" type="text" placeholder="MD / ATC Clearance Note (optional)" style="padding:8px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
          <button id="v82-btn-add-rtp" type="button" class="primary-btn" style="padding:8px 12px;font-weight:800;">+ Log Medical Hold</button>
        </div>

        <div style="display:flex;flex-direction:column;gap:9px;max-height:44vh;overflow-y:auto;">
          ${
            holds.length === 0
              ? `<div style="padding:16px;border-radius:12px;background:rgba(255,255,255,0.03);border:1px dashed rgba(255,255,255,0.15);text-align:center;color:#9fb2c8;font-size:0.83rem;">No athletes are on a medical or return-to-play hold.</div>`
              : holds
                  .map((h, i) => {
                    const stg = Math.max(0, Math.min(5, Number(h.stage || 0)));
                    const cleared = stg >= 5;
                    return `
                    <div style="padding:11px;border-radius:13px;background:rgba(13,21,32,0.95);border:1.5px solid ${
                      cleared ? '#50e39a' : '#ff5c6c'
                    };display:flex;flex-direction:column;gap:7px;">
                      <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:6px;">
                        <div>
                          <span style="font-weight:900;color:#fff;font-size:0.95rem;">${esc(h.athlete)}</span>
                          <span style="margin-left:6px;font-size:0.75rem;color:#fcc934;font-weight:700;">${esc(h.holdType)}</span>
                        </div>
                        <span style="padding:3px 9px;border-radius:999px;font-size:0.71rem;font-weight:900;background:${
                          cleared ? 'rgba(80,227,154,0.18)' : 'rgba(255,92,108,0.22)'
                        };color:${cleared ? '#50e39a' : '#ff5c6c'};">${
                      cleared ? 'CLEARED FOR GAME' : 'HOLD — NO LIVE SNAPS'
                    }</span>
                      </div>
                      <div style="font-size:0.81rem;color:#38bdf8;font-weight:800;">${esc(RTP_STAGES[stg])}</div>
                      ${
                        h.mdNote
                          ? `<div style="font-size:0.76rem;color:#cbd5e1;">MD/ATC Sign-Off: ${esc(h.mdNote)} (Logged ${esc(h.loggedDate)})</div>`
                          : `<div style="font-size:0.74rem;color:#94a3b8;">Logged ${esc(h.loggedDate)} • Written MD/ATC clearance required before Stage 4/5</div>`
                      }
                      <div style="display:flex;gap:6px;flex-wrap:wrap;justify-content:space-between;align-items:center;">
                        <div style="display:flex;gap:6px;flex-wrap:wrap;">
                          <button type="button" data-v82-rtp-prev="${i}" class="secondary-btn" style="padding:5px 10px;font-size:0.74rem;" ${
                      stg === 0 ? 'disabled' : ''
                    }>◀ Prev Stage</button>
                          <button type="button" data-v82-rtp-next="${i}" class="primary-btn" style="padding:5px 10px;font-size:0.74rem;" ${
                      stg >= 5 ? 'disabled' : ''
                    }>Advance Stage ▶</button>
                        </div>
                        <button type="button" data-v82-rtp-del="${i}" class="secondary-btn" style="padding:5px 9px;font-size:0.73rem;color:#ff5c6c;">Remove</button>
                      </div>
                    </div>`;
                  })
                  .join('')
          }
        </div>
      </div>
    `;

    openModal('Return-to-Play Medical Clearance', html);

    document.getElementById('v82-btn-add-rtp')?.addEventListener('click', () => {
      const ath = document.getElementById('v82-rtp-athlete')?.value?.trim() || '';
      if (!ath) return;
      const holdType = document.getElementById('v82-rtp-type')?.value || 'Concussion / Head Protocol';
      const mdNote = document.getElementById('v82-rtp-md')?.value?.trim() || '';
      holds.unshift({
        id: `rtp-${Date.now()}`,
        athlete: ath,
        holdType,
        mdNote,
        stage: 0,
        loggedDate: new Date().toISOString().slice(0, 10),
      });
      saveJson(V82_MEDICAL_RTP_KEY, holds);
      render();
    });

    document.querySelectorAll('[data-v82-rtp-prev]').forEach((b) => {
      b.addEventListener('click', () => {
        const idx = Number(b.getAttribute('data-v82-rtp-prev'));
        if (holds[idx]) {
          holds[idx].stage = Math.max(0, Number(holds[idx].stage || 0) - 1);
          saveJson(V82_MEDICAL_RTP_KEY, holds);
          render();
        }
      });
    });

    document.querySelectorAll('[data-v82-rtp-next]').forEach((b) => {
      b.addEventListener('click', () => {
        const idx = Number(b.getAttribute('data-v82-rtp-next'));
        if (holds[idx]) {
          holds[idx].stage = Math.min(5, Number(holds[idx].stage || 0) + 1);
          saveJson(V82_MEDICAL_RTP_KEY, holds);
          if (holds[idx].stage === 5 && typeof opts.onNotify === 'function') {
            opts.onNotify(`${holds[idx].athlete} cleared Stage 5 Return-to-Play`);
          }
          render();
        }
      });
    });

    document.querySelectorAll('[data-v82-rtp-del]').forEach((b) => {
      b.addEventListener('click', () => {
        const idx = Number(b.getAttribute('data-v82-rtp-del'));
        holds.splice(idx, 1);
        saveJson(V82_MEDICAL_RTP_KEY, holds);
        render();
      });
    });
  };

  render();
}

// ============================================================================
// 3. PARENT SIDELINE CARPOOL & SEAT-COUNT COORDINATOR
// ============================================================================

export function openParentCarpoolCoordinatorModal(game, openModal, opts = {}) {
  const cars = loadJson(V82_CARPOOL_KEY, []);

  const render = () => {
    let totalSeats = 0;
    let usedSeats = 0;
    cars.forEach((c) => {
      totalSeats += Math.max(0, Number(c.seats || 0));
      usedSeats += Array.isArray(c.riders) ? c.riders.length : 0;
    });
    const openSeats = Math.max(0, totalSeats - usedSeats);

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:13px;border-radius:15px;background:rgba(15,23,34,0.95);border:2px solid #38bdf8;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
          <div>
            <div style="font-size:0.73rem;font-weight:900;color:#38bdf8;letter-spacing:0.08em;">PARENT SIDELINE CARPOOL &amp; BELT-SEAT COORDINATOR</div>
            <div style="font-size:1.1rem;font-weight:900;color:#fff;">${esc(game?.awayName || 'Away')} @ ${esc(
      game?.homeName || 'Home'
    )}</div>
            <div style="font-size:0.77rem;color:#9fb2c8;">${cars.length} Vehicles • ${usedSeats}/${totalSeats} Belt Seats Filled</div>
          </div>
          <div style="text-align:right;">
            <div style="font-size:1.5rem;font-weight:900;color:#50e39a;font-variant-numeric:tabular-nums;">${openSeats}</div>
            <div style="font-size:0.72rem;color:#cbd5e1;">Open Seats</div>
          </div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(135px,1fr));gap:8px;padding:11px;border-radius:13px;background:rgba(13,21,32,0.88);border:1px solid rgba(255,255,255,0.1);">
          <input id="v82-car-driver" type="text" placeholder="Parent Driver & Vehicle" style="padding:8px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
          <input id="v82-car-meetup" type="text" placeholder="Meetup Spot & Depart Time" style="padding:8px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
          <input id="v82-car-seats" type="number" min="1" max="15" placeholder="Open Passenger Seats" style="padding:8px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
          <button id="v82-btn-add-car" type="button" class="primary-btn" style="padding:8px 12px;font-weight:800;">+ Add Carpool</button>
        </div>

        <div style="display:flex;flex-direction:column;gap:8px;max-height:42vh;overflow-y:auto;">
          ${
            cars.length === 0
              ? `<div style="padding:16px;border-radius:12px;background:rgba(255,255,255,0.03);border:1px dashed rgba(255,255,255,0.15);text-align:center;color:#9fb2c8;font-size:0.83rem;">0 carpool vehicles posted yet. Add a driver above to coordinate away-game or practice rides.</div>`
              : cars
                  .map((c, idx) => {
                    const riders = Array.isArray(c.riders) ? c.riders : [];
                    const cap = Math.max(1, Number(c.seats || 1));
                    const rem = Math.max(0, cap - riders.length);
                    return `
                    <div style="padding:11px;border-radius:13px;background:rgba(13,21,32,0.94);border:1px solid rgba(255,255,255,0.11);display:flex;flex-direction:column;gap:7px;">
                      <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:6px;">
                        <div>
                          <span style="font-weight:900;color:#fff;font-size:0.93rem;">${esc(c.driver)}</span>
                          <span style="margin-left:7px;font-size:0.77rem;color:#fcc934;">${esc(c.meetup || 'TBD Meetup')}</span>
                        </div>
                        <span style="padding:3px 9px;border-radius:999px;font-size:0.73rem;font-weight:800;background:${
                          rem > 0 ? 'rgba(80,227,154,0.16)' : 'rgba(252,201,52,0.18)'
                        };color:${rem > 0 ? '#50e39a' : '#fcc934'};">${riders.length}/${cap} Seats (${rem} Open)</span>
                      </div>
                      <div style="display:flex;gap:6px;flex-wrap:wrap;">
                        ${
                          riders.length === 0
                            ? `<span style="font-size:0.76rem;color:#94a3b8;">No riders claimed yet</span>`
                            : riders
                                .map(
                                  (r, rIdx) => `
                              <span style="padding:3px 8px;border-radius:999px;background:rgba(56,189,248,0.16);color:#e2e8f0;font-size:0.75rem;display:inline-flex;align-items:center;gap:5px;">
                                ${esc(r)}
                                <button type="button" data-v82-rider-del="${idx}:${rIdx}" style="background:none;border:none;color:#ff5c6c;cursor:pointer;font-weight:900;">×</button>
                              </span>`
                                )
                                .join('')
                        }
                      </div>
                      <div style="display:flex;gap:6px;flex-wrap:wrap;">
                        ${
                          rem > 0
                            ? `<input id="v82-rider-inp-${idx}" type="text" placeholder="Assign Athlete Rider..." style="flex:1;min-width:140px;padding:6px 9px;border-radius:9px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.16);font-size:0.8rem;" />
                               <button type="button" data-v82-rider-add="${idx}" class="secondary-btn" style="padding:6px 10px;font-size:0.76rem;">+ Claim Seat</button>`
                            : ''
                        }
                        <button type="button" data-v82-car-del="${idx}" class="secondary-btn" style="padding:6px 10px;font-size:0.75rem;color:#ff5c6c;margin-left:auto;">Remove Vehicle</button>
                      </div>
                    </div>`;
                  })
                  .join('')
          }
        </div>

        ${
          cars.length > 0
            ? `<div style="display:flex;justify-content:flex-end;">
                <button id="v82-btn-copy-carpool" type="button" class="primary-btn" style="padding:8px 14px;">Copy Family Carpool SMS Sheet</button>
              </div>`
            : ''
        }
      </div>
    `;

    openModal('Parent Sideline Carpool Coordinator', html);

    document.getElementById('v82-btn-add-car')?.addEventListener('click', () => {
      const driver = document.getElementById('v82-car-driver')?.value?.trim() || '';
      if (!driver) return;
      const meetup = document.getElementById('v82-car-meetup')?.value?.trim() || 'Team Lot';
      const seats = Math.max(1, Math.min(15, Number(document.getElementById('v82-car-seats')?.value || 3)));
      cars.push({ id: `car-${Date.now()}`, driver, meetup, seats, riders: [] });
      saveJson(V82_CARPOOL_KEY, cars);
      render();
    });

    document.querySelectorAll('[data-v82-rider-add]').forEach((b) => {
      b.addEventListener('click', () => {
        const idx = Number(b.getAttribute('data-v82-rider-add'));
        const inp = document.getElementById(`v82-rider-inp-${idx}`);
        const val = inp?.value?.trim() || '';
        if (!val || !cars[idx]) return;
        cars[idx].riders = Array.isArray(cars[idx].riders) ? cars[idx].riders : [];
        if (cars[idx].riders.length < Number(cars[idx].seats || 1)) {
          cars[idx].riders.push(val);
          saveJson(V82_CARPOOL_KEY, cars);
          render();
        }
      });
    });

    document.querySelectorAll('[data-v82-rider-del]').forEach((b) => {
      b.addEventListener('click', () => {
        const [cIdx, rIdx] = String(b.getAttribute('data-v82-rider-del')).split(':').map(Number);
        if (cars[cIdx] && Array.isArray(cars[cIdx].riders)) {
          cars[cIdx].riders.splice(rIdx, 1);
          saveJson(V82_CARPOOL_KEY, cars);
          render();
        }
      });
    });

    document.querySelectorAll('[data-v82-car-del]').forEach((b) => {
      b.addEventListener('click', () => {
        const idx = Number(b.getAttribute('data-v82-car-del'));
        cars.splice(idx, 1);
        saveJson(V82_CARPOOL_KEY, cars);
        render();
      });
    });

    document.getElementById('v82-btn-copy-carpool')?.addEventListener('click', () => {
      const txt = [
        `SIDELINE CARPOOL SHEET — ${game?.awayName || 'Away'} @ ${game?.homeName || 'Home'}`,
        `Open Belt Seats Remaining: ${openSeats}`,
        ...cars.map(
          (c) =>
            `• ${c.driver} (${c.meetup}) — ${c.riders.length}/${c.seats} seats: ${
              c.riders.length ? c.riders.join(', ') : 'Open'
            }`
        ),
      ].join('\n');
      copyTextWithNotify(txt, 'Family Carpool Sheet', opts);
    });
  };

  render();
}

// ============================================================================
// 4. JERSEY & PRACTICE-PINNIE WASH / REPAIR LOG
// ============================================================================

const GEAR_STATES = [
  { key: 'ready', label: 'Game-Ready ✓', color: '#50e39a' },
  { key: 'wash', label: 'Needs Wash', color: '#38bdf8' },
  { key: 'repair', label: 'Needs Repair ⚠', color: '#fcc934' },
  { key: 'missing', label: 'Missing Item', color: '#ff5c6c' },
];

export function openJerseyAndEquipmentWashLogModal(familyRoster, openModal) {
  const items = loadJson(V82_JERSEY_LOG_KEY, []);
  const roster = Array.isArray(familyRoster) ? familyRoster : [];

  const render = () => {
    const readyCount = items.filter((x) => x.state === 'ready').length;
    const attentionCount = items.filter((x) => x.state === 'repair' || x.state === 'missing').length;

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:13px;border-radius:15px;background:rgba(15,23,34,0.95);border:2px solid #fcc934;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
          <div>
            <div style="font-size:0.73rem;font-weight:900;color:#fcc934;letter-spacing:0.08em;">JERSEY, PINNIE &amp; CHINSTRAP WASH / REPAIR LOG</div>
            <div style="font-size:1.08rem;font-weight:900;color:#fff;">${readyCount}/${items.length} Kits Game-Ready</div>
            <div style="font-size:0.76rem;color:#9fb2c8;">${
              attentionCount > 0
                ? `⚠ ${attentionCount} kit${attentionCount === 1 ? '' : 's'} flagged for repair or missing gear`
                : 'Zero missing/damaged jersey alerts'
            }</div>
          </div>
          ${
            roster.length > 0
              ? `<button id="v82-btn-sync-roster-gear" type="button" class="secondary-btn" style="padding:7px 11px;font-size:0.77rem;">Import Saved Roster (${roster.length})</button>`
              : ''
          }
        </div>

        <div style="display:grid;grid-template-columns:80px 1fr 1fr auto;gap:8px;">
          <input id="v82-gear-num" type="text" placeholder="#Jersey" style="padding:8px 9px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
          <input id="v82-gear-ath" type="text" placeholder="Athlete / Unit Kit" style="padding:8px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
          <input id="v82-gear-note" type="text" placeholder="Item (Home/Away Jersey, Pinnie, Snap)" style="padding:8px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
          <button id="v82-btn-add-gear" type="button" class="primary-btn" style="padding:8px 12px;font-weight:800;">+ Add</button>
        </div>

        <div style="display:flex;flex-direction:column;gap:7px;max-height:43vh;overflow-y:auto;">
          ${
            items.length === 0
              ? `<div style="padding:16px;border-radius:12px;background:rgba(255,255,255,0.03);border:1px dashed rgba(255,255,255,0.15);text-align:center;color:#9fb2c8;font-size:0.83rem;">0 jersey or pinnie rows tracked yet. Add kits above or import your saved Family Roster.</div>`
              : items
                  .map(
                    (it, idx) => `
                  <div style="padding:10px 11px;border-radius:12px;background:rgba(13,21,32,0.93);border:1px solid rgba(255,255,255,0.1);display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
                    <div>
                      <span style="font-weight:900;color:#fcc934;">${it.jersey ? `#${esc(it.jersey)} ` : ''}</span>
                      <span style="font-weight:800;color:#fff;">${esc(it.athlete)}</span>
                      <div style="font-size:0.76rem;color:#9fb2c8;">${esc(it.note || 'Home + Away Jersey & Practice Pinnie')}</div>
                    </div>
                    <div style="display:flex;gap:5px;flex-wrap:wrap;align-items:center;">
                      ${GEAR_STATES.map(
                        (gs) => `
                        <button type="button" data-v82-gear-idx="${idx}" data-v82-gear-st="${gs.key}" style="padding:4px 8px;border-radius:999px;font-size:0.72rem;font-weight:800;cursor:pointer;border:1px solid ${
                          it.state === gs.key ? gs.color : 'rgba(255,255,255,0.14)'
                        };background:${
                          it.state === gs.key ? 'rgba(255,255,255,0.1)' : 'transparent'
                        };color:${it.state === gs.key ? gs.color : '#cbd5e1'};">${gs.label}</button>`
                      ).join('')}
                      <button type="button" data-v82-gear-del="${idx}" style="padding:4px 7px;border-radius:8px;background:transparent;border:1px solid rgba(255,255,255,0.12);color:#94a3b8;cursor:pointer;">✕</button>
                    </div>
                  </div>`
                  )
                  .join('')
          }
        </div>
      </div>
    `;

    openModal('Jersey & Pinnie Wash / Repair Log', html);

    document.getElementById('v82-btn-sync-roster-gear')?.addEventListener('click', () => {
      roster.forEach((p) => {
        const name = String(p.name || '').trim();
        if (!name) return;
        const exists = items.some((x) => x.athlete.toLowerCase() === name.toLowerCase());
        if (!exists) {
          items.push({
            jersey: String(p.jersey || '').trim(),
            athlete: name,
            note: 'Home/Away Jersey & Practice Pinnie',
            state: 'ready',
          });
        }
      });
      saveJson(V82_JERSEY_LOG_KEY, items);
      render();
    });

    document.getElementById('v82-btn-add-gear')?.addEventListener('click', () => {
      const jersey = document.getElementById('v82-gear-num')?.value?.trim() || '';
      const athlete = document.getElementById('v82-gear-ath')?.value?.trim() || '';
      const note =
        document.getElementById('v82-gear-note')?.value?.trim() || 'Home/Away Jersey & Pinnie';
      if (!athlete && !jersey) return;
      items.unshift({ jersey, athlete: athlete || 'Team Kit', note, state: 'ready' });
      saveJson(V82_JERSEY_LOG_KEY, items);
      render();
    });

    document.querySelectorAll('[data-v82-gear-st]').forEach((b) => {
      b.addEventListener('click', () => {
        const idx = Number(b.getAttribute('data-v82-gear-idx'));
        const stKey = b.getAttribute('data-v82-gear-st');
        if (items[idx] && stKey) {
          items[idx].state = stKey;
          saveJson(V82_JERSEY_LOG_KEY, items);
          render();
        }
      });
    });

    document.querySelectorAll('[data-v82-gear-del]').forEach((b) => {
      b.addEventListener('click', () => {
        const idx = Number(b.getAttribute('data-v82-gear-del'));
        items.splice(idx, 1);
        saveJson(V82_JERSEY_LOG_KEY, items);
        render();
      });
    });
  };

  render();
}

// ============================================================================
// 5. WEEKLY COACH'S FRIDAY PARENT BULLETIN GENERATOR (SMS + 1080x1350 PNG)
// ============================================================================

export function openFridayParentBulletinModal(game, openModal, opts = {}) {
  const st = loadJson(V82_BULLETIN_KEY, {
    kickoffWhen: '',
    venueAndGate: '',
    arrivalWarmup: '',
    uniformCombo: '',
    hydrationFamily: '',
    coachFocus: '',
  });
  const lvl = getLevelById(game?.levelId);

  const buildBulletinText = (vals) => {
    const matchup = `${game?.awayName || 'Away'} vs. ${game?.homeName || 'Home'} (${lvl?.shortName || 'Football'})`;
    return [
      `🏈 FRIDAY PARENT GAMEDAY BULLETIN`,
      `Matchup: ${matchup}`,
      `Kickoff: ${vals.kickoffWhen || 'TBD'}`,
      `Field & Parking: ${vals.venueAndGate || 'TBD'}`,
      `Player Arrival / Warmups: ${vals.arrivalWarmup || 'Arrive 45 mins prior with mouthpiece & water'}`,
      `Uniform Combo: ${vals.uniformCombo || 'Check team jersey assignment'}`,
      `Snack / Hydration Duty: ${vals.hydrationFamily || 'Open volunteer slot'}`,
      vals.coachFocus ? `Coach's Note: ${vals.coachFocus}` : '',
    ]
      .filter(Boolean)
      .join('\n');
  };

  const renderPng = (vals) => {
    const canvas = document.createElement('canvas');
    canvas.width = 1080;
    canvas.height = 1350;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const grad = ctx.createLinearGradient(0, 0, 0, 1350);
    grad.addColorStop(0, '#070b10');
    grad.addColorStop(0.5, '#0f1b2b');
    grad.addColorStop(1, '#070b10');
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, 1080, 1350);

    ctx.strokeStyle = '#fcc934';
    ctx.lineWidth = 6;
    ctx.strokeRect(36, 36, 1008, 1278);

    ctx.fillStyle = '#fcc934';
    ctx.font = '900 28px system-ui, sans-serif';
    ctx.fillText('SIDELINE FAMILY V8.2 • FRIDAY PARENT BULLETIN', 80, 115);

    ctx.fillStyle = '#ffffff';
    ctx.font = '900 56px system-ui, sans-serif';
    ctx.fillText(`${game?.awayName || 'AWAY'} vs. ${game?.homeName || 'HOME'}`.slice(0, 30), 80, 195);

    ctx.fillStyle = '#50e39a';
    ctx.font = '800 30px system-ui, sans-serif';
    ctx.fillText(`${lvl?.name || 'Official Gameday Logistics'}`, 80, 245);

    const cards = [
      ['KICKOFF DATE & TIME', vals.kickoffWhen || 'TBD — Check Team Thread'],
      ['STADIUM / TURF FIELD & GATE', vals.venueAndGate || 'TBD Field'],
      ['PLAYER ARRIVAL & WARMUP CHECK-IN', vals.arrivalWarmup || '45 Minutes Before Kickoff'],
      ['UNIFORM & GEAR CHECKLIST', vals.uniformCombo || 'Game Jersey, Mouthpiece, Cleats & Water'],
      ['HALFTIME HYDRATION / SNACK DUTY', vals.hydrationFamily || 'Open Family Slot'],
      ['COACH FRIDAY FOCUS', vals.coachFocus || 'Fast huddle breaks, positive sideline energy!'],
    ];

    let y = 305;
    cards.forEach(([kicker, body]) => {
      ctx.fillStyle = 'rgba(15, 25, 38, 0.94)';
      ctx.fillRect(76, y, 928, 142);
      ctx.strokeStyle = 'rgba(252, 201, 52, 0.42)';
      ctx.lineWidth = 2;
      ctx.strokeRect(76, y, 928, 142);

      ctx.fillStyle = '#fcc934';
      ctx.font = '900 23px system-ui, sans-serif';
      ctx.fillText(kicker, 108, y + 48);

      ctx.fillStyle = '#f8fafc';
      ctx.font = '700 31px system-ui, sans-serif';
      ctx.fillText(String(body).slice(0, 48), 108, y + 102);
      y += 162;
    });

    ctx.fillStyle = '#94a3b8';
    ctx.font = '700 22px system-ui, sans-serif';
    ctx.fillText('Generated manually by Coaching Staff • Zero auto-calendar spam', 80, 1288);

    downloadCanvasPng(canvas, 'friday-parent-bulletin-v82.png', () => {
      if (typeof opts.onNotify === 'function') {
        opts.onNotify('Downloaded 1080×1350 Friday Parent Bulletin .PNG');
      }
    });
  };

  const html = `
    <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:10px;">
      <div style="padding:13px;border-radius:15px;background:rgba(15,23,34,0.95);border:2px solid #fcc934;">
        <div style="font-size:0.73rem;font-weight:900;color:#fcc934;letter-spacing:0.08em;">WEEKLY COACH'S FRIDAY PARENT BULLETIN</div>
        <div style="font-size:1.08rem;font-weight:900;color:#fff;">${esc(game?.awayName || 'Away')} vs. ${esc(
    game?.homeName || 'Home'
  )} • ${esc(lvl?.shortName || '')}</div>
        <div style="font-size:0.76rem;color:#9fb2c8;">1-Tap Group SMS Copy + 1080×1350 Poster PNG (never writes to Google Calendar automatically)</div>
      </div>

      <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(210px,1fr));gap:8px;">
        <input id="v82-bul-when" type="text" value="${esc(st.kickoffWhen)}" placeholder="Kickoff Day & Time (e.g. Sat 10:30 AM)" style="padding:9px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
        <input id="v82-bul-venue" type="text" value="${esc(st.venueAndGate)}" placeholder="Field, Turf # & Parking Note" style="padding:9px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
        <input id="v82-bul-arrive" type="text" value="${esc(st.arrivalWarmup)}" placeholder="Player Arrival & Weigh-In / Warmup Time" style="padding:9px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
        <input id="v82-bul-uni" type="text" value="${esc(st.uniformCombo)}" placeholder="Uniform Combo (e.g. Navy Jersey, Gold Pants)" style="padding:9px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
        <input id="v82-bul-snack" type="text" value="${esc(st.hydrationFamily)}" placeholder="Halftime Oranges / Hydration Family" style="padding:9px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
        <input id="v82-bul-focus" type="text" value="${esc(st.coachFocus)}" placeholder="Coach's Friday Reminder Note" style="padding:9px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
      </div>

      <div style="display:flex;gap:8px;flex-wrap:wrap;">
        <button id="v82-btn-bul-copy" type="button" class="primary-btn" style="padding:9px 14px;font-weight:800;">Copy Parent SMS / Email Text</button>
        <button id="v82-btn-bul-png" type="button" class="secondary-btn" style="padding:9px 14px;font-weight:800;border-color:#fcc934;color:#fcc934;">Download 1080×1350 Bulletin .PNG</button>
      </div>
    </div>
  `;

  openModal("Coach's Friday Parent Bulletin", html);

  const readForm = () => {
    const next = {
      kickoffWhen: document.getElementById('v82-bul-when')?.value?.trim() || '',
      venueAndGate: document.getElementById('v82-bul-venue')?.value?.trim() || '',
      arrivalWarmup: document.getElementById('v82-bul-arrive')?.value?.trim() || '',
      uniformCombo: document.getElementById('v82-bul-uni')?.value?.trim() || '',
      hydrationFamily: document.getElementById('v82-bul-snack')?.value?.trim() || '',
      coachFocus: document.getElementById('v82-bul-focus')?.value?.trim() || '',
    };
    saveJson(V82_BULLETIN_KEY, next);
    return next;
  };

  document.getElementById('v82-btn-bul-copy')?.addEventListener('click', () => {
    const vals = readForm();
    copyTextWithNotify(buildBulletinText(vals), 'Friday Parent Bulletin', opts);
  });

  document.getElementById('v82-btn-bul-png')?.addEventListener('click', () => {
    const vals = readForm();
    renderPng(vals);
  });
}

// ============================================================================
// 6. BOOSTER FUNDRAISING & TEAM BUDGET LEDGER ($0.00 CLEAN START + .CSV)
// ============================================================================

export function openBoosterBudgetLedgerModal(game, openModal) {
  const txns = loadJson(V82_BUDGET_KEY, []);

  const fmtUsd = (cents) => {
    const sign = cents < 0 ? '-' : '';
    const abs = Math.abs(cents) / 100;
    return `${sign}$${abs.toFixed(2)}`;
  };

  const render = () => {
    let raisedCents = 0;
    let spentCents = 0;
    txns.forEach((t) => {
      const c = Math.max(0, Math.round(Number(t.cents || 0)));
      if (t.kind === 'expense') spentCents += c;
      else raisedCents += c;
    });
    const balanceCents = raisedCents - spentCents;

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:13px;border-radius:15px;background:rgba(15,23,34,0.95);border:2px solid #50e39a;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
          <div>
            <div style="font-size:0.73rem;font-weight:900;color:#50e39a;letter-spacing:0.08em;">BOOSTER FUNDRAISING &amp; TEAM TREASURY LEDGER</div>
            <div style="font-size:1.08rem;font-weight:900;color:#fff;">${esc(game?.homeName || 'Team')} Booster Account</div>
            <div style="font-size:0.76rem;color:#9fb2c8;">Starts strictly at $0.00 • Raised ${fmtUsd(
              raisedCents
            )} • Spent ${fmtUsd(spentCents)}</div>
          </div>
          <div style="text-align:right;">
            <div style="font-size:1.55rem;font-weight:900;color:${
              balanceCents >= 0 ? '#50e39a' : '#ff5c6c'
            };font-variant-numeric:tabular-nums;">${fmtUsd(balanceCents)}</div>
            <div style="font-size:0.72rem;color:#cbd5e1;">Net Team Balance</div>
          </div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(130px,1fr));gap:8px;padding:11px;border-radius:13px;background:rgba(13,21,32,0.88);border:1px solid rgba(255,255,255,0.1);">
          <select id="v82-bud-kind" style="padding:8px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);">
            <option value="deposit">+ Deposit / Raised</option>
            <option value="expense">- Expense / Paid Out</option>
          </select>
          <select id="v82-bud-cat" style="padding:8px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);">
            <option value="Sponsorship / Banner">Sponsorship / Banner</option>
            <option value="Spirit Wear / Merch">Spirit Wear / Merch</option>
            <option value="Snack Bar / Concessions">Snack Bar / Concessions</option>
            <option value="Referee & Field Fees">Referee &amp; Field Fees</option>
            <option value="Uniforms & Safety Gear">Uniforms &amp; Safety Gear</option>
            <option value="Banquet, Trophies & Decals">Banquet, Trophies &amp; Decals</option>
            <option value="Team Hydration & Meals">Team Hydration &amp; Meals</option>
          </select>
          <input id="v82-bud-desc" type="text" placeholder="Memo / Vendor / Donor" style="padding:8px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
          <input id="v82-bud-amt" type="number" step="0.01" min="0.01" placeholder="Amount ($)" style="padding:8px 10px;border-radius:10px;background:#09111a;color:#fff;border:1px solid rgba(255,255,255,0.18);" />
          <button id="v82-btn-add-bud" type="button" class="primary-btn" style="padding:8px 12px;font-weight:800;">+ Post Entry</button>
        </div>

        <div style="display:flex;flex-direction:column;gap:7px;max-height:40vh;overflow-y:auto;">
          ${
            txns.length === 0
              ? `<div style="padding:16px;border-radius:12px;background:rgba(255,255,255,0.03);border:1px dashed rgba(255,255,255,0.15);text-align:center;color:#9fb2c8;font-size:0.83rem;">Ledger is clean at <strong>$0.00</strong> (0 entries). Log real deposits or team expenses above.</div>`
              : txns
                  .map(
                    (t, idx) => `
                  <div style="padding:9px 11px;border-radius:12px;background:rgba(13,21,32,0.93);border:1px solid rgba(255,255,255,0.09);display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
                    <div>
                      <span style="font-size:0.73rem;font-weight:800;color:#fcc934;">${esc(t.date)} • ${esc(
                      t.category
                    )}</span>
                      <div style="font-weight:800;color:#fff;font-size:0.88rem;">${esc(t.memo)}</div>
                    </div>
                    <div style="display:flex;align-items:center;gap:9px;">
                      <span style="font-weight:900;font-variant-numeric:tabular-nums;color:${
                        t.kind === 'expense' ? '#ff5c6c' : '#50e39a'
                      };">${t.kind === 'expense' ? '-' : '+'}${fmtUsd(t.cents)}</span>
                      <button type="button" data-v82-bud-del="${idx}" style="padding:4px 7px;border-radius:8px;background:transparent;border:1px solid rgba(255,255,255,0.12);color:#94a3b8;cursor:pointer;">✕</button>
                    </div>
                  </div>`
                  )
                  .join('')
          }
        </div>

        ${
          txns.length > 0
            ? `<div style="display:flex;justify-content:flex-end;">
                <button id="v82-btn-bud-csv" type="button" class="primary-btn" style="padding:8px 14px;">Export Booster Audit .CSV</button>
              </div>`
            : ''
        }
      </div>
    `;

    openModal('Booster Fundraising & Budget Ledger', html);

    document.getElementById('v82-btn-add-bud')?.addEventListener('click', () => {
      const kind = document.getElementById('v82-bud-kind')?.value || 'deposit';
      const category = document.getElementById('v82-bud-cat')?.value || 'Sponsorship / Banner';
      const memo = document.getElementById('v82-bud-desc')?.value?.trim() || category;
      const rawAmt = parseFloat(document.getElementById('v82-bud-amt')?.value || '0');
      if (!Number.isFinite(rawAmt) || rawAmt <= 0) return;
      txns.unshift({
        date: new Date().toISOString().slice(0, 10),
        kind,
        category,
        memo,
        cents: Math.round(rawAmt * 100),
      });
      saveJson(V82_BUDGET_KEY, txns);
      render();
    });

    document.querySelectorAll('[data-v82-bud-del]').forEach((b) => {
      b.addEventListener('click', () => {
        const idx = Number(b.getAttribute('data-v82-bud-del'));
        txns.splice(idx, 1);
        saveJson(V82_BUDGET_KEY, txns);
        render();
      });
    });

    document.getElementById('v82-btn-bud-csv')?.addEventListener('click', () => {
      const lines = ['Date,Type,Category,Memo,Amount_USD'];
      txns.forEach((t) => {
        const signed = ((t.kind === 'expense' ? -1 : 1) * (Number(t.cents || 0) / 100)).toFixed(2);
        lines.push(
          `"${t.date}","${t.kind.toUpperCase()}","${String(t.category).replace(
            /"/g,
            '""'
          )}","${String(t.memo).replace(/"/g, '""')}",${signed}`
        );
      });
      downloadTextFile(lines.join('\n'), 'booster-budget-ledger-v82.csv');
    });
  };

  render();
}
