/**
 * Sideline Family — Wave 4 of 100:
 * Youth Athlete Development, Coach-to-Parent Progress Cards (1080×1350 .PNG),
 * Two-Way Youth Position Mastery Passport, Game-Captain & Coin-Toss Fairness Rotation,
 * Jersey Duplicate & 50-79 Eligible-Receiver Conflict Auditor,
 * Parent Division Rules One-Pager (1080×1350 .PNG), and Practice Effort Helmet-Sticker Board.
 *
 * Designed to the Android 18 Beta • Google Pixel 10 Pro XL Super Actua visual standard.
 * Zero pre-filled fake stats: all ratings, captain counts, checkoffs & stickers start at 0 / empty.
 */

import { FOOTBALL_LEVELS, getLevelById } from './presets.js';

const KEY_PROGRESS_CARDS = 'sideline_w32_progress_cards_v1';
const KEY_MASTERY_PASSPORT = 'sideline_w32_mastery_passport_v1';
const KEY_CAPTAIN_ROTATION = 'sideline_w32_captain_rotation_v1';
const KEY_HELMET_STICKERS = 'sideline_w32_helmet_stickers_v1';

const PROGRESS_SKILLS = [
  { id: 'footwork', label: 'Stance, Footwork & Pad Level' },
  { id: 'hands', label: 'Ball Security / Hands & Tracking' },
  { id: 'assignment', label: 'Alignment & Play Assignment' },
  { id: 'effort', label: 'Practice Hustle & 100% Motor' },
  { id: 'sportsmanship', label: 'Coachability & Teammate Respect' },
];

const EFFORT_BADGES = [
  'Coachable Leader',
  '100% Practice Motor',
  'Two-Way Ironman',
  'Most Improved Week',
  'Sideline Teammate Award',
];

const PASSPORT_MODULES = [
  {
    unit: 'Offense Fundamentals',
    accent: '#38BDF8',
    skills: [
      { id: 'off_stance', label: 'Balanced Stance & Silent/Verbal Snap Discipline' },
      { id: 'off_ballsec', label: '5-Points-of-Pressure Ball Security & High-and-Tight Tuck' },
      { id: 'off_landmark', label: 'Route Depth / Blocking Aiming-Point Landmark Mastery' },
      { id: 'off_finish', label: 'Whistle-Clean Block / Effort Without Holding' },
    ],
  },
  {
    unit: 'Defense Fundamentals',
    accent: '#F87171',
    skills: [
      { id: 'def_keys', label: 'Pre-Snap Alignment & Eye Discipline on Read Keys' },
      { id: 'def_leverage', label: 'Near-Foot / Near-Shoulder Breakdown & Inside-Out Leverage' },
      { id: 'def_pursuit', label: 'Backside Pursuit Angle & Gang-Tackle / Flag-Hip Focus' },
      { id: 'def_comms', label: 'Motion / Formation Callout Communication with Teammates' },
    ],
  },
  {
    unit: 'Special Teams Fundamentals',
    accent: '#FCC934',
    skills: [
      { id: 'st_lanes', label: 'Coverage Lane Spacing & Avoid-Same-Color-Jersey Rule' },
      { id: 'st_calls', label: 'Fair-Catch / "Peter-Poison" Bounce-Away Situational Awareness' },
      { id: 'st_getoff', label: 'On-Time Snap/Kick Get-Off Without Offsides' },
      { id: 'st_effort', label: 'Field-Position Hustle Through the Official Whistle' },
    ],
  },
];

const STICKER_TYPES = [
  { id: 'effort', label: 'Practice Effort', color: '#FCC934' },
  { id: 'teamwork', label: 'Teamwork', color: '#38BDF8' },
  { id: 'sportsmanship', label: 'Sportsmanship', color: '#50E39A' },
  { id: 'execution', label: 'Smart Execution', color: '#C084FC' },
];

function esc(s) {
  return String(s ?? '')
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
    // ignore quota error
  }
}

function downloadBlob(filename, mime, content) {
  const blob = new Blob([content], { type: mime });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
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
    document.body.removeChild(a);
    setTimeout(() => URL.revokeObjectURL(url), 2000);
  }, 'image/png');
}

function wrapCanvasText(ctx, text, x, y, maxWidth, lineHeight, maxLines = 4) {
  const words = String(text || '').split(/\s+/).filter(Boolean);
  let line = '';
  let curY = y;
  let count = 0;
  for (let i = 0; i < words.length; i += 1) {
    const test = line ? `${line} ${words[i]}` : words[i];
    if (ctx.measureText(test).width > maxWidth && line) {
      count += 1;
      if (count >= maxLines) {
        ctx.fillText(`${line}…`, x, curY);
        return curY + lineHeight;
      }
      ctx.fillText(line, x, curY);
      line = words[i];
      curY += lineHeight;
    } else {
      line = test;
    }
  }
  if (line) {
    ctx.fillText(line, x, curY);
    curY += lineHeight;
  }
  return curY;
}

function roundRectPath(ctx, x, y, w, h, r) {
  ctx.beginPath();
  ctx.moveTo(x + r, y);
  ctx.arcTo(x + w, y, x + w, y + h, r);
  ctx.arcTo(x + w, y + h, x, y + h, r);
  ctx.arcTo(x, y + h, x, y, r);
  ctx.arcTo(x, y, x + w, y, r);
  ctx.closePath();
}

function csvCell(v) {
  const s = String(v ?? '');
  return /[",\n]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
}

function playerKey(p) {
  return `${p.side || 'home'}_${p.jersey || '0'}_${(p.name || 'Player').trim()}`;
}

// ============================================================================
// 1. COACH-TO-PARENT PLAYER PROGRESS CARD (1080×1350 .PNG)
// ============================================================================
function renderProgressCardPng(game, entry) {
  const canvas = document.createElement('canvas');
  canvas.width = 1080;
  canvas.height = 1350;
  const ctx = canvas.getContext('2d');

  const accent = (entry.side === 'away' ? game.awayColor : game.homeColor) || '#38BDF8';
  const teamName = (entry.side === 'away' ? game.awayName : game.homeName) || 'Sideline Family';
  const lvl = getLevelById(game.levelId || 'youth_flag');

  const grad = ctx.createLinearGradient(0, 0, 1080, 1350);
  grad.addColorStop(0, '#070C14');
  grad.addColorStop(0.55, '#0F1A2B');
  grad.addColorStop(1, '#08101B');
  ctx.fillStyle = grad;
  ctx.fillRect(0, 0, 1080, 1350);

  // Accent header ribbon
  ctx.fillStyle = accent;
  roundRectPath(ctx, 56, 54, 968, 12, 6);
  ctx.fill();

  roundRectPath(ctx, 56, 86, 968, 224, 36);
  ctx.fillStyle = 'rgba(20, 32, 48, 0.94)';
  ctx.fill();
  ctx.strokeStyle = 'rgba(255,255,255,0.16)';
  ctx.lineWidth = 2;
  ctx.stroke();

  ctx.fillStyle = '#FCC934';
  ctx.font = 'bold 23px sans-serif';
  ctx.fillText('COACH-TO-PARENT ATHLETE PROGRESS REPORT', 92, 138);

  ctx.fillStyle = '#FFFFFF';
  ctx.font = 'bold 54px sans-serif';
  const titleStr = entry.jersey ? `#${entry.jersey} ${entry.name}` : entry.name;
  ctx.fillText(titleStr.slice(0, 26), 92, 206);

  ctx.fillStyle = '#94A3B8';
  ctx.font = 'bold 26px sans-serif';
  ctx.fillText(`${teamName} • ${entry.position || 'ATH'} • ${lvl.shortName || lvl.fullName}`, 92, 256);

  // Badge pill
  roundRectPath(ctx, 92, 272, 380, 28, 14);
  ctx.fillStyle = 'rgba(252, 201, 52, 0.16)';
  ctx.fill();
  ctx.fillStyle = '#FCC934';
  ctx.font = 'bold 18px sans-serif';
  ctx.fillText(`★ ${entry.badge || EFFORT_BADGES[0]}`, 108, 292);

  // 5 Skill bars
  let y = 342;
  PROGRESS_SKILLS.forEach((sk) => {
    const score = Math.max(0, Math.min(5, Number(entry.ratings?.[sk.id] || 0)));
    roundRectPath(ctx, 56, y, 968, 112, 26);
    ctx.fillStyle = 'rgba(15, 25, 38, 0.92)';
    ctx.fill();
    ctx.strokeStyle = 'rgba(255,255,255,0.1)';
    ctx.stroke();

    ctx.fillStyle = '#E2E8F0';
    ctx.font = 'bold 26px sans-serif';
    ctx.fillText(sk.label, 90, y + 46);

    ctx.fillStyle = score > 0 ? '#50E39A' : '#64748B';
    ctx.font = 'bold 26px sans-serif';
    ctx.textAlign = 'right';
    ctx.fillText(score > 0 ? `${score} / 5` : 'Not Rated', 990, y + 46);
    ctx.textAlign = 'left';

    for (let s = 1; s <= 5; s += 1) {
      const bx = 90 + (s - 1) * 182;
      roundRectPath(ctx, bx, y + 66, 168, 22, 11);
      ctx.fillStyle = s <= score ? accent : 'rgba(255,255,255,0.09)';
      ctx.fill();
    }
    y += 126;
  });

  // Coach Notes & Next-Week Focus
  roundRectPath(ctx, 56, 984, 968, 272, 32);
  ctx.fillStyle = 'rgba(18, 30, 46, 0.95)';
  ctx.fill();
  ctx.strokeStyle = 'rgba(252,201,52,0.35)';
  ctx.stroke();

  ctx.fillStyle = '#FCC934';
  ctx.font = 'bold 22px sans-serif';
  ctx.fillText('COACH PRAISE & CONSTRUCTIVE SIDELINE NOTE', 90, 1030);

  ctx.fillStyle = '#F8FAFC';
  ctx.font = '25px sans-serif';
  const noteText = entry.coachNote?.trim()
    ? entry.coachNote.trim()
    : 'Great attitude and effort at practice this week. Keep working on fundamentals and supporting teammates!';
  const nextY = wrapCanvasText(ctx, noteText, 90, 1072, 900, 36, 3);

  ctx.fillStyle = '#38BDF8';
  ctx.font = 'bold 22px sans-serif';
  ctx.fillText(
    `NEXT-WEEK FOCUS: ${(entry.nextFocus || 'Eyes up, clean footwork & crisp communication').slice(0, 62)}`,
    90,
    Math.max(1218, nextY + 26)
  );

  ctx.fillStyle = '#64748B';
  ctx.font = 'bold 20px sans-serif';
  ctx.fillText(`Sideline Family • Youth Athlete Development Card • ${new Date().toLocaleDateString()}`, 56, 1308);

  const safeName = (entry.name || 'athlete').replace(/[^a-z0-9]+/gi, '_').toLowerCase();
  downloadCanvasPng(canvas, `progress_card_${safeName}.png`);
}

function openCoachProgressCardModal(ctx) {
  const { openModal, getGame, getRoster, showToast } = ctx;
  const game = getGame();
  const roster = getRoster() || [];
  const savedMap = loadJson(KEY_PROGRESS_CARDS, {});

  let activeKey = roster.length > 0 ? playerKey(roster[0]) : 'custom_athlete';

  const body = openModal(
    'Coach-to-Parent Progress Card',
    'Youth Athlete Development • 5-Skill Milestone Rating & 1080×1350 .PNG Card'
  );
  if (!body) return;

  function currentTemplate() {
    const found = roster.find((p) => playerKey(p) === activeKey);
    const existing = savedMap[activeKey] || {};
    return {
      name: existing.name ?? (found ? found.name : ''),
      jersey: existing.jersey ?? (found ? found.jersey : ''),
      position: existing.position ?? (found ? found.position : 'ATH'),
      side: existing.side ?? (found ? found.side : 'home'),
      badge: existing.badge || EFFORT_BADGES[0],
      ratings: { ...(existing.ratings || {}) },
      coachNote: existing.coachNote || '',
      nextFocus: existing.nextFocus || '',
    };
  }

  let draft = currentTemplate();

  function render() {
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="background:rgba(15,23,42,0.75);border:1px solid rgba(255,255,255,0.12);border-radius:22px;padding:14px;">
          <div style="font-size:11px;font-weight:800;letter-spacing:0.08em;color:#FCC934;text-transform:uppercase;margin-bottom:8px;">
            1. Select Roster Athlete or Enter Youth Player
          </div>
          <select id="w32-prog-roster-sel" style="width:100%;padding:10px 12px;border-radius:14px;background:#0B1320;color:#F8FAFC;border:1px solid rgba(255,255,255,0.16);margin-bottom:10px;">
            ${roster
              .map(
                (p) =>
                  `<option value="${esc(playerKey(p))}" ${playerKey(p) === activeKey ? 'selected' : ''}>${esc(
                    p.jersey ? `#${p.jersey} ${p.name} (${p.position || 'ATH'})` : `${p.name} (${p.position || 'ATH'})`
                  )}</option>`
              )
              .join('')}
            <option value="custom_athlete" ${activeKey === 'custom_athlete' ? 'selected' : ''}>+ Custom Youth Athlete Entry</option>
          </select>
          <div style="display:grid;grid-template-columns:2fr 1fr 1fr;gap:8px;">
            <input id="w32-prog-name" placeholder="Athlete Name" value="${esc(draft.name)}" style="padding:9px 11px;border-radius:12px;background:#0B1320;color:#fff;border:1px solid rgba(255,255,255,0.15);" />
            <input id="w32-prog-jersey" placeholder="#Jersey" value="${esc(draft.jersey)}" style="padding:9px 11px;border-radius:12px;background:#0B1320;color:#fff;border:1px solid rgba(255,255,255,0.15);" />
            <input id="w32-prog-pos" placeholder="Pos" value="${esc(draft.position)}" style="padding:9px 11px;border-radius:12px;background:#0B1320;color:#fff;border:1px solid rgba(255,255,255,0.15);" />
          </div>
        </div>

        <div style="background:rgba(15,23,42,0.75);border:1px solid rgba(255,255,255,0.12);border-radius:22px;padding:14px;">
          <div style="font-size:11px;font-weight:800;letter-spacing:0.08em;color:#38BDF8;text-transform:uppercase;margin-bottom:8px;">
            2. Fundamental Milestones (Starts at 0 — Tap 1 to 5)
          </div>
          ${PROGRESS_SKILLS.map((sk) => {
            const val = Number(draft.ratings?.[sk.id] || 0);
            return `
              <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;padding:7px 0;border-bottom:1px solid rgba(255,255,255,0.06);">
                <span style="font-size:13px;font-weight:700;color:#E2E8F0;">${esc(sk.label)}</span>
                <div style="display:flex;gap:4px;">
                  ${[0, 1, 2, 3, 4, 5]
                    .map(
                      (n) => `
                    <button type="button" data-sk="${esc(sk.id)}" data-val="${n}" class="w32-rate-btn"
                      style="min-width:30px;height:30px;border-radius:999px;border:1px solid rgba(255,255,255,0.16);font-weight:800;font-size:12px;cursor:pointer;background:${
                        val === n ? (n === 0 ? '#334155' : '#50E39A') : '#0F172A'
                      };color:${val === n && n > 0 ? '#09111B' : '#F8FAFC'};">
                      ${n === 0 ? '—' : n}
                    </button>`
                    )
                    .join('')}
                </div>
              </div>
            `;
          }).join('')}
        </div>

        <div style="background:rgba(15,23,42,0.75);border:1px solid rgba(255,255,255,0.12);border-radius:22px;padding:14px;display:flex;flex-direction:column;gap:8px;">
          <div style="font-size:11px;font-weight:800;letter-spacing:0.08em;color:#50E39A;text-transform:uppercase;">
            3. Effort Recognition Badge & Constructive Note
          </div>
          <select id="w32-prog-badge" style="width:100%;padding:9px 12px;border-radius:12px;background:#0B1320;color:#FCC934;font-weight:700;border:1px solid rgba(252,201,52,0.3);">
            ${EFFORT_BADGES.map((b) => `<option value="${esc(b)}" ${draft.badge === b ? 'selected' : ''}>★ ${esc(b)}</option>`).join('')}
          </select>
          <textarea id="w32-prog-note" rows="2" placeholder="Positive praise + constructive coaching note for family..." style="width:100%;padding:10px;border-radius:12px;background:#0B1320;color:#fff;border:1px solid rgba(255,255,255,0.15);">${esc(
            draft.coachNote
          )}</textarea>
          <input id="w32-prog-focus" placeholder="Next-Week Drill / Practice Focus (e.g. Low pad level on Inside Zone)" value="${esc(
            draft.nextFocus
          )}" style="width:100%;padding:9px 11px;border-radius:12px;background:#0B1320;color:#fff;border:1px solid rgba(255,255,255,0.15);" />
        </div>

        <div style="display:flex;flex-wrap:wrap;gap:8px;">
          <button type="button" id="w32-prog-save" style="flex:1;padding:11px 16px;border-radius:999px;border:none;background:#1E293B;color:#F8FAFC;font-weight:800;cursor:pointer;">
            Save Athlete Progress
          </button>
          <button type="button" id="w32-prog-png" style="flex:1.4;padding:11px 16px;border-radius:999px;border:none;background:#FCC934;color:#0A101A;font-weight:900;cursor:pointer;">
            Export 1080×1350 Parent .PNG
          </button>
        </div>
      </div>
    `;

    const syncInputs = () => {
      draft.name = body.querySelector('#w32-prog-name')?.value.trim() || 'Youth Athlete';
      draft.jersey = body.querySelector('#w32-prog-jersey')?.value.trim() || '';
      draft.position = body.querySelector('#w32-prog-pos')?.value.trim() || 'ATH';
      draft.badge = body.querySelector('#w32-prog-badge')?.value || EFFORT_BADGES[0];
      draft.coachNote = body.querySelector('#w32-prog-note')?.value || '';
      draft.nextFocus = body.querySelector('#w32-prog-focus')?.value || '';
    };

    body.querySelector('#w32-prog-roster-sel')?.addEventListener('change', (e) => {
      activeKey = e.target.value;
      draft = currentTemplate();
      render();
    });

    body.querySelectorAll('.w32-rate-btn').forEach((btn) => {
      btn.addEventListener('click', () => {
        syncInputs();
        const sk = btn.getAttribute('data-sk');
        const val = Number(btn.getAttribute('data-val') || 0);
        draft.ratings[sk] = val;
        render();
      });
    });

    body.querySelector('#w32-prog-save')?.addEventListener('click', () => {
      syncInputs();
      savedMap[activeKey] = { ...draft, updatedAt: Date.now() };
      saveJson(KEY_PROGRESS_CARDS, savedMap);
      showToast?.(`Saved progress report for ${draft.name}.`);
    });

    body.querySelector('#w32-prog-png')?.addEventListener('click', () => {
      syncInputs();
      savedMap[activeKey] = { ...draft, updatedAt: Date.now() };
      saveJson(KEY_PROGRESS_CARDS, savedMap);
      renderProgressCardPng(game, draft);
      showToast?.('Exported 1080×1350 Coach-to-Parent Progress Card .PNG!');
    });
  }

  render();
}

// ============================================================================
// 2. TWO-WAY YOUTH POSITION MASTERY PASSPORT
// ============================================================================
function masteryRankLabel(count) {
  if (count >= 12) return { label: 'All-Division Two-Way Master (12/12)', color: '#FCC934' };
  if (count >= 8) return { label: 'Two-Way Varsity Captain', color: '#50E39A' };
  if (count >= 4) return { label: 'Fundamental Starter', color: '#38BDF8' };
  return { label: 'Developing Rookie (0–3)', color: '#94A3B8' };
}

function openPositionMasteryPassportModal(ctx) {
  const { openModal, getRoster, showToast } = ctx;
  const roster = getRoster() || [];
  const store = loadJson(KEY_MASTERY_PASSPORT, {});
  let activeKey = roster.length > 0 ? playerKey(roster[0]) : 'passport_default';

  const body = openModal(
    'Two-Way Youth Position Mastery Passport',
    'Offense • Defense • Special Teams Fundamental Checkoffs (Starts at 0/12)'
  );
  if (!body) return;

  function render() {
    const checks = store[activeKey] || {};
    const totalChecked = PASSPORT_MODULES.reduce(
      (acc, mod) => acc + mod.skills.filter((s) => Boolean(checks[s.id])).length,
      0
    );
    const rank = masteryRankLabel(totalChecked);

    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="display:flex;flex-wrap:wrap;align-items:center;justify-content:space-between;gap:10px;background:rgba(15,23,42,0.8);border:1px solid rgba(255,255,255,0.12);border-radius:22px;padding:14px;">
          <div style="flex:1;min-width:210px;">
            <div style="font-size:10px;font-weight:800;letter-spacing:0.08em;color:#94A3B8;text-transform:uppercase;margin-bottom:5px;">ATHLETE PASSPORT</div>
            <select id="w32-pass-player" style="width:100%;padding:9px 12px;border-radius:12px;background:#0B1320;color:#fff;border:1px solid rgba(255,255,255,0.15);">
              ${
                roster.length > 0
                  ? roster
                      .map(
                        (p) =>
                          `<option value="${esc(playerKey(p))}" ${playerKey(p) === activeKey ? 'selected' : ''}>${esc(
                            p.jersey ? `#${p.jersey} ${p.name} (${p.position})` : p.name
                          )}</option>`
                      )
                      .join('')
                  : '<option value="passport_default">Team Fundamental Passport (Add roster players anytime)</option>'
              }
            </select>
          </div>
          <div style="text-align:right;">
            <div style="font-size:22px;font-weight:900;color:${rank.color};">${totalChecked} / 12</div>
            <div style="font-size:11.5px;font-weight:800;color:${rank.color};">${esc(rank.label)}</div>
          </div>
        </div>

        ${PASSPORT_MODULES.map(
          (mod) => `
          <div style="background:rgba(15,23,42,0.74);border:1px solid rgba(255,255,255,0.11);border-radius:22px;padding:13px;">
            <div style="font-size:11.5px;font-weight:900;color:${mod.accent};text-transform:uppercase;letter-spacing:0.07em;margin-bottom:8px;">
              ${esc(mod.unit)}
            </div>
            ${mod.skills
              .map((sk) => {
                const done = Boolean(checks[sk.id]);
                return `
                <label style="display:flex;align-items:center;gap:10px;padding:8px 6px;border-bottom:1px solid rgba(255,255,255,0.06);cursor:pointer;">
                  <input type="checkbox" class="w32-pass-chk" data-id="${esc(sk.id)}" ${done ? 'checked' : ''} style="width:18px;height:18px;accent-color:${mod.accent};" />
                  <span style="font-size:13px;font-weight:${done ? '800' : '600'};color:${done ? '#F8FAFC' : '#CBD5E1'};">${esc(
                    sk.label
                  )}</span>
                </label>`;
              })
              .join('')}
          </div>`
        ).join('')}

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button type="button" id="w32-pass-csv" style="flex:1;padding:10px 14px;border-radius:999px;border:none;background:#38BDF8;color:#08111D;font-weight:900;cursor:pointer;">
            Export Roster Mastery .CSV
          </button>
          <button type="button" id="w32-pass-reset" style="padding:10px 16px;border-radius:999px;border:1px solid rgba(248,113,113,0.4);background:transparent;color:#FCA5A5;font-weight:800;cursor:pointer;">
            Clear Athlete
          </button>
        </div>
      </div>
    `;

    body.querySelector('#w32-pass-player')?.addEventListener('change', (e) => {
      activeKey = e.target.value;
      render();
    });

    body.querySelectorAll('.w32-pass-chk').forEach((chk) => {
      chk.addEventListener('change', () => {
        const id = chk.getAttribute('data-id');
        if (!store[activeKey]) store[activeKey] = {};
        store[activeKey][id] = chk.checked;
        saveJson(KEY_MASTERY_PASSPORT, store);
        render();
      });
    });

    body.querySelector('#w32-pass-reset')?.addEventListener('click', () => {
      store[activeKey] = {};
      saveJson(KEY_MASTERY_PASSPORT, store);
      render();
    });

    body.querySelector('#w32-pass-csv')?.addEventListener('click', () => {
      const rows = [['Player', 'Jersey', 'Position', 'CheckedCount', 'MasteryTier']];
      const list = roster.length > 0 ? roster : [{ name: 'Youth Athlete', jersey: '', position: 'ATH', side: 'home' }];
      list.forEach((p) => {
        const k = roster.length > 0 ? playerKey(p) : 'passport_default';
        const cMap = store[k] || {};
        const cnt = PASSPORT_MODULES.reduce(
          (acc, m) => acc + m.skills.filter((s) => Boolean(cMap[s.id])).length,
          0
        );
        rows.push([p.name, p.jersey, p.position, cnt, masteryRankLabel(cnt).label]);
      });
      downloadBlob(
        'youth_position_mastery_passport.csv',
        'text/csv;charset=utf-8',
        rows.map((r) => r.map(csvCell).join(',')).join('\n')
      );
      showToast?.('Exported Youth Position Mastery Passport .CSV!');
    });
  }

  render();
}

// ============================================================================
// 3. GAME-CAPTAIN & COIN-TOSS ROTATION FAIRNESS TRACKER
// ============================================================================
function openCaptainFairnessModal(ctx) {
  const { openModal, getGame, getRoster, showToast } = ctx;
  const game = getGame();
  const roster = getRoster() || [];
  const state = loadJson(KEY_CAPTAIN_ROTATION, { counts: {}, lastGame: {}, history: [] });

  const body = openModal(
    'Game-Captain & Coin-Toss Fairness Tracker',
    'Ensures Every Youth Player Gets an Equal Midfield Coin-Toss Captain Turn (Starts at 0)'
  );
  if (!body) return;

  function render() {
    const sorted = [...roster].sort((a, b) => {
      const ca = Number(state.counts?.[playerKey(a)] || 0);
      const cb = Number(state.counts?.[playerKey(b)] || 0);
      if (ca !== cb) return ca - cb;
      return String(a.name).localeCompare(String(b.name));
    });
    const nextFour = sorted.slice(0, 4);

    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="background:rgba(16,30,48,0.88);border:1px solid rgba(252,201,52,0.3);border-radius:22px;padding:14px;">
          <div style="font-size:11px;font-weight:900;color:#FCC934;letter-spacing:0.08em;text-transform:uppercase;margin-bottom:6px;">
            RECOMMENDED NEXT COIN-TOSS CAPTAINS (FEWEST TURNS FIRST)
          </div>
          ${
            nextFour.length === 0
              ? '<div style="font-size:13px;color:#94A3B8;">Add players in Family & Pro Rosters to track fair coin-toss rotation across your squad.</div>'
              : `<div style="display:flex;flex-wrap:wrap;gap:6px;margin-bottom:10px;">
                  ${nextFour
                    .map(
                      (p) =>
                        `<span style="padding:6px 12px;border-radius:999px;background:rgba(252,201,52,0.16);border:1px solid rgba(252,201,52,0.4);color:#FCC934;font-weight:800;font-size:12.5px;">
                          ${esc(p.jersey ? `#${p.jersey} ${p.name}` : p.name)} (${Number(state.counts?.[playerKey(p)] || 0)}x)
                        </span>`
                    )
                    .join('')}
                </div>
                <button type="button" id="w32-cap-assign4" style="width:100%;padding:10px 14px;border-radius:999px;border:none;background:#FCC934;color:#0A101A;font-weight:900;cursor:pointer;">
                  Assign Recommended ${nextFour.length} Captains for "${esc(game.title || 'Today’s Game')}"
                </button>`
          }
        </div>

        <div style="background:rgba(15,23,42,0.75);border:1px solid rgba(255,255,255,0.12);border-radius:22px;padding:14px;">
          <div style="font-size:11px;font-weight:800;color:#38BDF8;text-transform:uppercase;letter-spacing:0.08em;margin-bottom:8px;">
            FULL ROSTER CAPTAIN TURN LEDGER (${roster.length} PLAYERS)
          </div>
          ${
            sorted.length === 0
              ? '<div style="font-size:12.5px;color:#64748B;">0 roster players loaded — counts initialize strictly at 0.</div>'
              : sorted
                  .map((p) => {
                    const k = playerKey(p);
                    const cnt = Number(state.counts?.[k] || 0);
                    const last = state.lastGame?.[k] || 'Never';
                    return `
                      <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;padding:8px 0;border-bottom:1px solid rgba(255,255,255,0.06);">
                        <div>
                          <div style="font-size:13.5px;font-weight:800;color:#F8FAFC;">${esc(
                            p.jersey ? `#${p.jersey} ${p.name}` : p.name
                          )} <span style="color:#94A3B8;font-size:11.5px;">(${esc(p.position || 'ATH')})</span></div>
                          <div style="font-size:11px;color:#94A3B8;">Last Captain: ${esc(last)}</div>
                        </div>
                        <div style="display:flex;align-items:center;gap:6px;">
                          <button type="button" class="w32-cap-dec" data-k="${esc(k)}" style="width:30px;height:30px;border-radius:999px;border:1px solid rgba(255,255,255,0.18);background:#0F172A;color:#fff;font-weight:900;cursor:pointer;">−</button>
                          <span style="min-width:34px;text-align:center;font-weight:900;color:${cnt > 0 ? '#50E39A' : '#94A3B8'};">${cnt}</span>
                          <button type="button" class="w32-cap-inc" data-k="${esc(k)}" style="width:30px;height:30px;border-radius:999px;border:none;background:#50E39A;color:#08121E;font-weight:900;cursor:pointer;">+</button>
                        </div>
                      </div>`;
                  })
                  .join('')
          }
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button type="button" id="w32-cap-csv" style="flex:1;padding:10px 14px;border-radius:999px;border:none;background:#38BDF8;color:#08111D;font-weight:900;cursor:pointer;">
            Export Captain Fairness .CSV
          </button>
          <button type="button" id="w32-cap-reset" style="padding:10px 16px;border-radius:999px;border:1px solid rgba(248,113,113,0.4);background:transparent;color:#FCA5A5;font-weight:800;cursor:pointer;">
            Reset All to 0
          </button>
        </div>
      </div>
    `;

    body.querySelector('#w32-cap-assign4')?.addEventListener('click', () => {
      const label = `${game.title || 'Game'} (${new Date().toLocaleDateString()})`;
      nextFour.forEach((p) => {
        const k = playerKey(p);
        state.counts[k] = Number(state.counts[k] || 0) + 1;
        state.lastGame[k] = label;
      });
      saveJson(KEY_CAPTAIN_ROTATION, state);
      showToast?.(`Logged coin-toss captain turn for ${nextFour.length} players!`);
      render();
    });

    body.querySelectorAll('.w32-cap-inc').forEach((b) => {
      b.addEventListener('click', () => {
        const k = b.getAttribute('data-k');
        state.counts[k] = Number(state.counts[k] || 0) + 1;
        state.lastGame[k] = `${game.title || 'Game'} (${new Date().toLocaleDateString()})`;
        saveJson(KEY_CAPTAIN_ROTATION, state);
        render();
      });
    });

    body.querySelectorAll('.w32-cap-dec').forEach((b) => {
      b.addEventListener('click', () => {
        const k = b.getAttribute('data-k');
        state.counts[k] = Math.max(0, Number(state.counts[k] || 0) - 1);
        saveJson(KEY_CAPTAIN_ROTATION, state);
        render();
      });
    });

    body.querySelector('#w32-cap-reset')?.addEventListener('click', () => {
      state.counts = {};
      state.lastGame = {};
      saveJson(KEY_CAPTAIN_ROTATION, state);
      render();
    });

    body.querySelector('#w32-cap-csv')?.addEventListener('click', () => {
      const rows = [['Side', 'Jersey', 'Name', 'Position', 'CaptainTurns', 'LastGame']];
      sorted.forEach((p) => {
        const k = playerKey(p);
        rows.push([p.side, p.jersey, p.name, p.position, Number(state.counts[k] || 0), state.lastGame[k] || '']);
      });
      downloadBlob(
        'captain_coin_toss_fairness.csv',
        'text/csv;charset=utf-8',
        rows.map((r) => r.map(csvCell).join(',')).join('\n')
      );
      showToast?.('Exported Captain Rotation Fairness .CSV!');
    });
  }

  render();
}

// ============================================================================
// 4. JERSEY DUPLICATE & ELIGIBLE-RECEIVER (50-79) NUMBER CONFLICT AUDITOR
// ============================================================================
const SKILL_POSITIONS_REQUIRING_ELIGIBLE_NUM = new Set([
  'QB',
  'RB',
  'FB',
  'HB',
  'TB',
  'WR',
  'TE',
  'SE',
  'FL',
  'SLOT',
  'H-BACK',
  'ATH',
]);

function auditSingleJersey(levelId, jerseyStr, positionStr) {
  const clean = String(jerseyStr || '').trim();
  if (!clean) return { ok: false, severity: 'warn', reason: 'Missing jersey number (# required for scorebook/MPR).' };
  const num = Number.parseInt(clean, 10);
  if (Number.isNaN(num) || num < 0 || num > 99) {
    return { ok: false, severity: 'error', reason: `Invalid jersey "${clean}" (must be 0–99; NFHS/NCAA examine 0/00 legality).` };
  }
  const isFlagOr7v7 =
    levelId === 'youth_flag' ||
    levelId === 'olympic_flag' ||
    levelId === 'passing_7v7' ||
    levelId === 'bayfl_flag' ||
    levelId === 'backyard';
  if (isFlagOr7v7) {
    return { ok: true, severity: 'ok', reason: 'All players are eligible receivers in Flag / 7v7 divisions.' };
  }
  const pos = String(positionStr || 'ATH').trim().toUpperCase();
  if (num >= 50 && num <= 79 && SKILL_POSITIONS_REQUIRING_ELIGIBLE_NUM.has(pos)) {
    const note =
      levelId === 'pro_nfl'
        ? `NFL Ineligible Number (#${num} is 50–79): Must report as Eligible to Referee prior to every snap!`
        : `Ineligible Receiver Lockout (#${num} is 50–79 at ${pos}): Illegal Touching / Illegal Numbering under NFHS, NCAA & Youth Tackle rules!`;
    return { ok: false, severity: 'error', reason: note };
  }
  return { ok: true, severity: 'ok', reason: `#${num} (${pos}) is legal & eligible.` };
}

function openJerseyConflictAuditorModal(ctx) {
  const { openModal, getGame, getRoster } = ctx;
  const game = getGame();
  const roster = getRoster() || [];
  const lvl = getLevelById(game.levelId || 'youth_tackle');

  const body = openModal(
    'Jersey Duplicate & 50–79 Eligible Number Auditor',
    `Active Rulebook: ${lvl.fullName} • Pre-Game Roster Legality Check`
  );
  if (!body) return;

  const bySideJersey = new Map();
  roster.forEach((p) => {
    const j = String(p.jersey || '').trim();
    if (!j) return;
    const key = `${p.side || 'home'}_${j}`;
    if (!bySideJersey.has(key)) bySideJersey.set(key, []);
    bySideJersey.get(key).push(p);
  });

  const findings = [];
  bySideJersey.forEach((players, key) => {
    if (players.length > 1) {
      const sideLabel = key.startsWith('away_') ? game.awayName || 'Away' : game.homeName || 'Home';
      findings.push({
        type: 'DUPLICATE JERSEY',
        color: '#F87171',
        text: `${sideLabel} #${players[0].jersey} assigned to ${players.length} players: ${players.map((x) => x.name).join(', ')}`,
      });
    }
  });

  roster.forEach((p) => {
    const res = auditSingleJersey(game.levelId, p.jersey, p.position);
    if (!res.ok) {
      const sideLabel = p.side === 'away' ? game.awayName || 'Away' : game.homeName || 'Home';
      findings.push({
        type: res.severity === 'error' ? '50–79 / NUMBER CONFLICT' : 'MISSING NUMBER',
        color: res.severity === 'error' ? '#FB923C' : '#FCC934',
        text: `${sideLabel} ${p.name} (${p.position || 'ATH'}): ${res.reason}`,
      });
    }
  });

  body.innerHTML = `
    <div style="display:flex;flex-direction:column;gap:12px;">
      <div style="background:rgba(15,23,42,0.82);border:1px solid rgba(255,255,255,0.12);border-radius:22px;padding:14px;">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
          <span style="font-size:11px;font-weight:900;color:#FCC934;letter-spacing:0.08em;text-transform:uppercase;">
            ACTIVE ROSTER AUDIT (${roster.length} PLAYERS SCANNED)
          </span>
          <span style="padding:4px 10px;border-radius:999px;font-size:11px;font-weight:900;background:${
            findings.length === 0 ? 'rgba(80,227,154,0.16)' : 'rgba(248,113,113,0.18)'
          };color:${findings.length === 0 ? '#50E39A' : '#FCA5A5'};">
            ${findings.length === 0 ? '0 CONFLICTS' : `${findings.length} ALERTS`}
          </span>
        </div>
        ${
          roster.length === 0
            ? '<div style="font-size:13px;color:#94A3B8;">No roster players loaded yet. Use the quick number tester below or load a team roster to scan duplicates and 50–79 offensive numbering lockouts.</div>'
            : findings.length === 0
            ? '<div style="font-size:13px;color:#50E39A;font-weight:700;">All loaded players have unique jersey numbers and legal eligible-receiver numbering for this division.</div>'
            : findings
                .map(
                  (f) => `
                <div style="padding:9px 11px;margin-top:6px;border-radius:14px;background:rgba(9,15,26,0.9);border-left:4px solid ${f.color};">
                  <div style="font-size:10.5px;font-weight:900;color:${f.color};">${esc(f.type)}</div>
                  <div style="font-size:12.5px;color:#E2E8F0;margin-top:2px;">${esc(f.text)}</div>
                </div>`
                )
                .join('')
        }
      </div>

      <div style="background:rgba(15,23,42,0.75);border:1px solid rgba(255,255,255,0.12);border-radius:22px;padding:14px;">
        <div style="font-size:11px;font-weight:800;color:#38BDF8;text-transform:uppercase;letter-spacing:0.08em;margin-bottom:8px;">
          INSTANT JERSEY & POSITION LEGALITY TESTER
        </div>
        <div style="display:grid;grid-template-columns:1fr 1fr auto;gap:8px;align-items:center;">
          <input id="w32-jtest-num" type="number" min="0" max="99" placeholder="Jersey # (e.g. 68)" style="padding:9px 11px;border-radius:12px;background:#0B1320;color:#fff;border:1px solid rgba(255,255,255,0.15);" />
          <select id="w32-jtest-pos" style="padding:9px 11px;border-radius:12px;background:#0B1320;color:#fff;border:1px solid rgba(255,255,255,0.15);">
            ${['WR', 'TE', 'RB', 'QB', 'OL', 'C', 'G', 'T', 'DL', 'LB', 'DB', 'K/P'].map((p) => `<option value="${p}">${p}</option>`).join('')}
          </select>
          <button type="button" id="w32-jtest-btn" style="padding:9px 16px;border-radius:999px;border:none;background:#FCC934;color:#0A101A;font-weight:900;cursor:pointer;">
            Check
          </button>
        </div>
        <div id="w32-jtest-out" style="margin-top:9px;font-size:12.5px;color:#94A3B8;">
          Rule reminder: Offensive numbers <strong>50–79</strong> are ineligible receivers by number in NFHS, NCAA & Youth Tackle (at least 5 offensive linemen on LOS, max 4 in backfield).
        </div>
      </div>
    </div>
  `;

  body.querySelector('#w32-jtest-btn')?.addEventListener('click', () => {
    const j = body.querySelector('#w32-jtest-num')?.value;
    const pos = body.querySelector('#w32-jtest-pos')?.value;
    const res = auditSingleJersey(game.levelId, j, pos);
    const out = body.querySelector('#w32-jtest-out');
    if (out) {
      out.style.color = res.ok ? '#50E39A' : '#FCA5A5';
      out.style.fontWeight = '700';
      out.textContent = res.reason;
    }
  });
}

// ============================================================================
// 5. PARENT DIVISION RULES ONE-PAGER .PNG GENERATOR (1080×1350)
// ============================================================================
function renderParentDivisionOnePagerPng(lvl, teamAccent = '#FCC934') {
  const canvas = document.createElement('canvas');
  canvas.width = 1080;
  canvas.height = 1350;
  const ctx = canvas.getContext('2d');

  const bg = ctx.createLinearGradient(0, 0, 1080, 1350);
  bg.addColorStop(0, '#070C14');
  bg.addColorStop(0.5, '#101D30');
  bg.addColorStop(1, '#080F1A');
  ctx.fillStyle = bg;
  ctx.fillRect(0, 0, 1080, 1350);

  ctx.fillStyle = teamAccent;
  roundRectPath(ctx, 56, 52, 968, 12, 6);
  ctx.fill();

  roundRectPath(ctx, 56, 84, 968, 196, 34);
  ctx.fillStyle = 'rgba(19, 31, 48, 0.95)';
  ctx.fill();
  ctx.strokeStyle = 'rgba(255,255,255,0.16)';
  ctx.lineWidth = 2;
  ctx.stroke();

  ctx.fillStyle = '#FCC934';
  ctx.font = 'bold 22px sans-serif';
  ctx.fillText('FAMILY & PARENT GAMEDAY DIVISION CHEAT-SHEET', 90, 132);

  ctx.fillStyle = '#FFFFFF';
  ctx.font = 'bold 46px sans-serif';
  ctx.fillText(String(lvl.fullName || lvl.shortName).slice(0, 34), 90, 194);

  ctx.fillStyle = '#38BDF8';
  ctx.font = 'bold 24px sans-serif';
  ctx.fillText(String(lvl.subLabel || 'Official Sideline Rulebook Summary').slice(0, 56), 90, 240);

  const tiles = [
    {
      k: 'GAME CLOCK & PERIODS',
      v: `${lvl.totalPeriods || 4} × ${lvl.periodMinutes || 10} Min ${lvl.periodType || 'Quarter'}s`,
    },
    {
      k: 'FIELD LENGTH & 1ST DOWN',
      v: `${lvl.fieldLength || 100}-Yd Field • ${
        lvl.firstDownMode === 'midfield' ? 'Midfield 1st Down' : lvl.firstDownMode === 'yards_15' ? '15 Yds to Gain' : '10 Yds to Gain'
      }`,
    },
    {
      k: 'TIMEOUTS PER HALF',
      v: `${lvl.timeoutsPerHalf ?? 3} Timeouts / Half`,
    },
    {
      k: 'MERCY RUNNING CLOCK',
      v: lvl.mercyDiff > 0 ? `${lvl.mercyDiff}+ Pt Lead Triggers Running Clock` : 'Standard Regulation Clock',
    },
  ];

  tiles.forEach((t, idx) => {
    const col = idx % 2;
    const row = Math.floor(idx / 2);
    const x = 56 + col * 494;
    const y = 306 + row * 144;
    roundRectPath(ctx, x, y, 474, 126, 26);
    ctx.fillStyle = 'rgba(15, 25, 39, 0.92)';
    ctx.fill();
    ctx.strokeStyle = 'rgba(255,255,255,0.12)';
    ctx.stroke();

    ctx.fillStyle = '#94A3B8';
    ctx.font = 'bold 19px sans-serif';
    ctx.fillText(t.k, x + 28, y + 44);

    ctx.fillStyle = '#50E39A';
    ctx.font = 'bold 26px sans-serif';
    ctx.fillText(t.v.slice(0, 30), x + 28, y + 88);
  });

  // PAT & Scoring Box
  roundRectPath(ctx, 56, 608, 968, 178, 28);
  ctx.fillStyle = 'rgba(18, 29, 44, 0.94)';
  ctx.fill();
  ctx.strokeStyle = 'rgba(56,189,248,0.32)';
  ctx.stroke();

  ctx.fillStyle = '#38BDF8';
  ctx.font = 'bold 22px sans-serif';
  ctx.fillText('SCORING & EXTRA-POINT (PAT) VALUES', 88, 652);

  const patSummary = (lvl.patChoices || [])
    .filter((p) => p.points > 0)
    .map((p) => p.label)
    .slice(0, 4)
    .join('   •   ');
  ctx.fillStyle = '#F8FAFC';
  ctx.font = 'bold 24px sans-serif';
  wrapCanvasText(ctx, `Touchdown = 6 Pts   •   ${patSummary || '+1 / +2 Conversion Options'}`, 88, 698, 904, 36, 2);

  // Overtime + Family Notes Box
  roundRectPath(ctx, 56, 810, 968, 452, 32);
  ctx.fillStyle = 'rgba(16, 26, 40, 0.95)';
  ctx.fill();
  ctx.strokeStyle = 'rgba(252,201,52,0.32)';
  ctx.stroke();

  ctx.fillStyle = '#FCC934';
  ctx.font = 'bold 22px sans-serif';
  ctx.fillText(`OVERTIME & KEY DIVISION RULES (${(lvl.otTitle || 'Overtime').toUpperCase()})`, 88, 856);

  ctx.fillStyle = '#E2E8F0';
  ctx.font = '24px sans-serif';
  let curY = wrapCanvasText(ctx, lvl.otSummary || 'Standard division overtime procedure.', 88, 898, 900, 34, 2);
  curY += 18;

  const notes = (lvl.familyNotes || []).slice(0, 4);
  notes.forEach((n) => {
    ctx.fillStyle = '#50E39A';
    ctx.font = 'bold 24px sans-serif';
    ctx.fillText('•', 88, curY);
    ctx.fillStyle = '#F1F5F9';
    ctx.font = '23px sans-serif';
    curY = wrapCanvasText(ctx, n, 114, curY, 874, 33, 2) + 12;
  });

  ctx.fillStyle = '#64748B';
  ctx.font = 'bold 20px sans-serif';
  ctx.fillText('Generated by Sideline Family • Share directly to your Team Parent Group Chat', 56, 1308);

  downloadCanvasPng(canvas, `parent_rules_${lvl.id}.png`);
}

function openParentDivisionOnePagerModal(ctx) {
  const { openModal, getGame, showToast } = ctx;
  const game = getGame();
  let selectedId = game.levelId || 'youth_flag';

  const body = openModal(
    'Parent Division Rules One-Pager (.PNG)',
    'Auto-Builds a 1080×1350 Gameday Cheat-Sheet from Any BAYFL or National Division'
  );
  if (!body) return;

  function render() {
    const lvl = getLevelById(selectedId);
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        <div style="background:rgba(15,23,42,0.8);border:1px solid rgba(255,255,255,0.12);border-radius:22px;padding:14px;">
          <div style="font-size:11px;font-weight:800;color:#FCC934;letter-spacing:0.08em;text-transform:uppercase;margin-bottom:6px;">
            SELECT ACTIVE DIVISION RULEBOOK
          </div>
          <select id="w32-onep-lvl" style="width:100%;padding:10px 12px;border-radius:12px;background:#0B1320;color:#fff;font-weight:700;border:1px solid rgba(255,255,255,0.16);">
            ${FOOTBALL_LEVELS.map(
              (l) => `<option value="${esc(l.id)}" ${l.id === selectedId ? 'selected' : ''}>${esc(l.fullName)}</option>`
            ).join('')}
          </select>
        </div>

        <div style="background:rgba(15,23,42,0.82);border:1px solid rgba(56,189,248,0.28);border-radius:22px;padding:15px;display:flex;flex-direction:column;gap:8px;">
          <div style="font-size:16px;font-weight:900;color:#F8FAFC;">${esc(lvl.fullName)}</div>
          <div style="font-size:12px;font-weight:700;color:#38BDF8;">${esc(lvl.subLabel || '')}</div>
          <div style="display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:8px;margin-top:4px;">
            <div style="padding:10px;border-radius:14px;background:#0B1320;">
              <div style="font-size:10px;color:#94A3B8;font-weight:800;">PERIODS & CLOCK</div>
              <div style="font-size:13.5px;color:#50E39A;font-weight:800;">${lvl.totalPeriods} × ${lvl.periodMinutes}m ${esc(lvl.periodType)}s</div>
            </div>
            <div style="padding:10px;border-radius:14px;background:#0B1320;">
              <div style="font-size:10px;color:#94A3B8;font-weight:800;">FIELD & TIMEOUTS</div>
              <div style="font-size:13.5px;color:#50E39A;font-weight:800;">${lvl.fieldLength} Yds • ${lvl.timeoutsPerHalf} TO/Half</div>
            </div>
            <div style="padding:10px;border-radius:14px;background:#0B1320;">
              <div style="font-size:10px;color:#94A3B8;font-weight:800;">MERCY RULE</div>
              <div style="font-size:13.5px;color:#FCC934;font-weight:800;">${lvl.mercyDiff > 0 ? `${lvl.mercyDiff}+ Pts Running Clock` : 'Standard Clock'}</div>
            </div>
            <div style="padding:10px;border-radius:14px;background:#0B1320;">
              <div style="font-size:10px;color:#94A3B8;font-weight:800;">OVERTIME</div>
              <div style="font-size:13px;color:#F8FAFC;font-weight:800;">${esc(lvl.otTitle || 'Standard OT')}</div>
            </div>
          </div>
          <ul style="margin:6px 0 0 18px;padding:0;color:#CBD5E1;font-size:12.5px;line-height:1.45;">
            ${(lvl.familyNotes || []).slice(0, 4).map((n) => `<li>${esc(n)}</li>`).join('')}
          </ul>
        </div>

        <button type="button" id="w32-onep-export" style="padding:12px 18px;border-radius:999px;border:none;background:#FCC934;color:#0A101A;font-weight:900;cursor:pointer;">
          Download 1080×1350 Parent Rules One-Pager .PNG
        </button>
      </div>
    `;

    body.querySelector('#w32-onep-lvl')?.addEventListener('change', (e) => {
      selectedId = e.target.value;
      render();
    });

    body.querySelector('#w32-onep-export')?.addEventListener('click', () => {
      renderParentDivisionOnePagerPng(lvl, game.homeColor || '#FCC934');
      showToast?.(`Exported ${lvl.shortName} Parent Rules One-Pager .PNG!`);
    });
  }

  render();
}

// ============================================================================
// 6. PRACTICE EFFORT & SPORTSMANSHIP HELMET-STICKER BOARD
// ============================================================================
function openHelmetStickerBoardModal(ctx) {
  const { openModal, getRoster, showToast } = ctx;
  const roster = getRoster() || [];
  const store = loadJson(KEY_HELMET_STICKERS, {});

  const body = openModal(
    'Practice Effort & Sportsmanship Helmet-Sticker Board',
    'Youth Motivation Ledger • Effort, Teamwork, Sportsmanship & Smart Execution (Starts at 0)'
  );
  if (!body) return;

  function totalFor(k) {
    const rec = store[k] || {};
    return STICKER_TYPES.reduce((s, t) => s + Math.max(0, Number(rec[t.id] || 0)), 0);
  }

  function render() {
    body.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:12px;">
        ${
          roster.length === 0
            ? `<div style="padding:16px;border-radius:22px;background:rgba(15,23,42,0.8);border:1px solid rgba(255,255,255,0.12);color:#94A3B8;font-size:13px;">
                0 roster players loaded. Add players in <strong>Family & Pro Rosters</strong> to award practice effort & sportsmanship helmet decals (all counts initialize at 0).
               </div>`
            : roster
                .map((p) => {
                  const k = playerKey(p);
                  const rec = store[k] || {};
                  const tot = totalFor(k);
                  return `
                    <div style="background:rgba(15,23,42,0.8);border:1px solid rgba(255,255,255,0.12);border-radius:22px;padding:13px;">
                      <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
                        <div style="font-size:14px;font-weight:900;color:#F8FAFC;">
                          ${esc(p.jersey ? `#${p.jersey} ${p.name}` : p.name)}
                          <span style="font-size:11.5px;color:#94A3B8;">(${esc(p.position || 'ATH')})</span>
                        </div>
                        <span style="padding:4px 11px;border-radius:999px;background:rgba(252,201,52,0.16);color:#FCC934;font-weight:900;font-size:12px;">
                          ★ ${tot} Decals
                        </span>
                      </div>
                      <div style="display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:7px;">
                        ${STICKER_TYPES.map((st) => {
                          const cnt = Math.max(0, Number(rec[st.id] || 0));
                          return `
                            <div style="display:flex;align-items:center;justify-content:space-between;padding:6px 9px;border-radius:12px;background:#0B1320;border:1px solid rgba(255,255,255,0.08);">
                              <span style="font-size:11.5px;font-weight:800;color:${st.color};">${esc(st.label)}</span>
                              <div style="display:flex;align-items:center;gap:5px;">
                                <button type="button" class="w32-stk-btn" data-k="${esc(k)}" data-t="${esc(st.id)}" data-d="-1" style="width:24px;height:24px;border-radius:999px;border:1px solid rgba(255,255,255,0.18);background:transparent;color:#fff;cursor:pointer;">−</button>
                                <span style="min-width:20px;text-align:center;font-weight:900;font-size:12.5px;color:#fff;">${cnt}</span>
                                <button type="button" class="w32-stk-btn" data-k="${esc(k)}" data-t="${esc(st.id)}" data-d="1" style="width:24px;height:24px;border-radius:999px;border:none;background:${st.color};color:#09111C;font-weight:900;cursor:pointer;">+</button>
                              </div>
                            </div>`;
                        }).join('')}
                      </div>
                    </div>`;
                })
                .join('')
        }

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button type="button" id="w32-stk-csv" style="flex:1;padding:10px 14px;border-radius:999px;border:none;background:#FCC934;color:#0A101A;font-weight:900;cursor:pointer;">
            Export Helmet-Sticker Board .CSV
          </button>
          <button type="button" id="w32-stk-reset" style="padding:10px 16px;border-radius:999px;border:1px solid rgba(248,113,113,0.4);background:transparent;color:#FCA5A5;font-weight:800;cursor:pointer;">
            Reset All to 0
          </button>
        </div>
      </div>
    `;

    body.querySelectorAll('.w32-stk-btn').forEach((btn) => {
      btn.addEventListener('click', () => {
        const k = btn.getAttribute('data-k');
        const t = btn.getAttribute('data-t');
        const d = Number(btn.getAttribute('data-d') || 0);
        if (!store[k]) store[k] = {};
        store[k][t] = Math.max(0, Number(store[k][t] || 0) + d);
        saveJson(KEY_HELMET_STICKERS, store);
        render();
      });
    });

    body.querySelector('#w32-stk-reset')?.addEventListener('click', () => {
      Object.keys(store).forEach((k) => delete store[k]);
      saveJson(KEY_HELMET_STICKERS, store);
      render();
    });

    body.querySelector('#w32-stk-csv')?.addEventListener('click', () => {
      const rows = [['Name', 'Jersey', 'Position', 'Effort', 'Teamwork', 'Sportsmanship', 'SmartExecution', 'TotalDecals']];
      roster.forEach((p) => {
        const k = playerKey(p);
        const rec = store[k] || {};
        rows.push([
          p.name,
          p.jersey,
          p.position,
          Number(rec.effort || 0),
          Number(rec.teamwork || 0),
          Number(rec.sportsmanship || 0),
          Number(rec.execution || 0),
          totalFor(k),
        ]);
      });
      downloadBlob(
        'helmet_sticker_effort_board.csv',
        'text/csv;charset=utf-8',
        rows.map((r) => r.map(csvCell).join(',')).join('\n')
      );
      showToast?.('Exported Helmet-Sticker Board .CSV!');
    });
  }

  render();
}

export function initWave32YouthAthleteDevSuite(ctx) {
  const bind = (id, fn) => {
    const el = document.getElementById(id);
    if (el) el.addEventListener('click', () => fn(ctx));
  };

  bind('oach-open-progress-card', openCoachProgressCardModal);
  bind('oach-open-mastery-passport', openPositionMasteryPassportModal);
  bind('oach-open-captain-fairness', openCaptainFairnessModal);
  bind('oach-open-jersey-auditor', openJerseyConflictAuditorModal);
  bind('oach-open-parent-rules-png', openParentDivisionOnePagerModal);
  bind('oach-open-helmet-stickers', openHelmetStickerBoardModal);
}
