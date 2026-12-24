// Wave 10 (v4.6.0): 2027 Season Rollover, BAYFL Live Rule-Override Editor, Offseason Progression,
// Live Injury & Transactions Wire, 2027 NFL Draft Order & Bubble Tracker, Practice Airhorn Script Timer,
// and Game-Day Volunteer & Chain-Crew Duty Sheet.
// Strictly 100% real live feeds or user-entered records — ZERO artificial or pre-filled fallback numbers.

const RULE_OVERRIDES_KEY = 'sideline_rule_overrides_2027_v1';
const SEASON_VAULTS_KEY = 'sideline_season_vaults_v1';
const ACTIVE_SEASON_YEAR_KEY = 'sideline_active_season_year_v1';
const OFFSEASON_LOG_KEY = 'sideline_offseason_progression_v1';
const PRACTICE_SCRIPT_KEY = 'sideline_practice_script_v1';
const VOLUNTEER_DUTY_KEY = 'sideline_volunteer_duties_v1';

const DEFAULT_DUTY_STATIONS = [
  { slotId: 'chain_hl', station: 'Chain Crew — Head Linesman Clip' },
  { slotId: 'chain_rear', station: 'Chain Crew — Rear Rod' },
  { slotId: 'chain_box', station: 'Chain Crew — Down Marker Box' },
  { slotId: 'mpr_spotter', station: 'MPR Minimum-Play Spotter' },
  { slotId: 'clock_op', station: 'Game Clock / Scorekeeper' },
  { slotId: 'film_tripod', station: 'Sideline Film / Tripod' },
  { slotId: 'hydration', station: 'Halftime Hydration & Equipment' },
];

const NEXT_DIVISION_ROLLOVER_MAP = {
  bayfl_flag: 'bayfl_mighty_jv',
  bayfl_mighty_jv: 'bayfl_mighty_varsity',
  bayfl_mighty_varsity: 'bayfl_mites_jv',
  bayfl_mites_jv: 'bayfl_mites_varsity',
  bayfl_mites_varsity: 'bayfl_midgets_jv',
  bayfl_midgets_jv: 'bayfl_midgets_varsity',
  bayfl_midgets_varsity: 'youth_14u',
  youth_flag: 'youth_8u',
  youth_8u: 'youth_10u',
  youth_10u: 'youth_12u',
  youth_12u: 'youth_14u',
  youth_14u: 'hs_nfhs',
};

function esc(val) {
  return String(val ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function readJson(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return fallback;
    const parsed = JSON.parse(raw);
    return parsed ?? fallback;
  } catch {
    return fallback;
  }
}

function writeJson(key, val) {
  try {
    localStorage.setItem(key, JSON.stringify(val));
  } catch {
    // ignore storage quota errors
  }
}

function downloadTextFile(content, mimeType, filename) {
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1500);
}

export function getActiveSeasonYear() {
  try {
    return localStorage.getItem(ACTIVE_SEASON_YEAR_KEY) || '2026';
  } catch {
    return '2026';
  }
}

export function setActiveSeasonYear(yearStr) {
  try {
    localStorage.setItem(ACTIVE_SEASON_YEAR_KEY, String(yearStr || '2027').trim());
  } catch {
    // ignore
  }
}

// ============================================================================
// 1. 2027 BAYFL BYLAWS & 19-DIVISION LIVE RULE-OVERRIDE EDITOR
// ============================================================================

export function getRuleOverridesMap() {
  const obj = readJson(RULE_OVERRIDES_KEY, {});
  return obj && typeof obj === 'object' ? obj : {};
}

export function getDivisionRuleOverride(levelId) {
  const map = getRuleOverridesMap();
  return map[levelId] || null;
}

export function applyRuleOverrideToPreset(basePreset) {
  if (!basePreset || !basePreset.id) return basePreset;
  const ov = getDivisionRuleOverride(basePreset.id);
  if (!ov) return basePreset;
  const clone = { ...basePreset };
  if (Number(ov.periodMinutes) > 0) {
    clone.periodMinutes = Number(ov.periodMinutes);
    clone.periodSeconds = Math.round(Number(ov.periodMinutes) * 60);
  }
  if (Number(ov.playClockSec) > 0 && Array.isArray(clone.playClockPresets) && clone.playClockPresets.length > 0) {
    clone.playClockPresets = [
      {
        label: `${Math.round(Number(ov.playClockSec))}s Play Clock`,
        seconds: Math.round(Number(ov.playClockSec)),
        tenths: false,
      },
      ...clone.playClockPresets.slice(1),
    ];
  }
  if (Number(ov.minPlaysPerPlayer) >= 0 && ov.minPlaysPerPlayer !== '') {
    clone.minPlaysOverride = Math.round(Number(ov.minPlaysPerPlayer));
  }
  if (Number(ov.mercyDiffPts) > 0) {
    clone.mercyDiff = Math.round(Number(ov.mercyDiffPts));
  }
  if (ov.seasonTag) {
    clone.subLabel = `${ov.seasonTag} • ${clone.subLabel || ''}`.replace(/\s+•\s+$/, '');
  }
  const extraNotes = [];
  if (ov.weightAndAgeNote) extraNotes.push(`[${ov.seasonTag || '2027'} Eligibility/Ball] ${ov.weightAndAgeNote}`);
  if (ov.customRuleSummary) extraNotes.push(`[${ov.seasonTag || '2027'} Rule Override] ${ov.customRuleSummary}`);
  if (extraNotes.length > 0) {
    clone.familyNotes = [...extraNotes, ...(Array.isArray(clone.familyNotes) ? clone.familyNotes : [])];
  }
  return clone;
}

export function openRuleOverrideEditorModal(currentLevelId, presetsList, openModal, onApplied) {
  let selectedLevel = currentLevelId || (presetsList?.[0]?.id ?? 'bayfl_mites_varsity');

  const renderModal = () => {
    const preset = (presetsList || []).find((p) => p.id === selectedLevel) || presetsList?.[0] || {
      id: selectedLevel,
      name: selectedLevel,
      periodMinutes: 8,
    };
    const allMap = getRuleOverridesMap();
    const ov = allMap[selectedLevel] || {};
    const defaultMin = preset.periodMinutes || (preset.periodSeconds ? Math.round(preset.periodSeconds / 60) : 8);
    const defaultPlayClk = preset.playClocks?.[0]?.seconds || 45;

    const html = `
      <div class="oa-modal-section">
        <div class="pro-hub-row-between" style="flex-wrap:wrap;gap:8px;margin-bottom:12px;">
          <div>
            <div style="font-size:0.74rem;letter-spacing:0.09em;text-transform:uppercase;color:#fcc934;font-weight:800;">
              2027 SEASON BYLAWS &amp; RULE OVERRIDES
            </div>
            <div style="font-size:0.84rem;color:var(--text-muted);margin-top:2px;">
              Customize quarter length, play clock, MPR, weight/age cutoffs, or mercy rules per division without waiting for an app rebuild.
            </div>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <button type="button" id="btn-export-rules-json" class="photo-glass-btn photo-glass-btn--gold">Export .JSON</button>
            <button type="button" id="btn-import-rules-json" class="photo-glass-btn">Import .JSON</button>
          </div>
        </div>

        <label class="field-label" for="sel-rule-ov-level">Division / Rulebook</label>
        <select id="sel-rule-ov-level" class="text-input" style="margin-bottom:12px;">
          ${(presetsList || [])
            .map((p) => {
              const hasOv = Boolean(allMap[p.id]);
              return `<option value="${esc(p.id)}" ${p.id === selectedLevel ? 'selected' : ''}>${esc(p.name || p.shortName || p.id)}${hasOv ? ' ★ OVERRIDE ACTIVE' : ''}</option>`;
            })
            .join('')}
        </select>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(135px,1fr));gap:10px;margin-bottom:10px;">
          <div>
            <label class="field-label" for="inp-ov-season">Season Tag</label>
            <input id="inp-ov-season" type="text" class="text-input" placeholder="e.g. 2027 BAYFL" value="${esc(ov.seasonTag || '')}" />
          </div>
          <div>
            <label class="field-label" for="inp-ov-qtr-min">Period Mins (Base: ${defaultMin}m)</label>
            <input id="inp-ov-qtr-min" type="number" min="1" max="60" class="text-input" placeholder="${defaultMin}" value="${esc(ov.periodMinutes ?? '')}" />
          </div>
          <div>
            <label class="field-label" for="inp-ov-play-clk">Play Clock Sec (${defaultPlayClk}s)</label>
            <input id="inp-ov-play-clk" type="number" min="4" max="90" class="text-input" placeholder="${defaultPlayClk}" value="${esc(ov.playClockSec ?? '')}" />
          </div>
          <div>
            <label class="field-label" for="inp-ov-mpr">Min Plays / Player (MPR)</label>
            <input id="inp-ov-mpr" type="number" min="0" max="40" class="text-input" placeholder="e.g. 6" value="${esc(ov.minPlaysPerPlayer ?? '')}" />
          </div>
          <div>
            <label class="field-label" for="inp-ov-mercy">Running-Clock Mercy Pts</label>
            <input id="inp-ov-mercy" type="number" min="0" max="60" class="text-input" placeholder="e.g. 24" value="${esc(ov.mercyDiffPts ?? '')}" />
          </div>
        </div>

        <label class="field-label" for="inp-ov-weight">2027 Age Cutoff / Ball-Carrier Weight / Ball Spec Note</label>
        <input id="inp-ov-weight" type="text" class="text-input" style="margin-bottom:10px;" placeholder="e.g. May not turn 11 prior to July 1, 2027 • Wilson K-2" value="${esc(ov.weightAndAgeNote || '')}" />

        <label class="field-label" for="inp-ov-notes">Custom Overtime / Blitzing / Special Bylaw Notes</label>
        <textarea id="inp-ov-notes" rows="3" class="text-input" style="margin-bottom:12px;" placeholder="Enter updated 2027 league rules, blitz restrictions, or playoff tiebreakers...">${esc(ov.customRuleSummary || '')}</textarea>

        <div style="display:flex;gap:8px;flex-wrap:wrap;justify-content:space-between;">
          <button type="button" id="btn-save-rule-ov" class="primary-btn">Save &amp; Apply Override</button>
          ${
            allMap[selectedLevel]
              ? `<button type="button" id="btn-clear-rule-ov" class="secondary-btn">Reset Division to Default</button>`
              : ''
          }
        </div>
      </div>
    `;

    openModal('2027 Bylaws & Rule-Override Editor', html);

    document.getElementById('sel-rule-ov-level')?.addEventListener('change', (e) => {
      selectedLevel = e.target.value;
      renderModal();
    });

    document.getElementById('btn-save-rule-ov')?.addEventListener('click', () => {
      const nextMap = getRuleOverridesMap();
      const record = {
        levelId: selectedLevel,
        seasonTag: document.getElementById('inp-ov-season')?.value.trim() || '',
        periodMinutes: document.getElementById('inp-ov-qtr-min')?.value.trim() || '',
        playClockSec: document.getElementById('inp-ov-play-clk')?.value.trim() || '',
        minPlaysPerPlayer: document.getElementById('inp-ov-mpr')?.value.trim() || '',
        mercyDiffPts: document.getElementById('inp-ov-mercy')?.value.trim() || '',
        weightAndAgeNote: document.getElementById('inp-ov-weight')?.value.trim() || '',
        customRuleSummary: document.getElementById('inp-ov-notes')?.value.trim() || '',
        updatedAt: new Date().toISOString(),
      };
      nextMap[selectedLevel] = record;
      writeJson(RULE_OVERRIDES_KEY, nextMap);
      if (typeof onApplied === 'function') onApplied(selectedLevel, record);
      renderModal();
    });

    document.getElementById('btn-clear-rule-ov')?.addEventListener('click', () => {
      const nextMap = getRuleOverridesMap();
      delete nextMap[selectedLevel];
      writeJson(RULE_OVERRIDES_KEY, nextMap);
      if (typeof onApplied === 'function') onApplied(selectedLevel, null);
      renderModal();
    });

    document.getElementById('btn-export-rules-json')?.addEventListener('click', () => {
      const payload = {
        schema: 'sideline-family-rule-overrides-v1',
        exportedAt: new Date().toISOString(),
        overrides: getRuleOverridesMap(),
      };
      downloadTextFile(
        JSON.stringify(payload, null, 2),
        'application/json;charset=utf-8',
        `SidelineFamily-LeagueRules-${getActiveSeasonYear()}.json`
      );
    });

    document.getElementById('btn-import-rules-json')?.addEventListener('click', () => {
      const inp = document.createElement('input');
      inp.type = 'file';
      inp.accept = '.json,application/json';
      inp.addEventListener('change', () => {
        const f = inp.files?.[0];
        if (!f) return;
        const reader = new FileReader();
        reader.onload = () => {
          try {
            const parsed = JSON.parse(String(reader.result || '{}'));
            const incoming = parsed?.overrides && typeof parsed.overrides === 'object' ? parsed.overrides : parsed;
            if (incoming && typeof incoming === 'object') {
              const merged = { ...getRuleOverridesMap(), ...incoming };
              writeJson(RULE_OVERRIDES_KEY, merged);
              if (typeof onApplied === 'function') onApplied(selectedLevel, merged[selectedLevel] || null);
              renderModal();
            }
          } catch {
            // invalid json ignored cleanly
          }
        };
        reader.readAsDataURL ? reader.readAsText(f) : null;
      });
      inp.click();
    });
  };

  renderModal();
}

// ============================================================================
// 2. 1-TAP 2026 -> 2027 SEASON ARCHIVE & ROSTER AGE-UP WIZARD
// ============================================================================

export function getArchivedSeasonVaults() {
  const arr = readJson(SEASON_VAULTS_KEY, []);
  return Array.isArray(arr) ? arr : [];
}

export function openSeasonRolloverWizardModal(savedGames, familyRoster, currentLevelId, openModal, callbacks = {}) {
  const renderWizard = () => {
    const curYear = getActiveSeasonYear();
    const nextYear = String((Number.parseInt(curYear, 10) || 2026) + 1);
    const gamesArr = Array.isArray(savedGames) ? savedGames : [];
    const rosterArr = Array.isArray(familyRoster) ? familyRoster : [];
    const vaults = getArchivedSeasonVaults();
    const nextDivId = NEXT_DIVISION_ROLLOVER_MAP[currentLevelId] || currentLevelId;

    const html = `
      <div class="oa-modal-section">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;margin-bottom:12px;">
          <div>
            <div style="font-size:0.74rem;letter-spacing:0.09em;text-transform:uppercase;color:#fcc934;font-weight:800;">
              ACTIVE SEASON: ${esc(curYear)} &rarr; ROLLOVER TO ${esc(nextYear)}
            </div>
            <div style="font-size:0.84rem;color:var(--text-muted);margin-top:2px;">
              Lock current games into a permanent read-only Season Vault, reset active standings to 0-0, and age up returning youth players.
            </div>
          </div>
        </div>

        <div class="panel-card" style="margin-bottom:12px;padding:12px;">
          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(140px,1fr));gap:10px;margin-bottom:12px;">
            <div>
              <div style="font-size:0.72rem;color:var(--text-muted);text-transform:uppercase;">Saved Games on Device</div>
              <div style="font-size:1.35rem;font-weight:800;font-variant-numeric:tabular-nums;">${gamesArr.length}</div>
            </div>
            <div>
              <div style="font-size:0.72rem;color:var(--text-muted);text-transform:uppercase;">Returning Roster Players</div>
              <div style="font-size:1.35rem;font-weight:800;font-variant-numeric:tabular-nums;">${rosterArr.length}</div>
            </div>
            <div>
              <div style="font-size:0.72rem;color:var(--text-muted);text-transform:uppercase;">Archived Season Vaults</div>
              <div style="font-size:1.35rem;font-weight:800;font-variant-numeric:tabular-nums;color:#50e39a;">${vaults.length}</div>
            </div>
          </div>

          <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-bottom:10px;">
            <div>
              <label class="field-label" for="inp-vault-label">Archive Vault Title</label>
              <input id="inp-vault-label" type="text" class="text-input" value="${esc(curYear)} Season Vault" />
            </div>
            <div>
              <label class="field-label" for="inp-next-season-yr">New Active Season Year</label>
              <input id="inp-next-season-yr" type="text" class="text-input" value="${esc(nextYear)}" />
            </div>
          </div>

          <label style="display:flex;align-items:center;gap:8px;font-size:0.86rem;margin-bottom:8px;cursor:pointer;">
            <input id="chk-age-up-roster" type="checkbox" checked />
            <span>Roll returning youth roster up <strong>+1 Age / Division Bracket</strong> (${esc(currentLevelId)} &rarr; ${esc(nextDivId)}) while keeping jersey #s &amp; emergency contacts</span>
          </label>
          <label style="display:flex;align-items:center;gap:8px;font-size:0.86rem;margin-bottom:12px;cursor:pointer;">
            <input id="chk-reset-live-board" type="checkbox" checked />
            <span>Reset active scoreboard to a clean 0-0 ${esc(nextYear)} opener after archiving</span>
          </label>

          <button type="button" id="btn-run-season-rollover" class="primary-btn" style="width:100%;">
            Archive ${esc(curYear)} Vault &amp; Start ${esc(nextYear)} Season
          </button>
        </div>

        <div style="font-size:0.76rem;font-weight:800;letter-spacing:0.08em;text-transform:uppercase;color:#fcc934;margin-bottom:8px;">
          READ-ONLY ARCHIVED SEASON VAULTS (${vaults.length})
        </div>
        ${
          vaults.length === 0
            ? `<div class="empty-state">No archived season vaults yet. Your current season remains active until you archive it above.</div>`
            : vaults
                .map(
                  (v, idx) => `
              <div class="panel-card" style="padding:11px;margin-bottom:8px;">
                <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
                  <div>
                    <strong style="color:#fcc934;">${esc(v.title)}</strong>
                    <div style="font-size:0.78rem;color:var(--text-muted);">
                      Archived ${esc(new Date(v.archivedAt).toLocaleDateString())} • ${v.games?.length || 0} Games • ${v.rosterSnapshot?.length || 0} Players
                    </div>
                  </div>
                  <button type="button" class="photo-glass-btn" data-export-vault-idx="${idx}">Export .JSON</button>
                </div>
                ${
                  Array.isArray(v.games) && v.games.length > 0
                    ? `<div style="margin-top:8px;display:grid;gap:4px;">
                        ${v.games
                          .slice(0, 8)
                          .map(
                            (g) => `
                          <div style="font-size:0.8rem;display:flex;justify-content:space-between;border-top:1px solid rgba(255,255,255,0.06);padding-top:4px;">
                            <span>${esc(g.awayName || 'Away')} @ ${esc(g.homeName || 'Home')}</span>
                            <strong style="font-variant-numeric:tabular-nums;">${Number(g.awayScore ?? 0)} - ${Number(g.homeScore ?? 0)}</strong>
                          </div>`
                          )
                          .join('')}
                      </div>`
                    : ''
                }
              </div>`
                )
                .join('')
        }
      </div>
    `;

    openModal('2026 → 2027 Season Vault & Roster Age-Up', html);

    document.getElementById('btn-run-season-rollover')?.addEventListener('click', () => {
      const vaultTitle = document.getElementById('inp-vault-label')?.value.trim() || `${curYear} Season Vault`;
      const targetYear = document.getElementById('inp-next-season-yr')?.value.trim() || nextYear;
      const doAgeUp = Boolean(document.getElementById('chk-age-up-roster')?.checked);
      const doResetBoard = Boolean(document.getElementById('chk-reset-live-board')?.checked);

      const snapshot = {
        id: `vault_${Date.now()}`,
        title: vaultTitle,
        seasonYear: curYear,
        archivedAt: new Date().toISOString(),
        levelId: currentLevelId,
        games: JSON.parse(JSON.stringify(gamesArr)),
        rosterSnapshot: JSON.parse(JSON.stringify(rosterArr)),
      };
      const allVaults = [snapshot, ...getArchivedSeasonVaults()].slice(0, 12);
      writeJson(SEASON_VAULTS_KEY, allVaults);
      setActiveSeasonYear(targetYear);

      if (typeof callbacks.onSeasonRollover === 'function') {
        callbacks.onSeasonRollover({
          targetYear,
          nextLevelId: doAgeUp ? nextDivId : currentLevelId,
          ageUpRoster: doAgeUp,
          resetScoreboard: doResetBoard,
        });
      }
      renderWizard();
    });

    document.querySelectorAll('[data-export-vault-idx]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const idx = Number(btn.getAttribute('data-export-vault-idx'));
        const v = getArchivedSeasonVaults()[idx];
        if (!v) return;
        downloadTextFile(
          JSON.stringify(v, null, 2),
          'application/json;charset=utf-8',
          `${v.title.replace(/[^a-zA-Z0-9_-]+/g, '_')}.json`
        );
      });
    });
  };

  renderWizard();
}

// ============================================================================
// 3. OFFSEASON CAMP & COMBINE PROGRESSION LOG (100% REAL TIMED / ENTERED REPS)
// ============================================================================

export function getOffseasonProgressionEntries() {
  const list = readJson(OFFSEASON_LOG_KEY, []);
  return Array.isArray(list) ? list : [];
}

function formatSignedDelta(diff, unit, lowerIsBetter = false) {
  if (!Number.isFinite(diff) || Math.abs(diff) < 0.005) return '';
  const improved = lowerIsBetter ? diff < 0 : diff > 0;
  const sign = diff > 0 ? '+' : '';
  const color = improved ? '#50e39a' : '#fcc934';
  return `<span style="color:${color};font-weight:800;font-size:0.74rem;margin-left:5px;">(${sign}${diff.toFixed(2)}${unit})</span>`;
}

export function openOffseasonProgressionModal(familyRoster, getLastStopwatchSeconds, openModal) {
  let filterAthlete = '';

  const renderModal = () => {
    const entries = getOffseasonProgressionEntries();
    const rosterNames = Array.from(
      new Set(
        [
          ...(Array.isArray(familyRoster) ? familyRoster.map((p) => (p.number ? `${p.name} #${p.number}` : p.name)) : []),
          ...entries.map((e) => e.athlete),
        ].filter(Boolean)
      )
    );
    const todayIso = new Date().toISOString().slice(0, 10);
    const lastWatchSec = typeof getLastStopwatchSeconds === 'function' ? Number(getLastStopwatchSeconds() || 0) : 0;

    // Group chronological entries per athlete to compute real first-to-latest deltas
    const byAthlete = new Map();
    for (const row of entries) {
      if (!row?.athlete) continue;
      if (filterAthlete && row.athlete !== filterAthlete) continue;
      if (!byAthlete.has(row.athlete)) byAthlete.set(row.athlete, []);
      byAthlete.get(row.athlete).push(row);
    }
    for (const arr of byAthlete.values()) {
      arr.sort((a, b) => String(a.dateIso).localeCompare(String(b.dateIso)));
    }

    const html = `
      <div class="oa-modal-section">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;margin-bottom:10px;">
          <div>
            <div style="font-size:0.74rem;letter-spacing:0.09em;text-transform:uppercase;color:#fcc934;font-weight:800;">
              2027 OFFSEASON CAMP &amp; COMBINE PROGRESSION
            </div>
            <div style="font-size:0.82rem;color:var(--text-muted);">
              100% real logged reps only — zero synthetic benchmarks.
            </div>
          </div>
          ${
            entries.length > 0
              ? `<button type="button" id="btn-export-offseason-csv" class="photo-glass-btn photo-glass-btn--gold">Export .CSV</button>`
              : ''
          }
        </div>

        <div class="panel-card" style="padding:12px;margin-bottom:12px;">
          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(145px,1fr));gap:8px;margin-bottom:8px;">
            <div>
              <label class="field-label" for="inp-prog-athlete">Athlete Name / #</label>
              <input id="inp-prog-athlete" list="dl-prog-athletes" type="text" class="text-input" placeholder="Select or type player..." value="${esc(filterAthlete)}" />
              <datalist id="dl-prog-athletes">
                ${rosterNames.map((n) => `<option value="${esc(n)}"></option>`).join('')}
              </datalist>
            </div>
            <div>
              <label class="field-label" for="inp-prog-date">Workout Date</label>
              <input id="inp-prog-date" type="date" class="text-input" value="${todayIso}" />
            </div>
            <div>
              <label class="field-label" for="inp-prog-40">40-Yd Dash (sec)</label>
              <div style="display:flex;gap:4px;">
                <input id="inp-prog-40" type="number" step="0.01" min="3.5" max="12" class="text-input" placeholder="—" />
                ${
                  lastWatchSec > 0
                    ? `<button type="button" id="btn-pull-watch-40" class="photo-glass-btn" title="Pull latest timed Combine stopwatch rep">${lastWatchSec.toFixed(2)}s</button>`
                    : ''
                }
              </div>
            </div>
            <div>
              <label class="field-label" for="inp-prog-shuttle">5-10-5 Shuttle (sec)</label>
              <input id="inp-prog-shuttle" type="number" step="0.01" min="3.5" max="12" class="text-input" placeholder="—" />
            </div>
            <div>
              <label class="field-label" for="inp-prog-broad">Broad Jump (in)</label>
              <input id="inp-prog-broad" type="number" step="0.5" min="20" max="160" class="text-input" placeholder="—" />
            </div>
            <div>
              <label class="field-label" for="inp-prog-vert">Vertical (in)</label>
              <input id="inp-prog-vert" type="number" step="0.5" min="5" max="55" class="text-input" placeholder="—" />
            </div>
            <div>
              <label class="field-label" for="inp-prog-wt">Weight (lbs)</label>
              <input id="inp-prog-wt" type="number" step="0.5" min="35" max="420" class="text-input" placeholder="—" />
            </div>
            <div>
              <label class="field-label" for="inp-prog-ht">Height</label>
              <input id="inp-prog-ht" type="text" class="text-input" placeholder="e.g. 5'9&quot;" />
            </div>
          </div>
          <div style="display:flex;gap:8px;align-items:center;">
            <input id="inp-prog-note" type="text" class="text-input" placeholder="Camp / turf surface / drill note (optional)" style="flex:1;" />
            <button type="button" id="btn-add-prog-rep" class="primary-btn">+ Log Real Rep</button>
          </div>
        </div>

        ${
          byAthlete.size === 0
            ? `<div class="empty-state">No offseason workouts recorded yet. Time a 40-yd sprint or enter a real camp measurement above to begin tracking progression.</div>`
            : Array.from(byAthlete.entries())
                .map(([athName, rows]) => {
                  const firstOf = (field) => rows.find((r) => Number(r[field]) > 0)?.[field];
                  const lastOf = (field) => [...rows].reverse().find((r) => Number(r[field]) > 0)?.[field];
                  const f40 = Number(firstOf('fortySec'));
                  const l40 = Number(lastOf('fortySec'));
                  const fWt = Number(firstOf('weightLbs'));
                  const lWt = Number(lastOf('weightLbs'));
                  const fBr = Number(firstOf('broadIn'));
                  const lBr = Number(lastOf('broadIn'));

                  return `
                  <div class="panel-card" style="padding:11px;margin-bottom:10px;">
                    <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:6px;margin-bottom:8px;">
                      <strong style="font-size:0.95rem;color:#fff;">${esc(athName)}</strong>
                      <div style="font-size:0.78rem;color:var(--text-muted);font-variant-numeric:tabular-nums;">
                        ${l40 > 0 ? `40-Yd: <strong>${l40.toFixed(2)}s</strong>${rows.length > 1 && f40 > 0 ? formatSignedDelta(l40 - f40, 's', true) : ''}  ` : ''}
                        ${lWt > 0 ? `• Wt: <strong>${lWt} lbs</strong>${rows.length > 1 && fWt > 0 ? formatSignedDelta(lWt - fWt, ' lbs', false) : ''}  ` : ''}
                        ${lBr > 0 ? `• Broad: <strong>${lBr}"</strong>${rows.length > 1 && fBr > 0 ? formatSignedDelta(lBr - fBr, '"', false) : ''}` : ''}
                      </div>
                    </div>
                    <div style="display:grid;gap:5px;">
                      ${[...rows]
                        .reverse()
                        .map(
                          (r) => `
                        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;font-size:0.8rem;border-top:1px solid rgba(255,255,255,0.06);padding-top:5px;">
                          <div>
                            <span style="color:#fcc934;font-weight:700;">${esc(r.dateIso)}</span>
                            <span style="margin-left:8px;font-variant-numeric:tabular-nums;">
                              ${[
                                r.fortySec ? `40: ${Number(r.fortySec).toFixed(2)}s` : '',
                                r.shuttleSec ? `Shuttle: ${Number(r.shuttleSec).toFixed(2)}s` : '',
                                r.broadIn ? `Broad: ${r.broadIn}"` : '',
                                r.vertIn ? `Vert: ${r.vertIn}"` : '',
                                r.weightLbs ? `${r.weightLbs} lbs` : '',
                                r.heightStr ? r.heightStr : '',
                              ]
                                .filter(Boolean)
                                .map(esc)
                                .join(' • ')}
                            </span>
                            ${r.note ? `<span style="color:var(--text-muted);margin-left:6px;">— ${esc(r.note)}</span>` : ''}
                          </div>
                          <button type="button" class="inline-action-btn" data-del-prog-id="${esc(r.id)}">✕</button>
                        </div>`
                        )
                        .join('')}
                    </div>
                  </div>`;
                })
                .join('')
        }
      </div>
    `;

    openModal('2027 Offseason Progression Log', html);

    document.getElementById('btn-pull-watch-40')?.addEventListener('click', () => {
      const inp = document.getElementById('inp-prog-40');
      if (inp && lastWatchSec > 0) inp.value = lastWatchSec.toFixed(2);
    });

    document.getElementById('btn-add-prog-rep')?.addEventListener('click', () => {
      const athlete = document.getElementById('inp-prog-athlete')?.value.trim() || '';
      if (!athlete) return;
      const fortySec = document.getElementById('inp-prog-40')?.value.trim() || '';
      const shuttleSec = document.getElementById('inp-prog-shuttle')?.value.trim() || '';
      const broadIn = document.getElementById('inp-prog-broad')?.value.trim() || '';
      const vertIn = document.getElementById('inp-prog-vert')?.value.trim() || '';
      const weightLbs = document.getElementById('inp-prog-wt')?.value.trim() || '';
      const heightStr = document.getElementById('inp-prog-ht')?.value.trim() || '';
      const note = document.getElementById('inp-prog-note')?.value.trim() || '';
      if (!fortySec && !shuttleSec && !broadIn && !vertIn && !weightLbs && !heightStr) return;

      const next = [
        ...getOffseasonProgressionEntries(),
        {
          id: `rep_${Date.now()}`,
          athlete,
          dateIso: document.getElementById('inp-prog-date')?.value || todayIso,
          fortySec: fortySec ? Number(fortySec) : 0,
          shuttleSec: shuttleSec ? Number(shuttleSec) : 0,
          broadIn: broadIn ? Number(broadIn) : 0,
          vertIn: vertIn ? Number(vertIn) : 0,
          weightLbs: weightLbs ? Number(weightLbs) : 0,
          heightStr,
          note,
        },
      ];
      writeJson(OFFSEASON_LOG_KEY, next);
      renderModal();
    });

    document.querySelectorAll('[data-del-prog-id]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const id = btn.getAttribute('data-del-prog-id');
        writeJson(
          OFFSEASON_LOG_KEY,
          getOffseasonProgressionEntries().filter((x) => x.id !== id)
        );
        renderModal();
      });
    });

    document.getElementById('btn-export-offseason-csv')?.addEventListener('click', () => {
      const rows = [
        ['Date', 'Athlete', '40_Yd_Sec', 'Shuttle_5_10_5_Sec', 'Broad_Jump_In', 'Vertical_In', 'Weight_Lbs', 'Height', 'Note'],
        ...getOffseasonProgressionEntries().map((r) => [
          r.dateIso || '',
          `"${String(r.athlete || '').replace(/"/g, '""')}"`,
          r.fortySec || '',
          r.shuttleSec || '',
          r.broadIn || '',
          r.vertIn || '',
          r.weightLbs || '',
          `"${String(r.heightStr || '').replace(/"/g, '""')}"`,
          `"${String(r.note || '').replace(/"/g, '""')}"`,
        ]),
      ];
      downloadTextFile(
        rows.map((r) => r.join(',')).join('\n'),
        'text/csv;charset=utf-8',
        'SidelineFamily-Offseason-Progression.csv'
      );
    });
  };

  renderModal();
}

// ============================================================================
// 5. LIVE PRE-KICKOFF INJURY WIRE & TRANSACTIONS FEED
// ============================================================================

let cachedWirePayload = null;
let activeWireTab = 'all'; // 'all' | 'favs' | 'injuries' | 'transactions'

export async function openLiveInjuryAndTransactionsModal(favTeamKeys, openModal, onOpenAthlete) {
  const favList = Array.isArray(favTeamKeys) ? favTeamKeys : [];
  openModal(
    'Live Injury Wire & Transactions',
    `<div class="oa-modal-section"><div class="empty-state">Loading live ESPN NFL &amp; NCAA pre-kickoff injury reports and roster transactions...</div></div>`
  );

  try {
    const qs = favList.length > 0 ? `&teams=${encodeURIComponent(favList.slice(0, 8).join(','))}` : '';
    const res = await fetch(`/api/football-hub/team-wire?league=all${qs}`);
    if (res.ok) {
      cachedWirePayload = await res.json();
    }
  } catch {
    // handled cleanly below
  }

  const renderWire = () => {
    const injuries = Array.isArray(cachedWirePayload?.injuries) ? cachedWirePayload.injuries : [];
    const txs = Array.isArray(cachedWirePayload?.transactions) ? cachedWirePayload.transactions : [];

    const filteredInj = injuries.filter((x) => (activeWireTab === 'favs' ? x.isFavorite : activeWireTab !== 'transactions'));
    const filteredTx = txs.filter((x) => (activeWireTab === 'favs' ? x.isFavorite : activeWireTab !== 'injuries'));

    const badgeColor = (st) => {
      if (st === 'OUT' || st === 'IR') return 'background:rgba(255,92,108,0.2);color:#ff6b7a;border:1px solid rgba(255,92,108,0.45);';
      if (st === 'DOUBT') return 'background:rgba(251,146,60,0.2);color:#fb923c;border:1px solid rgba(251,146,60,0.45);';
      return 'background:rgba(252,201,52,0.18);color:#fcc934;border:1px solid rgba(252,201,52,0.4);';
    };

    const tabs = [
      ['all', `All Wire (${injuries.length + txs.length})`],
      ['favs', `★ My Teams (${favList.length})`],
      ['injuries', `Injury Report (${injuries.length})`],
      ['transactions', `Transactions (${txs.length})`],
    ];

    const html = `
      <div class="oa-modal-section">
        <div class="live-hub-chips" style="margin-bottom:12px;">
          ${tabs
            .map(
              ([k, lbl]) => `
            <button type="button" class="live-filter-chip ${activeWireTab === k ? 'active' : ''}" data-wire-tab="${k}">${esc(lbl)}</button>`
            )
            .join('')}
        </div>

        ${
          activeWireTab !== 'transactions'
            ? `
          <div style="font-size:0.74rem;font-weight:800;letter-spacing:0.08em;text-transform:uppercase;color:#fcc934;margin-bottom:8px;">
            PRE-KICKOFF INJURY &amp; ROSTER STATUS (${filteredInj.length})
          </div>
          ${
            filteredInj.length === 0
              ? `<div class="empty-state" style="margin-bottom:12px;">${
                  favList.length === 0
                    ? 'Star your favorite NFL/NCAA teams (★) on the Scoreboard or Standings to pull their full active-roster injury designations.'
                    : 'No active injury designations reported on live ESPN feeds for this filter.'
                }</div>`
              : `<div style="display:grid;gap:7px;margin-bottom:14px;">
                  ${filteredInj
                    .slice(0, 35)
                    .map(
                      (inj) => `
                    <div class="panel-card" style="padding:9px 11px;display:flex;justify-content:space-between;align-items:center;gap:10px;cursor:pointer;" data-wire-ath='${esc(
                      JSON.stringify({
                        league: inj.league || 'nfl',
                        athleteId: inj.athleteId || '',
                        name: inj.name || '',
                        teamAbbrev: inj.teamAbbrev || '',
                      })
                    )}'>
                      <div style="display:flex;align-items:center;gap:9px;min-width:0;">
                        ${inj.teamLogo ? `<img src="${esc(inj.teamLogo)}" alt="" style="width:24px;height:24px;object-fit:contain;" />` : ''}
                        <div style="min-width:0;">
                          <div style="font-weight:700;font-size:0.88rem;color:#fff;">
                            ${esc(inj.name)} ${inj.jersey ? `<span style="color:var(--text-muted);">#${esc(inj.jersey)}</span>` : ''}
                            <span style="color:#fcc934;font-size:0.75rem;margin-left:4px;">${esc(inj.teamAbbrev)} • ${esc(inj.position)}</span>
                          </div>
                          ${inj.detail ? `<div style="font-size:0.76rem;color:var(--text-muted);white-space:nowrap;overflow:hidden;text-overflow:ellipsis;max-width:420px;">${esc(inj.detail)}</div>` : ''}
                        </div>
                      </div>
                      <span style="font-size:0.7rem;font-weight:800;padding:3px 8px;border-radius:999px;white-space:nowrap;${badgeColor(inj.status)}">${esc(inj.status)}</span>
                    </div>`
                    )
                    .join('')}
                </div>`
          }`
            : ''
        }

        ${
          activeWireTab !== 'injuries'
            ? `
          <div style="font-size:0.74rem;font-weight:800;letter-spacing:0.08em;text-transform:uppercase;color:#50e39a;margin-bottom:8px;">
            OFFICIAL ROSTER TRANSACTIONS WIRE (${filteredTx.length})
          </div>
          ${
            filteredTx.length === 0
              ? `<div class="empty-state">No live roster transactions matching this filter right now.</div>`
              : `<div style="display:grid;gap:7px;">
                  ${filteredTx
                    .slice(0, 35)
                    .map(
                      (tx) => `
                    <div class="panel-card" style="padding:9px 11px;display:flex;gap:10px;align-items:flex-start;">
                      ${tx.teamLogo ? `<img src="${esc(tx.teamLogo)}" alt="" style="width:22px;height:22px;object-fit:contain;margin-top:2px;" />` : ''}
                      <div style="min-width:0;flex:1;">
                        <div style="display:flex;justify-content:space-between;gap:8px;font-size:0.75rem;color:#fcc934;font-weight:700;">
                          <span>${esc(tx.teamName || tx.league)}</span>
                          <span style="color:var(--text-muted);">${tx.dateIso ? esc(new Date(tx.dateIso).toLocaleDateString()) : ''}</span>
                        </div>
                        <div style="font-size:0.83rem;color:#e8eef5;margin-top:2px;">${esc(tx.description)}</div>
                      </div>
                    </div>`
                    )
                    .join('')}
                </div>`
          }`
            : ''
        }
      </div>
    `;

    openModal('Live Injury Wire & Transactions', html);

    document.querySelectorAll('[data-wire-tab]').forEach((btn) => {
      btn.addEventListener('click', () => {
        activeWireTab = btn.getAttribute('data-wire-tab') || 'all';
        renderWire();
      });
    });

    document.querySelectorAll('[data-wire-ath]').forEach((card) => {
      card.addEventListener('click', () => {
        if (typeof onOpenAthlete !== 'function') return;
        try {
          onOpenAthlete(JSON.parse(card.getAttribute('data-wire-ath') || '{}'));
        } catch {
          // ignore
        }
      });
    });
  };

  renderWire();
}

// ============================================================================
// 6. LIVE 2027 NFL DRAFT ORDER (1-32) & PLAYOFF CLINCHING / BUBBLE TRACKER
// ============================================================================

export function computeLiveDraftOrderFromStandings(nflStandingsData = []) {
  const allTeams = [];
  const confMap = new Map();
  for (const c of Array.isArray(nflStandingsData) ? nflStandingsData : []) {
    const list = Array.isArray(c?.teams) ? c.teams : [];
    confMap.set(c.conference, list);
    for (const t of list) {
      allTeams.push(t);
    }
  }
  if (allTeams.length === 0) return [];

  const enriched = allTeams.map((tm) => {
    const total = (Number(tm.wins) || 0) + (Number(tm.losses) || 0) + (Number(tm.ties) || 0);
    const winPctNum =
      typeof tm.winPctNum === 'number'
        ? tm.winPctNum
        : total > 0
          ? ((Number(tm.wins) || 0) + 0.5 * (Number(tm.ties) || 0)) / total
          : 0;
    const diffNum =
      typeof tm.diffNum === 'number'
        ? tm.diffNum
        : (Number(tm.pf) || 0) - (Number(tm.pa) || 0);

    const cl = String(tm.clincher || '').toLowerCase();
    const confTeams = confMap.get(tm.conference) || [];
    const seed7 = confTeams.find((x) => Number(x.seed) === 7);
    let clinchCode = 'OUTSIDE';
    let clinchLabel = 'OUTSIDE';
    if (cl === 'z' || cl === '*') {
      clinchCode = 'CLINCHED_1';
      clinchLabel = 'CLINCHED #1';
    } else if (cl === 'y') {
      clinchCode = 'CLINCHED_DIV';
      clinchLabel = 'CLINCHED DIV';
    } else if (cl === 'x') {
      clinchCode = 'CLINCHED_WC';
      clinchLabel = 'CLINCHED BERTH';
    } else if (cl === 'e') {
      clinchCode = 'ELIMINATED';
      clinchLabel = 'ELIMINATED';
    } else if (tm.seed >= 1 && tm.seed <= 4) {
      clinchCode = 'DIV_LEAD';
      clinchLabel = `DIV LEAD #${tm.seed}`;
    } else if (tm.seed >= 5 && tm.seed <= 7) {
      clinchCode = 'WILDCARD';
      clinchLabel = `WILD CARD #${tm.seed}`;
    } else if (seed7) {
      const gb = ((Number(seed7.wins) - Number(tm.wins)) + (Number(tm.losses) - Number(seed7.losses))) / 2;
      if (gb <= 2.5) {
        clinchCode = 'BUBBLE';
        clinchLabel = gb <= 0 ? 'BUBBLE (TIEBRK)' : `IN HUNT (${gb.toFixed(1)} GB)`;
      }
    }
    return { ...tm, winPctNum, diffNum, clinchCode, clinchLabel };
  });

  const nonPlayoff = enriched
    .filter((t) => !(t.seed >= 1 && t.seed <= 7))
    .sort((a, b) => {
      if (a.winPctNum !== b.winPctNum) return a.winPctNum - b.winPctNum;
      if (a.diffNum !== b.diffNum) return a.diffNum - b.diffNum;
      return (Number(a.pf) || 0) - (Number(b.pf) || 0);
    });

  const playoffBound = enriched
    .filter((t) => t.seed >= 1 && t.seed <= 7)
    .sort((a, b) => {
      if (b.seed !== a.seed) return b.seed - a.seed;
      if (a.winPctNum !== b.winPctNum) return a.winPctNum - b.winPctNum;
      return a.diffNum - b.diffNum;
    });

  return [...nonPlayoff, ...playoffBound].map((tm, idx) => ({
    pick: idx + 1,
    isPlayoffSlot: tm.seed >= 1 && tm.seed <= 7,
    ...tm,
  }));
}

export function renderDraftOrderAndClinchingHtml(nflStandingsData = [], favKeys = []) {
  const rows = computeLiveDraftOrderFromStandings(nflStandingsData);
  if (rows.length === 0) {
    return `<div class="panel-card"><div class="empty-state">Waiting for live ESPN NFL standings to compute 1–32 Draft Order &amp; Playoff Bubble...</div></div>`;
  }

  const pillStyle = (code) => {
    if (code.startsWith('CLINCHED')) return 'background:rgba(80,227,154,0.2);color:#50e39a;border:1px solid rgba(80,227,154,0.45);';
    if (code === 'DIV_LEAD' || code === 'WILDCARD') return 'background:rgba(56,189,248,0.18);color:#38bdf8;border:1px solid rgba(56,189,248,0.4);';
    if (code === 'BUBBLE') return 'background:rgba(252,201,52,0.2);color:#fcc934;border:1px solid rgba(252,201,52,0.45);';
    if (code === 'ELIMINATED') return 'background:rgba(255,92,108,0.16);color:#ff6b7a;border:1px solid rgba(255,92,108,0.35);';
    return 'background:rgba(255,255,255,0.07);color:#9fb0c2;border:1px solid rgba(255,255,255,0.14);';
  };

  return `
    <div class="panel-card pro-standings-card">
      <div class="pro-hub-row-between" style="margin-bottom:10px;flex-wrap:wrap;gap:6px;">
        <h3 style="margin:0;">2027 NFL Draft Order (1–32) &amp; Playoff Clinching Bubble</h3>
        <span class="pro-live-pill">100% Live ESPN W-L-T &amp; Point-Diff Tiebreakers</span>
      </div>
      <div class="pro-standings-table-wrap">
        <table class="pro-standings-table">
          <thead>
            <tr>
              <th>PICK</th>
              <th>TEAM</th>
              <th>W-L-T</th>
              <th>PCT</th>
              <th>DIFF</th>
              <th>PLAYOFF / BUBBLE STATUS</th>
            </tr>
          </thead>
          <tbody>
            ${rows
              .map((t) => {
                const isFav = favKeys.includes(`nfl:${String(t.abbrev).toUpperCase()}`);
                const divider = t.pick === 18 ? 'style="border-bottom:2px solid rgba(252,201,52,0.55);"' : '';
                return `
                  <tr ${divider} class="${t.pick <= 5 ? 'playoff-cutline-in' : ''}">
                    <td><span class="seed-pill ${t.pick <= 10 ? 'seed-pill--in' : ''}">#${t.pick}</span></td>
                    <td>
                      <div class="standings-team-cell">
                        ${t.logo ? `<img src="${esc(t.logo)}" alt="" class="standings-logo" loading="lazy" />` : ''}
                        <strong class="pro-clickable-team" data-open-sched-lg="nfl" data-open-sched-id="${esc(t.teamId || '')}" data-open-sched-ab="${esc(t.abbrev)}" data-open-sched-nm="${esc(t.name)}" title="Tap for Full Season Schedule &amp; TV">${esc(t.shortName || t.name)}</strong>
                        <span style="font-size:0.72rem;color:var(--text-muted);">${esc(t.conference)}</span>
                        <button type="button" class="fav-star-inline ${isFav ? 'active' : ''}" data-fav-lg="nfl" data-fav-ab="${esc(t.abbrev)}">★</button>
                      </div>
                    </td>
                    <td><strong>${esc(t.record)}</strong></td>
                    <td>${esc(t.winPct)}</td>
                    <td class="${String(t.diff).startsWith('+') ? 'pos-diff' : 'neg-diff'}">${esc(t.diff)}</td>
                    <td><span style="font-size:0.69rem;font-weight:800;padding:2px 8px;border-radius:999px;white-space:nowrap;${pillStyle(t.clinchCode)}">${esc(t.clinchLabel)}</span></td>
                  </tr>`;
              })
              .join('')}
          </tbody>
        </table>
      </div>
    </div>
  `;
}

// ============================================================================
// 8. PRACTICE SCRIPT & MULTI-PERIOD AIRHORN TIMER
// ============================================================================

let practiceTimerInterval = null;
let practiceState = {
  running: false,
  activeIdx: 0,
  remainingSec: 0,
};

export function getSavedPracticePeriods() {
  const arr = readJson(PRACTICE_SCRIPT_KEY, []);
  return Array.isArray(arr) ? arr : [];
}

function formatMmSs(sec) {
  const s = Math.max(0, Math.round(Number(sec) || 0));
  const m = Math.floor(s / 60);
  const r = s % 60;
  return `${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}`;
}

export function openPracticeScriptTimerModal(openModal, soundCallbacks = {}) {
  const fireHornAndAnnounce = (periodObj) => {
    if (typeof soundCallbacks.playAirhorn === 'function') {
      soundCallbacks.playAirhorn();
    }
    if ('speechSynthesis' in window && periodObj?.title) {
      try {
        window.speechSynthesis.cancel();
        const u = new SpeechSynthesisUtterance(
          `Period change. Now starting ${periodObj.title}, ${periodObj.minutes} minutes.`
        );
        u.rate = 1.04;
        window.speechSynthesis.speak(u);
      } catch {
        // ignore speech synthesis restrictions
      }
    }
  };

  const stopPracticeTicker = () => {
    practiceState.running = false;
    if (practiceTimerInterval) {
      clearInterval(practiceTimerInterval);
      practiceTimerInterval = null;
    }
  };

  const startPracticeTicker = (onTickUi) => {
    const periods = getSavedPracticePeriods();
    if (periods.length === 0) return;
    if (practiceState.activeIdx >= periods.length) practiceState.activeIdx = 0;
    if (practiceState.remainingSec <= 0) {
      practiceState.remainingSec = Math.max(1, Number(periods[practiceState.activeIdx].minutes || 10)) * 60;
      fireHornAndAnnounce(periods[practiceState.activeIdx]);
    }
    practiceState.running = true;
    if (practiceTimerInterval) clearInterval(practiceTimerInterval);
    practiceTimerInterval = setInterval(() => {
      if (!practiceState.running) return;
      const curList = getSavedPracticePeriods();
      if (curList.length === 0) {
        stopPracticeTicker();
        return;
      }
      if (practiceState.remainingSec > 1) {
        practiceState.remainingSec -= 1;
      } else {
        const nextIdx = practiceState.activeIdx + 1;
        if (nextIdx < curList.length) {
          practiceState.activeIdx = nextIdx;
          practiceState.remainingSec = Math.max(1, Number(curList[nextIdx].minutes || 10)) * 60;
          fireHornAndAnnounce(curList[nextIdx]);
        } else {
          practiceState.remainingSec = 0;
          stopPracticeTicker();
          if (typeof soundCallbacks.playAirhorn === 'function') soundCallbacks.playAirhorn();
        }
      }
      if (typeof onTickUi === 'function') onTickUi();
    }, 1000);
  };

  const renderModal = () => {
    const periods = getSavedPracticePeriods();
    const totalMins = periods.reduce((sum, p) => sum + (Number(p.minutes) || 0), 0);
    const activePeriod = periods[practiceState.activeIdx] || null;
    const displayClock =
      practiceState.remainingSec > 0
        ? formatMmSs(practiceState.remainingSec)
        : activePeriod
          ? formatMmSs((Number(activePeriod.minutes) || 10) * 60)
          : '00:00';

    const quickTemplates = [
      ['Dynamic Warmup', 10],
      ['Indy Position Drills', 15],
      ['Water / Hydration Break', 5],
      ['Inside Run / Trenches', 15],
      ['7-on-7 / Pass Skelly', 20],
      ['Team Situation / RedZone', 15],
      ['Special Teams', 10],
    ];

    const html = `
      <div class="oa-modal-section">
        <div class="panel-card" style="padding:14px;margin-bottom:12px;text-align:center;border:1px solid rgba(252,201,52,0.35);">
          <div style="font-size:0.74rem;letter-spacing:0.1em;text-transform:uppercase;color:#fcc934;font-weight:800;">
            ${activePeriod ? `PERIOD ${practiceState.activeIdx + 1} OF ${periods.length} • ${esc(activePeriod.title)}` : 'ADD PRACTICE PERIODS BELOW'}
          </div>
          <div id="prac-live-clock-readout" style="font-size:2.7rem;font-weight:900;font-variant-numeric:tabular-nums;margin:6px 0;color:#fff;">
            ${displayClock}
          </div>
          <div style="font-size:0.78rem;color:var(--text-muted);margin-bottom:10px;">
            Total Script: <strong>${totalMins} min</strong> across ${periods.length} period${periods.length === 1 ? '' : 's'} • Auto-fires PA Airhorn + Voice Call on transitions
          </div>
          <div style="display:flex;justify-content:center;gap:8px;flex-wrap:wrap;">
            <button type="button" id="btn-prac-toggle" class="primary-btn" ${periods.length === 0 ? 'disabled' : ''}>
              ${practiceState.running ? 'Pause Horn Clock' : 'Start Practice Horn'}
            </button>
            <button type="button" id="btn-prac-next" class="photo-glass-btn" ${periods.length <= 1 ? 'disabled' : ''}>Skip Period &rarr;</button>
            <button type="button" id="btn-prac-horn-test" class="photo-glass-btn photo-glass-btn--gold">Test Airhorn</button>
            <button type="button" id="btn-prac-reset" class="secondary-btn">Reset</button>
          </div>
        </div>

        <div style="margin-bottom:10px;">
          <div style="font-size:0.73rem;color:var(--text-muted);text-transform:uppercase;margin-bottom:6px;font-weight:700;">1-Tap Add Drill Block:</div>
          <div class="live-hub-chips">
            ${quickTemplates
              .map(
                ([lbl, mins]) => `
              <button type="button" class="live-filter-chip" data-prac-tpl-lbl="${esc(lbl)}" data-prac-tpl-min="${mins}">+ ${esc(lbl)} (${mins}m)</button>`
              )
              .join('')}
          </div>
        </div>

        <div style="display:flex;gap:8px;margin-bottom:12px;flex-wrap:wrap;">
          <input id="inp-prac-title" type="text" class="text-input" placeholder="Custom drill / period title..." style="flex:2;min-width:160px;" />
          <input id="inp-prac-mins" type="number" min="1" max="90" class="text-input" placeholder="Min" style="width:86px;" />
          <button type="button" id="btn-prac-add" class="primary-btn">+ Add Block</button>
        </div>

        ${
          periods.length === 0
            ? `<div class="empty-state">No practice blocks queued yet. Tap any drill pill above or enter a custom period &amp; duration.</div>`
            : `<div style="display:grid;gap:6px;">
                ${periods
                  .map(
                    (p, idx) => `
                  <div class="panel-card" style="padding:9px 12px;display:flex;justify-content:space-between;align-items:center;border-color:${
                    idx === practiceState.activeIdx ? '#fcc934' : 'rgba(255,255,255,0.09)'
                  };">
                    <div style="cursor:pointer;" data-prac-jump="${idx}">
                      <strong style="color:${idx === practiceState.activeIdx ? '#fcc934' : '#fff'};">#${idx + 1} ${esc(p.title)}</strong>
                      <span style="margin-left:8px;font-size:0.8rem;color:var(--text-muted);font-variant-numeric:tabular-nums;">${Number(p.minutes)} min</span>
                    </div>
                    <button type="button" class="inline-action-btn" data-prac-del="${idx}">✕</button>
                  </div>`
                  )
                  .join('')}
              </div>`
        }
      </div>
    `;

    openModal('Practice Script & Multi-Period Airhorn', html);

    const updateLiveClockDom = () => {
      const el = document.getElementById('prac-live-clock-readout');
      if (el) {
        el.textContent = formatMmSs(practiceState.remainingSec);
      }
    };

    document.getElementById('btn-prac-toggle')?.addEventListener('click', () => {
      if (practiceState.running) {
        stopPracticeTicker();
      } else {
        startPracticeTicker(() => {
          if (document.getElementById('prac-live-clock-readout')) {
            renderModal();
          }
        });
      }
      renderModal();
    });

    document.getElementById('btn-prac-next')?.addEventListener('click', () => {
      const list = getSavedPracticePeriods();
      if (list.length === 0) return;
      practiceState.activeIdx = (practiceState.activeIdx + 1) % list.length;
      practiceState.remainingSec = Math.max(1, Number(list[practiceState.activeIdx].minutes || 10)) * 60;
      fireHornAndAnnounce(list[practiceState.activeIdx]);
      renderModal();
    });

    document.getElementById('btn-prac-horn-test')?.addEventListener('click', () => {
      if (typeof soundCallbacks.playAirhorn === 'function') soundCallbacks.playAirhorn();
    });

    document.getElementById('btn-prac-reset')?.addEventListener('click', () => {
      stopPracticeTicker();
      practiceState.activeIdx = 0;
      practiceState.remainingSec = 0;
      renderModal();
    });

    document.querySelectorAll('[data-prac-tpl-lbl]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const title = btn.getAttribute('data-prac-tpl-lbl') || 'Drill';
        const minutes = Number(btn.getAttribute('data-prac-tpl-min') || 10);
        writeJson(PRACTICE_SCRIPT_KEY, [...getSavedPracticePeriods(), { id: `p_${Date.now()}`, title, minutes }]);
        renderModal();
      });
    });

    document.getElementById('btn-prac-add')?.addEventListener('click', () => {
      const title = document.getElementById('inp-prac-title')?.value.trim() || '';
      const mins = Number(document.getElementById('inp-prac-mins')?.value || 0);
      if (!title || !(mins > 0)) return;
      writeJson(PRACTICE_SCRIPT_KEY, [...getSavedPracticePeriods(), { id: `p_${Date.now()}`, title, minutes: mins }]);
      renderModal();
    });

    document.querySelectorAll('[data-prac-jump]').forEach((el) => {
      el.addEventListener('click', () => {
        const idx = Number(el.getAttribute('data-prac-jump'));
        const list = getSavedPracticePeriods();
        if (!list[idx]) return;
        practiceState.activeIdx = idx;
        practiceState.remainingSec = Math.max(1, Number(list[idx].minutes || 10)) * 60;
        updateLiveClockDom();
        renderModal();
      });
    });

    document.querySelectorAll('[data-prac-del]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const idx = Number(btn.getAttribute('data-prac-del'));
        const next = getSavedPracticePeriods().filter((_, i) => i !== idx);
        writeJson(PRACTICE_SCRIPT_KEY, next);
        if (practiceState.activeIdx >= next.length) practiceState.activeIdx = 0;
        renderModal();
      });
    });
  };

  renderModal();
}

// ============================================================================
// 9. GAME-DAY VOLUNTEER & CHAIN-CREW DUTY SHEET
// ============================================================================

export function getVolunteerDutiesList() {
  const saved = readJson(VOLUNTEER_DUTY_KEY, null);
  if (Array.isArray(saved) && saved.length > 0) return saved;
  return DEFAULT_DUTY_STATIONS.map((s) => ({
    slotId: s.slotId,
    station: s.station,
    volunteerName: '',
    phone: '',
    checkedIn: false,
  }));
}

export function openVolunteerDutySheetModal(game, openModal, onNotify) {
  const matchupLabel = `${game?.awayName || 'Away'} vs ${game?.homeName || 'Home'}`;

  const renderModal = () => {
    const duties = getVolunteerDutiesList();
    const assignedCount = duties.filter((d) => String(d.volunteerName || '').trim().length > 0).length;

    const html = `
      <div class="oa-modal-section">
        <div class="pro-hub-row-between" style="flex-wrap:wrap;gap:8px;margin-bottom:10px;">
          <div>
            <div style="font-size:0.74rem;letter-spacing:0.09em;text-transform:uppercase;color:#fcc934;font-weight:800;">
              GAME-DAY CHAIN CREW &amp; VOLUNTEER DUTY SHEET
            </div>
            <div style="font-size:0.82rem;color:var(--text-muted);">
              ${esc(matchupLabel)} • ${assignedCount}/${duties.length} Stations Filled
            </div>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <button type="button" id="btn-share-duty-sheet" class="photo-glass-btn photo-glass-btn--gold">Share / Copy Roster</button>
            <button type="button" id="btn-clear-duty-checkins" class="photo-glass-btn">Clear Check-Ins</button>
          </div>
        </div>

        <div style="display:grid;gap:8px;margin-bottom:12px;">
          ${duties
            .map(
              (d, idx) => `
            <div class="panel-card" style="padding:10px 12px;">
              <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:6px;">
                <strong style="font-size:0.86rem;color:#fcc934;">${esc(d.station)}</strong>
                <div style="display:flex;align-items:center;gap:8px;">
                  <label style="display:flex;align-items:center;gap:5px;font-size:0.76rem;color:#50e39a;cursor:pointer;">
                    <input type="checkbox" data-duty-chk="${idx}" ${d.checkedIn ? 'checked' : ''} />
                    <span>Checked In</span>
                  </label>
                  ${
                    d.phone && d.volunteerName
                      ? `<a href="sms:${encodeURIComponent(d.phone)}?body=${encodeURIComponent(
                          `Sideline Family Reminder (${matchupLabel}): Hi ${d.volunteerName}, you are scheduled for ${d.station}. Please check in at the sideline 15 min before kickoff!`
                        )}" class="inline-action-btn" style="text-decoration:none;">SMS</a>`
                      : ''
                  }
                </div>
              </div>
              <div style="display:grid;grid-template-columns:1.3fr 1fr;gap:8px;">
                <input type="text" class="text-input" data-duty-name="${idx}" placeholder="Parent / Volunteer Name" value="${esc(d.volunteerName || '')}" />
                <input type="tel" class="text-input" data-duty-phone="${idx}" placeholder="Mobile # (optional for SMS)" value="${esc(d.phone || '')}" />
              </div>
            </div>`
            )
            .join('')}
        </div>

        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <input id="inp-new-duty-station" type="text" class="text-input" placeholder="Add custom game-day role (e.g. Announcer, Concessions)..." style="flex:1;" />
          <button type="button" id="btn-add-duty-station" class="secondary-btn">+ Add Role</button>
          <button type="button" id="btn-save-duty-sheet" class="primary-btn">Save Assignments</button>
        </div>
      </div>
    `;

    openModal('Volunteer & Chain-Crew Duty Sheet', html);

    const collectAndSave = () => {
      const current = getVolunteerDutiesList();
      document.querySelectorAll('[data-duty-name]').forEach((inp) => {
        const i = Number(inp.getAttribute('data-duty-name'));
        if (current[i]) current[i].volunteerName = inp.value.trim();
      });
      document.querySelectorAll('[data-duty-phone]').forEach((inp) => {
        const i = Number(inp.getAttribute('data-duty-phone'));
        if (current[i]) current[i].phone = inp.value.trim();
      });
      document.querySelectorAll('[data-duty-chk]').forEach((chk) => {
        const i = Number(chk.getAttribute('data-duty-chk'));
        if (current[i]) current[i].checkedIn = Boolean(chk.checked);
      });
      writeJson(VOLUNTEER_DUTY_KEY, current);
      return current;
    };

    document.querySelectorAll('[data-duty-chk]').forEach((chk) => {
      chk.addEventListener('change', () => {
        collectAndSave();
      });
    });

    document.getElementById('btn-save-duty-sheet')?.addEventListener('click', () => {
      collectAndSave();
      if (typeof onNotify === 'function') onNotify('Volunteer & Chain-Crew assignments saved.');
      renderModal();
    });

    document.getElementById('btn-add-duty-station')?.addEventListener('click', () => {
      const current = collectAndSave();
      const station = document.getElementById('inp-new-duty-station')?.value.trim() || '';
      if (!station) return;
      current.push({
        slotId: `custom_${Date.now()}`,
        station,
        volunteerName: '',
        phone: '',
        checkedIn: false,
      });
      writeJson(VOLUNTEER_DUTY_KEY, current);
      renderModal();
    });

    document.getElementById('btn-clear-duty-checkins')?.addEventListener('click', () => {
      const current = collectAndSave().map((d) => ({ ...d, checkedIn: false }));
      writeJson(VOLUNTEER_DUTY_KEY, current);
      renderModal();
    });

    document.getElementById('btn-share-duty-sheet')?.addEventListener('click', async () => {
      const current = collectAndSave();
      const lines = [
        `GAME-DAY SIDELINE & CHAIN-CREW ROSTER (${matchupLabel})`,
        ...current.map(
          (d) =>
            `• ${d.station}: ${d.volunteerName || 'OPEN SLOT'}${d.checkedIn ? ' [Checked In]' : ''}`
        ),
      ];
      const text = lines.join('\n');
      if (navigator.share) {
        try {
          await navigator.share({ title: `Volunteer Roster — ${matchupLabel}`, text });
          return;
        } catch {
          // fallback to clipboard
        }
      }
      try {
        await navigator.clipboard.writeText(text);
        if (typeof onNotify === 'function') onNotify('Volunteer Duty Sheet copied to clipboard!');
      } catch {
        // ignore
      }
    });
  };

  renderModal();
}
