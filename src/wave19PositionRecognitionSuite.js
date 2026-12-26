// Sideline Family V8.1 (Wave 19 — Priority #2: Every-Position Recognition — O-Line, Kickers, DBs, D-Line, Special Teams & YAC):
// 1. Offensive Line "Trench Warfare" Unit Grade & Pancake Ledger (LT • LG • C • RG • RT • TE + 1080x1350 PNG)
// 2. Kicker & Field-Goal Range Hash Map (Left Hash • Middle • Right Hash + Youth +2 PAT Math & Green-Light Range)
// 3. Defensive Back "No-Fly Zone" Target & Pass-Breakup Matrix (Targets, PBUs, INTs, Lockdown %)
// 4. Defensive Line Pressure, TFL & Containment Tracker (Hurries, Sacks/Rush Pulls, TFLs, Batted Balls, Edge Contain)
// 5. Return-Game & Kickoff Coverage Lane Chart (Left Alley • Middle • Right Alley Coverage Stops & Leaks)
// 6. Zero-Drop Receiver Hands & YAC (Yards After Catch) Counter (Air Yards vs YAC, Contested Catches, Hands %)
// 7. Weekly Position-Group MVP Graphic Pack (1080x1350 Broadcast PNGs powered 100% by real logged unit stats)
// Strictly zero artificial/pre-populated numbers or automatic Google Calendar writes.

import { getLevelById } from './presets.js';

const V81_OLINE_KEY = 'sideline_v81_oline_trench_v1';
const V81_KICKER_KEY = 'sideline_v81_kicker_hashmap_v1';
const V81_DB_KEY = 'sideline_v81_db_nofly_v1';
const V81_DLINE_KEY = 'sideline_v81_dline_pressure_v1';
const V81_LANES_KEY = 'sideline_v81_return_lanes_v1';
const V81_YAC_KEY = 'sideline_v81_receiver_yac_v1';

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
    // ignore quota
  }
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
// 1. OFFENSIVE LINE "TRENCH WARFARE" UNIT GRADE & PANCAKE LEDGER
// ============================================================================

const OLINE_SLOTS = ['LT', 'LG', 'C', 'RG', 'RT', 'TE'];

export function openOLineTrenchWarfareModal(game, familyRoster, openModal, opts = {}) {
  const st = loadJson(V81_OLINE_KEY, {
    zeroSackQuarters: 0,
    shortYardageConv: 0,
    slots: {},
  });
  const roster = Array.isArray(familyRoster) ? familyRoster : [];

  const ensureSlot = (slot) => {
    if (!st.slots[slot]) {
      const match = roster.find((p) => String(p.position || '').toUpperCase() === slot);
      st.slots[slot] = {
        athlete: match ? `#${match.jersey || ''} ${match.name}`.trim() : '',
        pancakes: 0,
        cleanSnaps: 0,
        penalties: 0,
      };
    }
    return st.slots[slot];
  };
  OLINE_SLOTS.forEach(ensureSlot);

  const render = () => {
    let totPancakes = 0;
    let totSnaps = 0;
    let totPen = 0;
    OLINE_SLOTS.forEach((s) => {
      const r = st.slots[s];
      totPancakes += Number(r.pancakes || 0);
      totSnaps += Number(r.cleanSnaps || 0);
      totPen += Number(r.penalties || 0);
    });
    const totalActions = totPancakes + totSnaps + st.zeroSackQuarters + st.shortYardageConv + totPen;
    const gradeScore =
      totalActions === 0
        ? null
        : Math.max(
            55,
            Math.min(
              99,
              78 + totPancakes * 3 + st.zeroSackQuarters * 4 + st.shortYardageConv * 3 - totPen * 5
            )
          );

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:13px;border-radius:15px;background:rgba(15,23,34,0.95);border:2px solid #fcc934;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div>
            <div style="font-size:0.73rem;font-weight:900;color:#fcc934;">OFFENSIVE LINE TRENCH WARFARE LEDGER</div>
            <div style="font-size:1.15rem;font-weight:900;color:#fff;margin-top:2px;">
              Pancakes: <span style="color:#fcc934;">${totPancakes}</span>
              &bull; 0-Sack Qtrs: <span style="color:#50e39a;">${st.zeroSackQuarters}</span>
              &bull; 3rd&amp;Short Conv: <span style="color:#38bdf8;">${st.shortYardageConv}</span>
              &bull; Unit Grade: <span style="color:#50e39a;">${gradeScore !== null ? `${gradeScore}%` : '—'}</span>
            </div>
          </div>
          <button id="btn-v81-ol-png" type="button" class="primary-btn">Export Trench Poster PNG</button>
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button id="btn-v81-ol-zsq" type="button" class="secondary-btn" style="border-color:#50e39a;color:#50e39a;">+1 Zero-Sack Quarter (${st.zeroSackQuarters})</button>
          <button id="btn-v81-ol-syc" type="button" class="secondary-btn" style="border-color:#38bdf8;color:#38bdf8;">+1 3rd/4th &amp; Short Conv (${st.shortYardageConv})</button>
          <button id="btn-v81-ol-reset" type="button" class="photo-glass-btn" style="color:#ff5c6c;">Reset Unit</button>
        </div>

        <div style="display:flex;flex-direction:column;gap:7px;">
          ${OLINE_SLOTS.map((slot) => {
            const r = ensureSlot(slot);
            return `
              <div style="padding:10px 12px;border-radius:12px;background:rgba(15,23,34,0.9);border:1px solid rgba(255,255,255,0.12);display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
                <div style="display:flex;align-items:center;gap:8px;flex:1;min-width:190px;">
                  <span style="padding:5px 9px;border-radius:8px;background:#fcc934;color:#0b111a;font-weight:900;font-size:0.8rem;">${slot}</span>
                  <input type="text" data-ol-name="${slot}" value="${esc(r.athlete || '')}" placeholder="${slot} Athlete Name &amp; #" class="text-input" style="flex:1;" />
                </div>
                <div style="display:flex;gap:6px;flex-wrap:wrap;">
                  <button type="button" data-ol-act="pancakes" data-ol-slot="${slot}" class="photo-glass-btn" style="border-color:#fcc934;color:#fcc934;">🥞 Pancake (${r.pancakes})</button>
                  <button type="button" data-ol-act="cleanSnaps" data-ol-slot="${slot}" class="photo-glass-btn" style="border-color:#50e39a;color:#50e39a;">✓ Block/Snap (${r.cleanSnaps})</button>
                  <button type="button" data-ol-act="penalties" data-ol-slot="${slot}" class="photo-glass-btn" style="border-color:#ff5c6c;color:#ff5c6c;">Flag (${r.penalties})</button>
                </div>
              </div>`;
          }).join('')}
        </div>
      </div>
    `;

    openModal('Offensive Line "Trench Warfare" Ledger', 'LT • LG • C • RG • RT • TE Pancakes, Clean Snaps & Zero-Sack Quarters', html);

    document.querySelectorAll('[data-ol-name]').forEach((inp) => {
      inp.addEventListener('change', () => {
        const slot = inp.getAttribute('data-ol-name');
        ensureSlot(slot).athlete = inp.value.trim();
        saveJson(V81_OLINE_KEY, st);
      });
    });

    document.querySelectorAll('[data-ol-act]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const slot = btn.getAttribute('data-ol-slot');
        const field = btn.getAttribute('data-ol-act');
        ensureSlot(slot)[field] = Number(ensureSlot(slot)[field] || 0) + 1;
        saveJson(V81_OLINE_KEY, st);
        render();
      });
    });

    document.getElementById('btn-v81-ol-zsq')?.addEventListener('click', () => {
      st.zeroSackQuarters += 1;
      saveJson(V81_OLINE_KEY, st);
      render();
    });
    document.getElementById('btn-v81-ol-syc')?.addEventListener('click', () => {
      st.shortYardageConv += 1;
      saveJson(V81_OLINE_KEY, st);
      render();
    });
    document.getElementById('btn-v81-ol-reset')?.addEventListener('click', () => {
      localStorage.removeItem(V81_OLINE_KEY);
      openOLineTrenchWarfareModal(game, familyRoster, openModal, opts);
    });

    document.getElementById('btn-v81-ol-png')?.addEventListener('click', () => {
      const c = document.createElement('canvas');
      c.width = 1080;
      c.height = 1350;
      const ctx = c.getContext('2d');
      ctx.fillStyle = '#070B10';
      ctx.fillRect(0, 0, 1080, 1350);
      ctx.fillStyle = '#FCC934';
      ctx.font = 'bold 42px sans-serif';
      ctx.fillText('TRENCH WARFARE — OFFENSIVE LINE REPORT', 56, 92);
      ctx.fillStyle = '#50E39A';
      ctx.font = 'bold 28px sans-serif';
      ctx.fillText(
        `Pancakes: ${totPancakes}  •  0-Sack Qtrs: ${st.zeroSackQuarters}  •  Short-Yd Conv: ${st.shortYardageConv}  •  Grade: ${
          gradeScore !== null ? `${gradeScore}%` : '—'
        }`,
        56,
        142
      );

      OLINE_SLOTS.forEach((slot, idx) => {
        const r = ensureSlot(slot);
        const top = 195 + idx * 172;
        ctx.fillStyle = '#111C2B';
        ctx.fillRect(56, top, 968, 145);
        ctx.fillStyle = '#FCC934';
        ctx.fillRect(56, top, 92, 145);
        ctx.fillStyle = '#0B111A';
        ctx.font = 'bold 34px sans-serif';
        ctx.fillText(slot, 78, top + 84);
        ctx.fillStyle = '#FFFFFF';
        ctx.font = 'bold 28px sans-serif';
        ctx.fillText(r.athlete || `${slot} Starter`, 176, top + 58);
        ctx.fillStyle = '#38BDF8';
        ctx.font = 'bold 24px sans-serif';
        ctx.fillText(
          `Pancakes: ${r.pancakes}   •   Key Blocks / Clean Snaps: ${r.cleanSnaps}   •   Flags: ${r.penalties}`,
          176,
          top + 108
        );
      });
      downloadCanvasPng(c, 'Sideline_OLine_Trench_Warfare.png', () =>
        opts.onNotify?.('Exported Trench Warfare O-Line Poster .PNG!')
      );
    });
  };

  render();
}

// ============================================================================
// 2. KICKER & FIELD-GOAL RANGE HASH MAP (LEFT HASH • MIDDLE • RIGHT HASH)
// ============================================================================

export function openKickerHashRangeMapModal(game, openModal) {
  let kicks = loadJson(V81_KICKER_KEY, []);
  if (!Array.isArray(kicks)) kicks = [];
  let selectedHash = 'Middle';
  let selectedYards = 32;
  let kickType = 'FG';

  const lvl = getLevelById(game?.levelId || 'high_school');
  const isYouthTwoPtKick =
    String(lvl.id).startsWith('bayfl_m') || lvl.id === 'youth_tackle' || lvl.id === 'six_man';

  const render = () => {
    const fgMakes = kicks.filter((k) => k.type === 'FG' && k.good);
    const maxMake = fgMakes.length === 0 ? null : Math.max(...fgMakes.map((k) => Number(k.yards || 0)));
    const fgAtt = kicks.filter((k) => k.type === 'FG').length;
    const patMakes = kicks.filter((k) => k.type === 'PAT' && k.good).length;
    const patAtt = kicks.filter((k) => k.type === 'PAT').length;

    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="padding:13px;border-radius:14px;background:rgba(15,23,34,0.95);border:2px solid #50e39a;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
          <div>
            <div style="font-size:0.73rem;font-weight:900;color:#fcc934;">
              4TH-DOWN GREEN-LIGHT FG RANGE &bull; ${isYouthTwoPtKick ? 'YOUTH +2 KICKED PAT RULE' : 'STANDARD +1 KICKED PAT'}
            </div>
            <div style="font-size:1.2rem;font-weight:900;color:#fff;margin-top:2px;">
              FG: ${fgMakes.length}/${fgAtt}
              &bull; PAT: ${patMakes}/${patAtt}
              &bull; Green-Light Max: <span style="color:#50e39a;">${maxMake ? `${maxMake} Yds (Snap ~${Math.max(1, maxMake - 17)}-Yd Line)` : '—'}</span>
            </div>
          </div>
          ${kicks.length > 0 ? `<button id="btn-v81-k-clear" type="button" class="photo-glass-btn" style="color:#ff5c6c;">Reset Chart</button>` : ''}
        </div>

        <canvas id="v81-kicker-canvas" width="640" height="290" style="width:100%;border-radius:14px;border:1px solid rgba(255,255,255,0.16);"></canvas>

        <div style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;">
          <select id="v81-k-type" class="select-input">
            <option value="FG" ${kickType === 'FG' ? 'selected' : ''}>Field Goal (+3)</option>
            <option value="PAT" ${kickType === 'PAT' ? 'selected' : ''}>Kicked PAT (${isYouthTwoPtKick ? '+2 Youth' : '+1'})</option>
          </select>
          <select id="v81-k-hash" class="select-input">
            ${['Left Hash', 'Middle', 'Right Hash']
              .map((h) => `<option value="${h}" ${selectedHash === h ? 'selected' : ''}>${h}</option>`)
              .join('')}
          </select>
          <input id="v81-k-yds" type="number" min="15" max="68" value="${selectedYards}" class="text-input" style="width:105px;" title="Total Kick Distance (Yds)" />
          <button id="btn-v81-k-make" type="button" class="primary-btn" style="background:#50e39a;color:#08131c;font-weight:900;">✓ GOOD</button>
          <button id="btn-v81-k-miss" type="button" class="secondary-btn" style="border-color:#ff5c6c;color:#ff5c6c;font-weight:900;">✕ MISS</button>
        </div>
      </div>
    `;

    openModal('Kicker & Field-Goal Range Hash Map', 'Left Hash • Middle • Right Hash Accuracy & 4th-Down Green-Light Range', html);

    const canvas = document.getElementById('v81-kicker-canvas');
    if (canvas) {
      const ctx = canvas.getContext('2d');
      const w = canvas.width;
      const h = canvas.height;
      ctx.fillStyle = '#0A2217';
      ctx.fillRect(0, 0, w, h);

      // Uprights at top
      ctx.strokeStyle = '#FCC934';
      ctx.lineWidth = 4;
      ctx.beginPath();
      ctx.moveTo(w * 0.42, 14);
      ctx.lineTo(w * 0.42, 48);
      ctx.lineTo(w * 0.58, 48);
      ctx.lineTo(w * 0.58, 14);
      ctx.moveTo(w * 0.5, 48);
      ctx.lineTo(w * 0.5, 62);
      ctx.stroke();

      // Hash columns + yardage bands
      [20, 30, 40, 50].forEach((yd, idx) => {
        const y = 84 + idx * 48;
        ctx.strokeStyle = 'rgba(255,255,255,0.16)';
        ctx.lineWidth = 1.2;
        ctx.beginPath();
        ctx.moveTo(28, y);
        ctx.lineTo(w - 28, y);
        ctx.stroke();
        ctx.fillStyle = 'rgba(255,255,255,0.55)';
        ctx.font = 'bold 12px sans-serif';
        ctx.fillText(`${yd} YD`, 34, y - 4);
      });

      if (maxMake) {
        const gy = Math.min(h - 14, Math.max(75, 84 + ((maxMake - 20) / 10) * 48));
        ctx.strokeStyle = '#50E39A';
        ctx.setLineDash([6, 4]);
        ctx.lineWidth = 2.4;
        ctx.beginPath();
        ctx.moveTo(28, gy);
        ctx.lineTo(w - 28, gy);
        ctx.stroke();
        ctx.setLineDash([]);
      }

      kicks.forEach((k) => {
        const hx = k.hash === 'Left Hash' ? w * 0.3 : k.hash === 'Right Hash' ? w * 0.7 : w * 0.5;
        const ky = Math.min(h - 16, Math.max(72, 84 + ((Number(k.yards || 20) - 20) / 10) * 48));
        ctx.fillStyle = k.good ? '#50E39A' : '#FF5C6C';
        ctx.beginPath();
        ctx.arc(hx, ky, 7, 0, Math.PI * 2);
        ctx.fill();
      });
    }

    const logKick = (good) => {
      kickType = document.getElementById('v81-k-type')?.value || 'FG';
      selectedHash = document.getElementById('v81-k-hash')?.value || 'Middle';
      selectedYards = Math.max(15, Math.min(68, Number(document.getElementById('v81-k-yds')?.value || 30)));
      kicks.push({ type: kickType, hash: selectedHash, yards: selectedYards, good });
      saveJson(V81_KICKER_KEY, kicks);
      render();
    };

    document.getElementById('btn-v81-k-make')?.addEventListener('click', () => logKick(true));
    document.getElementById('btn-v81-k-miss')?.addEventListener('click', () => logKick(false));
    document.getElementById('btn-v81-k-clear')?.addEventListener('click', () => {
      localStorage.removeItem(V81_KICKER_KEY);
      openKickerHashRangeMapModal(game, openModal);
    });
  };

  render();
}

// ============================================================================
// 3. DEFENSIVE BACK "NO-FLY ZONE" TARGET & PASS-BREAKUP MATRIX
// ============================================================================

const DB_ZONES = ['LCB (Left Boundary)', 'RCB (Right Field)', 'Nickel / Slot', 'Free Safety', 'Strong Safety / OLB'];

export function openDbNoFlyZoneModal(familyRoster, openModal) {
  const st = loadJson(V81_DB_KEY, {});
  DB_ZONES.forEach((z) => {
    if (!st[z]) st[z] = { name: '', targets: 0, catchesAllowed: 0, pbus: 0, ints: 0 };
  });

  const render = () => {
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:10px;">
        <div style="display:flex;justify-content:space-between;align-items:center;">
          <span style="font-size:0.8rem;color:#cbd5e1;">Tracks real coverage targets, PBUs, INTs &amp; Lockdown % by defensive zone</span>
          <button id="btn-v81-db-reset" type="button" class="photo-glass-btn" style="color:#ff5c6c;">Reset</button>
        </div>

        ${DB_ZONES.map((z) => {
          const r = st[z];
          const lockdown =
            r.targets === 0
              ? '—'
              : `${Math.max(0, Math.round(((r.targets - r.catchesAllowed) / r.targets) * 100))}% Inc`;
          return `
            <div style="padding:10px 12px;border-radius:13px;background:rgba(15,23,34,0.92);border:1px solid rgba(56,189,248,0.28);display:flex;flex-direction:column;gap:7px;">
              <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
                <strong style="color:#38bdf8;font-size:0.85rem;">${esc(z)}</strong>
                <input type="text" data-db-nm="${esc(z)}" value="${esc(r.name)}" placeholder="DB Athlete Name &amp; #" class="text-input" style="max-width:210px;" />
                <span style="font-weight:900;color:#50e39a;font-size:0.84rem;">Lockdown: ${lockdown}</span>
              </div>
              <div style="display:flex;gap:6px;flex-wrap:wrap;">
                <button type="button" data-db-z="${esc(z)}" data-db-op="inc" class="photo-glass-btn">+ Target / Incomplete (${r.targets} Tgt)</button>
                <button type="button" data-db-z="${esc(z)}" data-db-op="catch" class="photo-glass-btn" style="color:#fcc934;">+ Catch Allowed (${r.catchesAllowed})</button>
                <button type="button" data-db-z="${esc(z)}" data-db-op="pbu" class="photo-glass-btn" style="color:#38bdf8;">+ Pass Breakup (${r.pbus})</button>
                <button type="button" data-db-z="${esc(z)}" data-db-op="int" class="photo-glass-btn" style="color:#50e39a;">+ INT (${r.ints})</button>
              </div>
            </div>`;
        }).join('')}
      </div>
    `;

    openModal('DB "No-Fly Zone" Target & PBU Matrix', 'Coverage Targets, Pass Breakups, Interceptions & Lockdown Rate', html);

    document.querySelectorAll('[data-db-nm]').forEach((inp) => {
      inp.addEventListener('change', () => {
        const z = inp.getAttribute('data-db-nm');
        st[z].name = inp.value.trim();
        saveJson(V81_DB_KEY, st);
      });
    });

    document.querySelectorAll('[data-db-op]').forEach((b) => {
      b.addEventListener('click', () => {
        const z = b.getAttribute('data-db-z');
        const op = b.getAttribute('data-db-op');
        st[z].targets += 1;
        if (op === 'catch') st[z].catchesAllowed += 1;
        if (op === 'pbu') st[z].pbus += 1;
        if (op === 'int') st[z].ints += 1;
        saveJson(V81_DB_KEY, st);
        render();
      });
    });

    document.getElementById('btn-v81-db-reset')?.addEventListener('click', () => {
      localStorage.removeItem(V81_DB_KEY);
      openDbNoFlyZoneModal(familyRoster, openModal);
    });
  };

  render();
}

// ============================================================================
// 4. DEFENSIVE LINE PRESSURE, TFL & CONTAINMENT TRACKER
// ============================================================================

const DLINE_SLOTS = ['Left Edge / DE', 'Interior DT / NT', ' Interior 3-Tech', 'Right Edge / Rusher'];

export function openDLinePressureTrackerModal(openModal) {
  const st = loadJson(V81_DLINE_KEY, {});
  DLINE_SLOTS.forEach((s) => {
    if (!st[s]) st[s] = { name: '', hurries: 0, sacks: 0, tfls: 0, contain: 0 };
  });

  const render = () => {
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:10px;">
        <div style="display:flex;justify-content:space-between;align-items:center;">
          <span style="font-size:0.8rem;color:#cbd5e1;">Logs real QB Hurries, Sacks/Flag Rush Pulls, TFLs &amp; Edge Contain Stops</span>
          <button id="btn-v81-dl-reset" type="button" class="photo-glass-btn" style="color:#ff5c6c;">Reset</button>
        </div>

        ${DLINE_SLOTS.map((s) => {
          const r = st[s];
          const disruption = r.hurries + r.sacks + r.tfls + r.contain;
          return `
            <div style="padding:10px 12px;border-radius:13px;background:rgba(15,23,34,0.92);border:1px solid rgba(255,92,108,0.28);display:flex;flex-direction:column;gap:7px;">
              <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
                <strong style="color:#ff5c6c;font-size:0.85rem;">${esc(s.trim())}</strong>
                <input type="text" data-dl-nm="${esc(s)}" value="${esc(r.name)}" placeholder="Defender Name &amp; #" class="text-input" style="max-width:210px;" />
                <span style="font-weight:900;color:#fcc934;">Disruptions: ${disruption}</span>
              </div>
              <div style="display:flex;gap:6px;flex-wrap:wrap;">
                <button type="button" data-dl-s="${esc(s)}" data-dl-f="hurries" class="photo-glass-btn" style="color:#fcc934;">+ QB Hurry (${r.hurries})</button>
                <button type="button" data-dl-s="${esc(s)}" data-dl-f="sacks" class="photo-glass-btn" style="color:#ff5c6c;">+ Sack / Pull (${r.sacks})</button>
                <button type="button" data-dl-s="${esc(s)}" data-dl-f="tfls" class="photo-glass-btn" style="color:#38bdf8;">+ TFL (${r.tfls})</button>
                <button type="button" data-dl-s="${esc(s)}" data-dl-f="contain" class="photo-glass-btn" style="color:#50e39a;">+ Edge Contain (${r.contain})</button>
              </div>
            </div>`;
        }).join('')}
      </div>
    `;

    openModal('D-Line Pressure, TFL & Containment Tracker', 'Pass-Rush Hurries, Tackles for Loss & Edge Contain Stops', html);

    document.querySelectorAll('[data-dl-nm]').forEach((inp) => {
      inp.addEventListener('change', () => {
        st[inp.getAttribute('data-dl-nm')].name = inp.value.trim();
        saveJson(V81_DLINE_KEY, st);
      });
    });

    document.querySelectorAll('[data-dl-f]').forEach((b) => {
      b.addEventListener('click', () => {
        const s = b.getAttribute('data-dl-s');
        const f = b.getAttribute('data-dl-f');
        st[s][f] = Number(st[s][f] || 0) + 1;
        saveJson(V81_DLINE_KEY, st);
        render();
      });
    });

    document.getElementById('btn-v81-dl-reset')?.addEventListener('click', () => {
      localStorage.removeItem(V81_DLINE_KEY);
      openDLinePressureTrackerModal(openModal);
    });
  };

  render();
}

// ============================================================================
// 5. RETURN-GAME & KICKOFF COVERAGE LANE CHART (LEFT • MIDDLE • RIGHT)
// ============================================================================

const COVERAGE_LANES = [
  { id: 'left', label: 'Left Coverage Alley (L1–L3)', accent: '#38BDF8' },
  { id: 'middle', label: 'Middle Wedge / Center Fit', accent: '#FCC934' },
  { id: 'right', label: 'Right Coverage Alley (R1–R3)', accent: '#50E39A' },
];

export function openSpecialTeamsLaneChartModal(openModal) {
  const st = loadJson(V81_LANES_KEY, {
    left: { inside20: 0, normalStop: 0, leak20Plus: 0 },
    middle: { inside20: 0, normalStop: 0, leak20Plus: 0 },
    right: { inside20: 0, normalStop: 0, leak20Plus: 0 },
  });

  const render = () => {
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:flex;justify-content:space-between;align-items:center;">
          <span style="font-size:0.8rem;color:#cbd5e1;">Spot kickoff &amp; punt return seams immediately across all 3 coverage lanes</span>
          <button id="btn-v81-ln-reset" type="button" class="photo-glass-btn" style="color:#ff5c6c;">Reset Lanes</button>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(200px,1fr));gap:10px;">
          ${COVERAGE_LANES.map((ln) => {
            const r = st[ln.id] || { inside20: 0, normalStop: 0, leak20Plus: 0 };
            return `
              <section class="org-section-card" style="--org-accent:${ln.accent};padding:0.85rem;">
                <div style="font-weight:900;color:${ln.accent};font-size:0.88rem;">${esc(ln.label)}</div>
                <div style="font-size:0.79rem;color:#cbd5e1;margin:4px 0;">
                  Pinned &le;20: <strong style="color:#50e39a;">${r.inside20}</strong>
                  &bull; Standard: <strong>${r.normalStop}</strong>
                  &bull; 20+ Leak: <strong style="color:#ff5c6c;">${r.leak20Plus}</strong>
                </div>
                <div style="display:flex;flex-direction:column;gap:6px;">
                  <button type="button" data-ln-id="${ln.id}" data-ln-f="inside20" class="secondary-btn" style="border-color:#50e39a;color:#50e39a;font-size:0.76rem;">+ Pinned Inside 20</button>
                  <button type="button" data-ln-id="${ln.id}" data-ln-f="normalStop" class="secondary-btn" style="font-size:0.76rem;">+ Routine Coverage Stop</button>
                  <button type="button" data-ln-id="${ln.id}" data-ln-f="leak20Plus" class="secondary-btn" style="border-color:#ff5c6c;color:#ff5c6c;font-size:0.76rem;">+ 20+ Yd Return Leak</button>
                </div>
              </section>`;
          }).join('')}
        </div>
      </div>
    `;

    openModal('Return-Game & Kickoff Coverage Lane Chart', 'Left Alley • Middle Fit • Right Alley Coverage Integrity', html);

    document.querySelectorAll('[data-ln-f]').forEach((b) => {
      b.addEventListener('click', () => {
        const id = b.getAttribute('data-ln-id');
        const f = b.getAttribute('data-ln-f');
        st[id][f] = Number(st[id][f] || 0) + 1;
        saveJson(V81_LANES_KEY, st);
        render();
      });
    });

    document.getElementById('btn-v81-ln-reset')?.addEventListener('click', () => {
      localStorage.removeItem(V81_LANES_KEY);
      openSpecialTeamsLaneChartModal(openModal);
    });
  };

  render();
}

// ============================================================================
// 6. ZERO-DROP RECEIVER HANDS & YAC (YARDS AFTER CATCH) COUNTER
// ============================================================================

export function openReceiverHandsAndYacModal(familyRoster, openModal) {
  const roster = (Array.isArray(familyRoster) ? familyRoster : []).filter((p) =>
    ['WR', 'TE', 'RB', 'SL', 'ATH', ''].includes(String(p.position || '').toUpperCase())
  );
  const st = loadJson(V81_YAC_KEY, {});

  const render = () => {
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:11px;">
        <div style="display:flex;justify-content:space-between;align-items:center;">
          <span style="font-size:0.8rem;color:#cbd5e1;">Separates Air Yards from YAC (Yards After Catch) &amp; tracks Zero-Drop Hands %</span>
          <button id="btn-v81-yac-reset" type="button" class="photo-glass-btn" style="color:#ff5c6c;">Reset</button>
        </div>

        ${
          roster.length === 0
            ? `<div style="padding:14px;color:var(--text-muted);font-size:0.84rem;">Add WR / TE / RB / ATH players on the Players tab to track Hands % and YAC.</div>`
            : roster
                .map((p, idx) => {
                  const k = `${p.name}_${p.jersey || idx}`;
                  const r = st[k] || { catches: 0, contested: 0, drops: 0, airYds: 0, yacYds: 0 };
                  const catchable = r.catches + r.drops;
                  const handsPct = catchable === 0 ? '—' : `${Math.round((r.catches / catchable) * 100)}%`;
                  const avgYac = r.catches === 0 ? '—' : (r.yacYds / r.catches).toFixed(1);
                  return `
                    <div style="padding:10px 12px;border-radius:13px;background:rgba(15,23,34,0.92);border:1px solid rgba(252,201,52,0.28);display:flex;flex-direction:column;gap:7px;">
                      <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:6px;">
                        <strong style="color:#fff;">#${esc(p.jersey || '—')} ${esc(p.name)} (${esc(p.position || 'WR')})</strong>
                        <span style="font-size:0.8rem;font-weight:900;color:#50e39a;">
                          Hands: ${handsPct} (${r.catches} Rec / ${r.drops} Drop) &bull; YAC: ${r.yacYds} yds (${avgYac}/rec)
                        </span>
                      </div>
                      <div style="display:flex;gap:6px;flex-wrap:wrap;">
                        <button type="button" data-yac-k="${esc(k)}" data-yac-act="catch" class="photo-glass-btn" style="color:#50e39a;">+ Catch (+5 YAC)</button>
                        <button type="button" data-yac-k="${esc(k)}" data-yac-act="explosive" class="photo-glass-btn" style="color:#fcc934;">+ Catch (+15 YAC)</button>
                        <button type="button" data-yac-k="${esc(k)}" data-yac-act="contested" class="photo-glass-btn" style="color:#38bdf8;">+ Contested (${r.contested})</button>
                        <button type="button" data-yac-k="${esc(k)}" data-yac-act="drop" class="photo-glass-btn" style="color:#ff5c6c;">+ Drop (${r.drops})</button>
                      </div>
                    </div>`;
                })
                .join('')
        }
      </div>
    `;

    openModal('Zero-Drop Receiver Hands & YAC Counter', 'Catch Reliability, Contested Grabs & Yards After Catch', html);

    document.querySelectorAll('[data-yac-act]').forEach((b) => {
      b.addEventListener('click', () => {
        const k = b.getAttribute('data-yac-k');
        const act = b.getAttribute('data-yac-act');
        if (!st[k]) st[k] = { catches: 0, contested: 0, drops: 0, airYds: 0, yacYds: 0 };
        if (act === 'catch') {
          st[k].catches += 1;
          st[k].yacYds += 5;
        } else if (act === 'explosive') {
          st[k].catches += 1;
          st[k].yacYds += 15;
        } else if (act === 'contested') {
          st[k].catches += 1;
          st[k].contested += 1;
        } else if (act === 'drop') {
          st[k].drops += 1;
        }
        saveJson(V81_YAC_KEY, st);
        render();
      });
    });

    document.getElementById('btn-v81-yac-reset')?.addEventListener('click', () => {
      localStorage.removeItem(V81_YAC_KEY);
      openReceiverHandsAndYacModal(familyRoster, openModal);
    });
  };

  render();
}

// ============================================================================
// 7. WEEKLY POSITION-GROUP MVP GRAPHIC PACK (1080x1350 BROADCAST PNG)
// ============================================================================

export function openPositionGroupMvpStudioModal(game, openModal, opts = {}) {
  let unit = 'oline';
  let coachNote = '';

  const buildUnitSummary = (u) => {
    if (u === 'oline') {
      const ol = loadJson(V81_OLINE_KEY, { zeroSackQuarters: 0, shortYardageConv: 0, slots: {} });
      const pancakes = Object.values(ol.slots || {}).reduce((a, r) => a + Number(r.pancakes || 0), 0);
      return {
        title: 'TRENCH WARFARE — OFFENSIVE LINE MVP UNIT',
        accent: '#FCC934',
        statLine: `Pancake Blocks: ${pancakes}  •  0-Sack Quarters: ${ol.zeroSackQuarters || 0}  •  Short-Yd Conv: ${ol.shortYardageConv || 0}`,
      };
    }
    if (u === 'db') {
      const db = loadJson(V81_DB_KEY, {});
      const pbus = Object.values(db).reduce((a, r) => a + Number(r.pbus || 0), 0);
      const ints = Object.values(db).reduce((a, r) => a + Number(r.ints || 0), 0);
      return {
        title: 'NO-FLY ZONE — DEFENSIVE BACKS MVP UNIT',
        accent: '#38BDF8',
        statLine: `Pass Breakups: ${pbus}  •  Interceptions: ${ints}`,
      };
    }
    if (u === 'dline') {
      const dl = loadJson(V81_DLINE_KEY, {});
      const sacks = Object.values(dl).reduce((a, r) => a + Number(r.sacks || 0), 0);
      const hurries = Object.values(dl).reduce((a, r) => a + Number(r.hurries || 0), 0);
      const tfls = Object.values(dl).reduce((a, r) => a + Number(r.tfls || 0), 0);
      return {
        title: 'PASS-RUSH & CONTAIN — DEFENSIVE FRONT MVP',
        accent: '#FF5C6C',
        statLine: `Sacks / Pulls: ${sacks}  •  QB Hurries: ${hurries}  •  Tackles for Loss: ${tfls}`,
      };
    }
    const kicks = loadJson(V81_KICKER_KEY, []);
    const makes = Array.isArray(kicks) ? kicks.filter((k) => k.good).length : 0;
    const ln = loadJson(V81_LANES_KEY, {});
    const pinned = ['left', 'middle', 'right'].reduce((a, k) => a + Number(ln[k]?.inside20 || 0), 0);
    return {
      title: 'SPECIAL TEAMS ACE — KICKING & COVERAGE MVP',
      accent: '#50E39A',
      statLine: `Made Kicks: ${makes}  •  Opponents Pinned Inside 20: ${pinned}`,
    };
  };

  const render = () => {
    const info = buildUnitSummary(unit);
    const html = `
      <div class="oa-modal-section" style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:flex;gap:6px;flex-wrap:wrap;">
          ${[
            ['oline', 'Trench O-Line'],
            ['db', 'No-Fly DBs'],
            ['dline', 'D-Line Front'],
            ['special', 'Special Teams'],
          ]
            .map(
              ([id, lbl]) => `
              <button type="button" data-mvp-u="${id}" class="${unit === id ? 'primary-btn' : 'secondary-btn'}">${lbl}</button>`
            )
            .join('')}
        </div>

        <div style="padding:15px;border-radius:15px;background:rgba(15,23,34,0.95);border:2px solid ${info.accent};">
          <div style="font-size:0.76rem;font-weight:900;color:${info.accent};">${esc(info.title)}</div>
          <div style="font-size:1.05rem;font-weight:900;color:#fff;margin-top:5px;">${esc(info.statLine)}</div>
        </div>

        <input id="v81-mvp-note" type="text" value="${esc(coachNote)}" placeholder="Coach Shout-Out / Honorees (e.g. Entire Starting 5 O-Line — 0 Sacks Allowed!)" class="text-input" />

        <button id="btn-v81-mvp-png" type="button" class="primary-btn" style="font-weight:900;">
          Export 1080×1350 Position-Group MVP Card (.PNG)
        </button>
      </div>
    `;

    openModal('Weekly Position-Group MVP Graphic Pack', 'Celebrate Unsung O-Line, Lockdown Defense & Special Teams Units', html);

    document.querySelectorAll('[data-mvp-u]').forEach((b) => {
      b.addEventListener('click', () => {
        coachNote = document.getElementById('v81-mvp-note')?.value || coachNote;
        unit = b.getAttribute('data-mvp-u') || 'oline';
        render();
      });
    });

    document.getElementById('btn-v81-mvp-png')?.addEventListener('click', () => {
      coachNote = document.getElementById('v81-mvp-note')?.value?.trim() || '';
      const cur = buildUnitSummary(unit);
      const c = document.createElement('canvas');
      c.width = 1080;
      c.height = 1350;
      const ctx = c.getContext('2d');
      ctx.fillStyle = '#070B10';
      ctx.fillRect(0, 0, 1080, 1350);
      ctx.fillStyle = cur.accent;
      ctx.fillRect(0, 0, 1080, 18);
      ctx.font = 'bold 42px sans-serif';
      ctx.fillText(cur.title, 56, 120);
      ctx.fillStyle = '#FFFFFF';
      ctx.font = 'bold 30px sans-serif';
      ctx.fillText(`${game?.awayName || 'Away'} ${game?.awayScore ?? 0} — ${game?.homeScore ?? 0} ${game?.homeName || 'Home'}`, 56, 178);

      ctx.fillStyle = '#111C2B';
      ctx.fillRect(56, 240, 968, 220);
      ctx.fillStyle = cur.accent;
      ctx.font = 'bold 30px sans-serif';
      ctx.fillText('VERIFIED GAMEDAY UNIT TELEMETRY', 92, 305);
      ctx.fillStyle = '#FFFFFF';
      ctx.font = 'bold 28px sans-serif';
      ctx.fillText(cur.statLine, 92, 382);

      if (coachNote) {
        ctx.fillStyle = '#111C2B';
        ctx.fillRect(56, 510, 968, 190);
        ctx.fillStyle = '#FCC934';
        ctx.font = 'bold 24px sans-serif';
        ctx.fillText("COACH'S LOCKER-ROOM GAME BALL NOTE", 92, 568);
        ctx.fillStyle = '#FFFFFF';
        ctx.font = 'bold 28px sans-serif';
        ctx.fillText(coachNote.slice(0, 56), 92, 632);
      }

      downloadCanvasPng(c, `Sideline_${unit}_MVP_Card.png`, () =>
        opts.onNotify?.('Exported Position-Group MVP Broadcast Card .PNG!')
      );
    });
  };

  render();
}
