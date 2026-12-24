// Wave 11 (v4.7.0): Two-Way Google Dreambeans (com.google.android.apps.labs.lotus / labs.google/dreambeans)
// Share-Target Story Locker & Opt-In Personal Intelligence Context Bridge (Google Photos Story Card + Gmail Self-Brief).
// Strictly zero artificial/pre-filled fallback numbers or automatic Google Calendar writes.

const DREAMBEANS_LOCKER_KEY = 'sideline_dreambeans_locker_v1';
const DREAMBEANS_EMAIL_KEY = 'sideline_dreambeans_self_email_v1';
const SCOUT_NOTES_KEY = 'sideline_opponent_scout_v1';
const DREAMBEANS_WEB_URL = 'https://labs.google/dreambeans';
const DREAMBEANS_PLAY_URL = 'https://play.google.com/store/apps/details?id=com.google.android.apps.labs.lotus';

function esc(val) {
  return String(val ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

export function getDreambeansLockerItems() {
  try {
    const raw = localStorage.getItem(DREAMBEANS_LOCKER_KEY);
    const parsed = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function saveDreambeansLockerItems(items) {
  try {
    localStorage.setItem(DREAMBEANS_LOCKER_KEY, JSON.stringify((items || []).slice(0, 60)));
  } catch {
    // ignore storage quota errors
  }
}

function extractFirstUrl(str) {
  const m = String(str || '').match(/https?:\/\/[^\s"'<>]+/i);
  return m ? m[0] : '';
}

export function addSharedDreambeanItem({ title = '', text = '', url = '', source = 'Google Dreambeans' }) {
  const cleanText = String(text || '').trim();
  const resolvedUrl = String(url || '').trim() || extractFirstUrl(cleanText);
  const strippedBody = resolvedUrl ? cleanText.replace(resolvedUrl, '').trim() : cleanText;
  const cleanTitle =
    String(title || '').trim() ||
    (strippedBody ? strippedBody.split(/\r?\n/)[0].slice(0, 72) : '') ||
    (resolvedUrl.includes('labs.google') ? 'Google Dreambeans Illustrated Story' : 'Shared Dreambeans Idea');

  if (!cleanTitle && !strippedBody && !resolvedUrl) return null;

  const entry = {
    id: `bean_${Date.now()}`,
    title: cleanTitle,
    body: strippedBody,
    url: resolvedUrl,
    source,
    savedAt: new Date().toISOString(),
    pinnedOpponent: '',
  };
  const next = [entry, ...getDreambeansLockerItems()];
  saveDreambeansLockerItems(next);
  return entry;
}

export function ingestIncomingWebShareIfPresent() {
  if (typeof window === 'undefined') return { openedViaShortcut: false, capturedBean: null };
  try {
    const params = new URLSearchParams(window.location.search);
    const action = params.get('action') || '';
    const isShare =
      params.get('source') === 'dreambeans_share' ||
      params.has('db_title') ||
      params.has('db_text') ||
      params.has('db_url');

    let capturedBean = null;
    if (isShare) {
      capturedBean = addSharedDreambeanItem({
        title: params.get('db_title') || '',
        text: params.get('db_text') || '',
        url: params.get('db_url') || '',
        source: 'Android / Web Share Target',
      });
    }

    if (isShare || action === 'dreambeans') {
      params.delete('source');
      params.delete('db_title');
      params.delete('db_text');
      params.delete('db_url');
      if (action === 'dreambeans') params.delete('action');
      const qs = params.toString();
      const cleanPath = `${window.location.pathname}${qs ? `?${qs}` : ''}${window.location.hash || ''}`;
      window.history.replaceState({}, '', cleanPath);
    }

    return {
      openedViaShortcut: action === 'dreambeans' || Boolean(capturedBean),
      capturedBean,
    };
  } catch {
    return { openedViaShortcut: false, capturedBean: null };
  }
}

export function buildGamedayBriefForDreambeans(game, savedGames = [], familyRoster = []) {
  const away = game?.awayName || 'Away';
  const home = game?.homeName || 'Home';
  const aScore = Number(game?.awayScore ?? 0);
  const hScore = Number(game?.homeScore ?? 0);
  const dateStr = new Date().toLocaleDateString([], {
    weekday: 'long',
    year: 'numeric',
    month: 'long',
    day: 'numeric',
  });
  const plays = Array.isArray(game?.plays) ? game.plays : [];
  const scoringPlays = plays.filter((p) => Number(p?.points || 0) > 0).slice(-8);

  const lines = [
    `Sideline Family Gameday Brief — ${dateStr}`,
    `Matchup: ${away} ${aScore} vs ${home} ${hScore}`,
    `Division / Rulebook: ${game?.levelId || 'youth_flag'} • Status: ${String(game?.status || 'live').toUpperCase()}`,
  ];

  if (game?.title) {
    lines.push(`Game Note / Venue: ${game.title}`);
  }
  if (scoringPlays.length > 0) {
    lines.push('', 'Real Scoring & Play Highlights:');
    for (const sp of scoringPlays) {
      const who = sp.player ? ` (${sp.player})` : '';
      lines.push(`• ${sp.teamName || sp.side || ''} — ${sp.label || 'Score'} +${sp.points}${who}`);
    }
  } else if (plays.length > 0) {
    lines.push('', `Logged Plays This Game: ${plays.length}`);
  }

  if (Array.isArray(savedGames) && savedGames.length > 0) {
    lines.push('', `Saved Season Games on Record: ${savedGames.length}`);
  }
  if (Array.isArray(familyRoster) && familyRoster.length > 0) {
    const names = familyRoster
      .slice(0, 12)
      .map((p) => `${p.name}${p.number ? ` #${p.number}` : ''}${p.position ? ` (${p.position})` : ''}`)
      .join(', ');
    lines.push(`Active Family / Team Roster (${familyRoster.length}): ${names}`);
  }

  lines.push(
    '',
    'Sent manually from Sideline Family Football for Google Dreambeans personal story context (Gmail / Photos).'
  );
  return {
    subject: `[Sideline Family Football] ${away} ${aScore} - ${hScore} ${home} (${dateStr})`,
    body: lines.join('\n'),
  };
}

export function exportDreambeansPhotosCardPng(game, onDone) {
  const canvas = document.createElement('canvas');
  canvas.width = 1080;
  canvas.height = 1350;
  const ctx = canvas.getContext('2d');

  const drawCard = (bgImg) => {
    // Deep stadium night canvas
    ctx.fillStyle = '#070B10';
    ctx.fillRect(0, 0, 1080, 1350);

    if (bgImg) {
      ctx.save();
      ctx.globalAlpha = 0.34;
      const scale = Math.max(1080 / bgImg.width, 1350 / bgImg.height);
      const dw = bgImg.width * scale;
      const dh = bgImg.height * scale;
      ctx.drawImage(bgImg, (1080 - dw) / 2, (1350 - dh) / 2, dw, dh);
      ctx.restore();
    }

    const grad = ctx.createLinearGradient(0, 0, 0, 1350);
    grad.addColorStop(0, 'rgba(7,11,16,0.55)');
    grad.addColorStop(0.5, 'rgba(7,11,16,0.82)');
    grad.addColorStop(1, 'rgba(7,11,16,0.97)');
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, 1080, 1350);

    const awayCol = /^#[0-9A-Fa-f]{6}$/.test(game?.awayColor || '') ? game.awayColor : '#C44D21';
    const homeCol = /^#[0-9A-Fa-f]{6}$/.test(game?.homeColor || '') ? game.homeColor : '#1B5E3A';

    // Top accent bar
    ctx.fillStyle = '#FCC934';
    ctx.fillRect(72, 76, 130, 8);
    ctx.font = '800 26px system-ui, -apple-system, sans-serif';
    ctx.fillStyle = '#FCC934';
    ctx.fillText('SIDELINE FAMILY  •  GAMEDAY MEMORY CARD', 72, 126);

    const dateStr = new Date().toLocaleDateString([], {
      weekday: 'long',
      year: 'numeric',
      month: 'long',
      day: 'numeric',
    });
    ctx.font = '600 28px system-ui, -apple-system, sans-serif';
    ctx.fillStyle = '#B6C4D4';
    ctx.fillText(dateStr, 72, 172);

    // Away & Home score blocks
    const drawTeamPanel = (y, name, score, hex, tag) => {
      ctx.fillStyle = 'rgba(17, 26, 38, 0.92)';
      ctx.beginPath();
      ctx.roundRect(72, y, 936, 210, 28);
      ctx.fill();

      ctx.fillStyle = hex;
      ctx.beginPath();
      ctx.roundRect(72, y, 22, 210, [28, 0, 0, 28]);
      ctx.fill();

      ctx.font = '700 24px system-ui, -apple-system, sans-serif';
      ctx.fillStyle = '#93A5B8';
      ctx.fillText(tag, 126, y + 58);

      ctx.font = '900 54px system-ui, -apple-system, sans-serif';
      ctx.fillStyle = '#FFFFFF';
      ctx.fillText(String(name || 'Team').slice(0, 20), 126, y + 136);

      ctx.font = '900 112px system-ui, -apple-system, sans-serif';
      ctx.fillStyle = '#FCC934';
      ctx.textAlign = 'right';
      ctx.fillText(String(Number(score ?? 0)), 962, y + 146);
      ctx.textAlign = 'left';
    };

    drawTeamPanel(240, game?.awayName || 'Away', game?.awayScore ?? 0, awayCol, 'AWAY');
    drawTeamPanel(482, game?.homeName || 'Home', game?.homeScore ?? 0, homeCol, 'HOME');

    // Real Scoring Highlights Box
    ctx.fillStyle = 'rgba(15, 23, 34, 0.9)';
    ctx.beginPath();
    ctx.roundRect(72, 742, 936, 430, 26);
    ctx.fill();

    ctx.font = '800 25px system-ui, -apple-system, sans-serif';
    ctx.fillStyle = '#50E39A';
    ctx.fillText('REAL SCORING & SIDELINE HIGHLIGHTS', 112, 802);

    const plays = (Array.isArray(game?.plays) ? game.plays : [])
      .filter((p) => Number(p?.points || 0) > 0 || p?.player)
      .slice(-6);

    if (plays.length === 0) {
      ctx.font = '500 28px system-ui, -apple-system, sans-serif';
      ctx.fillStyle = '#93A5B8';
      ctx.fillText(
        `${game?.awayName || 'Away'} vs ${game?.homeName || 'Home'} • ${String(game?.status || 'Matchup').toUpperCase()}`,
        112,
        872
      );
    } else {
      let py = 864;
      for (const pl of plays) {
        const line = `• ${pl.teamName || ''} ${pl.label || 'Play'}${pl.points ? ` (+${pl.points})` : ''}${
          pl.player ? ` — ${pl.player}` : ''
        }`;
        ctx.font = '600 27px system-ui, -apple-system, sans-serif';
        ctx.fillStyle = '#E8EEF5';
        ctx.fillText(line.slice(0, 56), 112, py);
        py += 52;
      }
    }

    ctx.font = '600 23px system-ui, -apple-system, sans-serif';
    ctx.fillStyle = '#8CA0B5';
    ctx.fillText('Save to Google Photos to include in Google Dreambeans daily stories', 72, 1262);

    canvas.toBlob((blob) => {
      if (!blob) return;
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `SidelineFamily-Dreambeans-${Date.now()}.png`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(url), 1500);
      if (typeof onDone === 'function') onDone();
    }, 'image/png');
  };

  const img = new Image();
  img.crossOrigin = 'anonymous';
  img.onload = () => drawCard(img);
  img.onerror = () => drawCard(null);
  img.src = '/images/stadium-hero.jpg';
}

function pinBeanToOpponentScoutBook(bean, opponentName) {
  const opp = String(opponentName || '').trim() || 'Upcoming Opponent';
  try {
    const raw = localStorage.getItem(SCOUT_NOTES_KEY);
    const list = raw ? JSON.parse(raw) : [];
    const safeList = Array.isArray(list) ? list : [];
    const noteLine = `[Dreambeans] ${bean.title}${bean.body ? ` — ${bean.body}` : ''}${bean.url ? ` (${bean.url})` : ''}`;
    const existing = safeList.find((x) => String(x?.opponent || '').toLowerCase() === opp.toLowerCase());
    if (existing) {
      existing.counters = existing.counters ? `${existing.counters}\n${noteLine}` : noteLine;
      existing.updatedAt = new Date().toISOString();
    } else {
      safeList.unshift({
        id: `scout_${Date.now()}`,
        opponent: opp,
        offenseTendency: '',
        defenseTendency: '',
        keyPlayers: '',
        counters: noteLine,
        updatedAt: new Date().toISOString(),
      });
    }
    localStorage.setItem(SCOUT_NOTES_KEY, JSON.stringify(safeList));
    return true;
  } catch {
    return false;
  }
}

export function openDreambeansBridgeModal(game, savedGames, familyRoster, openModal, callbacks = {}) {
  let activeTab = getDreambeansLockerItems().length > 0 && callbacks.preferLockerTab ? 'locker' : 'bridge';

  const renderModal = () => {
    const items = getDreambeansLockerItems();
    const savedEmail = (() => {
      try {
        return localStorage.getItem(DREAMBEANS_EMAIL_KEY) || '';
      } catch {
        return '';
      }
    })();
    const brief = buildGamedayBriefForDreambeans(game, savedGames, familyRoster);
    const isAndroidBrowser = typeof navigator !== 'undefined' && /Android/i.test(navigator.userAgent || '');
    const androidIntentHref =
      'intent://dreambeans#Intent;scheme=https;package=com.google.android.apps.labs.lotus;S.browser_fallback_url=https%3A%2F%2Flabs.google%2Fdreambeans;end';

    const html = `
      <div class="oa-modal-section">
        <div class="pro-hub-row-between" style="flex-wrap:wrap;gap:8px;margin-bottom:12px;">
          <div>
            <div style="font-size:0.74rem;letter-spacing:0.09em;text-transform:uppercase;color:#fcc934;font-weight:800;">
              GOOGLE DREAMBEANS &harr; SIDELINE FAMILY BRIDGE
            </div>
            <div style="font-size:0.83rem;color:var(--text-muted);margin-top:2px;">
              Two-way sharing with Google Labs Dreambeans (<code>com.google.android.apps.labs.lotus</code>) — 100% manual &amp; opt-in.
            </div>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <a
              href="${isAndroidBrowser ? androidIntentHref : DREAMBEANS_WEB_URL}"
              target="${isAndroidBrowser ? '_self' : '_blank'}"
              rel="noopener noreferrer"
              class="photo-glass-btn photo-glass-btn--gold"
              style="text-decoration:none;"
            >Open Google Dreambeans &nearr;</a>
            <a
              href="${DREAMBEANS_PLAY_URL}"
              target="_blank"
              rel="noopener noreferrer"
              class="photo-glass-btn"
              style="text-decoration:none;"
            >Play Store</a>
          </div>
        </div>

        <div class="telemetry-tabs-bar" style="margin-bottom:12px;">
          <button type="button" class="telemetry-tab-btn ${activeTab === 'bridge' ? 'active' : ''}" data-db-tab="bridge">
            Send Context to Dreambeans
          </button>
          <button type="button" class="telemetry-tab-btn ${activeTab === 'locker' ? 'active' : ''}" data-db-tab="locker">
            Dreambeans Story Locker (${items.length})
          </button>
        </div>

        ${
          activeTab === 'bridge'
            ? `
          <div class="panel-card" style="padding:12px;margin-bottom:10px;">
            <div style="font-size:0.76rem;font-weight:800;color:#50e39a;text-transform:uppercase;letter-spacing:0.07em;margin-bottom:4px;">
              1. GOOGLE PHOTOS STORY CARD (FOR DREAMBEANS VISUAL STORIES)
            </div>
            <div style="font-size:0.83rem;color:var(--text-muted);margin-bottom:10px;">
              Dreambeans builds illustrated daily stories from your opted-in <strong>Google Photos</strong> library. Export a 1080&times;1350 Gameday Memory Card of <strong>${esc(
                `${game?.awayName || 'Away'} ${Number(game?.awayScore ?? 0)} - ${Number(game?.homeScore ?? 0)} ${game?.homeName || 'Home'}`
              )}</strong> to save into your Google Photos album.
            </div>
            <button type="button" id="btn-db-export-photo-card" class="primary-btn" style="width:100%;">
              Download Gameday Story Card (.PNG for Google Photos)
            </button>
          </div>

          <div class="panel-card" style="padding:12px;margin-bottom:10px;">
            <div style="font-size:0.76rem;font-weight:800;color:#fcc934;text-transform:uppercase;letter-spacing:0.07em;margin-bottom:4px;">
              2. GMAIL SELF-BRIEF (FOR OVERNIGHT DREAMBEANS CURATION)
            </div>
            <div style="font-size:0.83rem;color:var(--text-muted);margin-bottom:8px;">
              Send a structured gameday &amp; roster brief to your own Gmail (zero automatic Calendar entries) so Dreambeans can brew morning stories, tailgate ideas, and post-game highlights.
            </div>
            <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:8px;">
              <input
                id="inp-db-self-email"
                type="email"
                class="text-input"
                placeholder="Your Gmail address (optional, saved on device)"
                value="${esc(savedEmail)}"
                style="flex:1;min-width:210px;"
              />
              <button type="button" id="btn-db-open-gmail-web" class="photo-glass-btn photo-glass-btn--gold">Compose in Gmail</button>
              <button type="button" id="btn-db-open-mailto" class="photo-glass-btn">Mail App</button>
            </div>
            <textarea id="txt-db-brief-preview" rows="5" class="text-input" readonly style="font-size:0.78rem;opacity:0.9;">${esc(
              brief.body
            )}</textarea>
          </div>
        `
            : `
          <div class="panel-card" style="padding:12px;margin-bottom:12px;">
            <div style="font-size:0.75rem;font-weight:800;color:#fcc934;text-transform:uppercase;letter-spacing:0.07em;margin-bottom:6px;">
              SAVE A SHARED DREAMBEANS STORY LINK OR IDEA
            </div>
            <div style="font-size:0.81rem;color:var(--text-muted);margin-bottom:8px;">
              On your Pixel phone, tap <strong>Share &rarr; Sideline Family</strong> directly inside the Google Dreambeans app, or paste any Dreambeans story link / idea below:
            </div>
            <div style="display:grid;gap:7px;">
              <input id="inp-db-bean-title" type="text" class="text-input" placeholder="Story title or football idea (e.g. Saturday Tailgate / RedZone Drill)..." />
              <div style="display:flex;gap:8px;flex-wrap:wrap;">
                <input id="inp-db-bean-url" type="text" class="text-input" placeholder="Dreambeans story link or notes..." style="flex:1;min-width:190px;" />
                <button type="button" id="btn-db-save-bean" class="primary-btn">+ Save to Locker</button>
              </div>
            </div>
          </div>

          ${
            items.length === 0
              ? `<div class="empty-state">Your Dreambeans Locker is empty. Tap <strong>Share &rarr; Sideline Family</strong> inside Google Dreambeans on your Pixel (or save a link above) to collect stories and gameday ideas here.</div>`
              : `<div style="display:grid;gap:8px;">
                  ${items
                    .map(
                      (b, idx) => `
                    <div class="panel-card" style="padding:11px 12px;">
                      <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
                        <div>
                          <strong style="color:#fcc934;font-size:0.92rem;">${esc(b.title)}</strong>
                          <div style="font-size:0.73rem;color:var(--text-muted);">
                            ${esc(b.source || 'Google Dreambeans')} • ${esc(new Date(b.savedAt).toLocaleString())}
                          </div>
                        </div>
                        <button type="button" class="inline-action-btn" data-db-del="${idx}">✕</button>
                      </div>
                      ${b.body ? `<div style="font-size:0.83rem;color:#e8eef5;margin-top:6px;white-space:pre-wrap;">${esc(b.body)}</div>` : ''}
                      <div style="display:flex;gap:6px;flex-wrap:wrap;margin-top:9px;">
                        ${
                          b.url
                            ? `<a href="${esc(b.url)}" target="_blank" rel="noopener noreferrer" class="photo-glass-btn photo-glass-btn--gold" style="text-decoration:none;font-size:0.75rem;">Open Story Link &nearr;</a>`
                            : ''
                        }
                        <button type="button" class="photo-glass-btn" style="font-size:0.75rem;" data-db-pin-scout="${idx}">
                          Pin to ${esc(game?.awayName || 'Opponent')} Scout Book
                        </button>
                        <button type="button" class="photo-glass-btn" style="font-size:0.75rem;" data-db-pin-game="${idx}">
                          Set as Game Note
                        </button>
                      </div>
                    </div>`
                    )
                    .join('')}
                </div>`
          }
        `
        }
      </div>
    `;

    openModal('Google Dreambeans Bridge & Locker', html);

    document.querySelectorAll('[data-db-tab]').forEach((btn) => {
      btn.addEventListener('click', () => {
        activeTab = btn.getAttribute('data-db-tab') || 'bridge';
        renderModal();
      });
    });

    document.getElementById('btn-db-export-photo-card')?.addEventListener('click', () => {
      exportDreambeansPhotosCardPng(game, () => {
        if (typeof callbacks.onNotify === 'function') {
          callbacks.onNotify('Saved Gameday Story PNG — upload/sync to Google Photos for Dreambeans!');
        }
      });
    });

    const persistEmailInput = () => {
      const em = document.getElementById('inp-db-self-email')?.value.trim() || '';
      try {
        localStorage.setItem(DREAMBEANS_EMAIL_KEY, em);
      } catch {
        // ignore
      }
      return em;
    };

    document.getElementById('btn-db-open-gmail-web')?.addEventListener('click', () => {
      const em = persistEmailInput();
      const gmailUrl =
        `https://mail.google.com/mail/?view=cm&fs=1` +
        (em ? `&to=${encodeURIComponent(em)}` : '') +
        `&su=${encodeURIComponent(brief.subject)}` +
        `&body=${encodeURIComponent(brief.body)}`;
      window.open(gmailUrl, '_blank', 'noopener,noreferrer');
    });

    document.getElementById('btn-db-open-mailto')?.addEventListener('click', () => {
      const em = persistEmailInput();
      window.location.href =
        `mailto:${encodeURIComponent(em)}?subject=${encodeURIComponent(brief.subject)}&body=${encodeURIComponent(brief.body)}`;
    });

    document.getElementById('btn-db-save-bean')?.addEventListener('click', () => {
      const title = document.getElementById('inp-db-bean-title')?.value.trim() || '';
      const rawUrlOrNotes = document.getElementById('inp-db-bean-url')?.value.trim() || '';
      if (!title && !rawUrlOrNotes) return;
      const detectedUrl = extractFirstUrl(rawUrlOrNotes);
      addSharedDreambeanItem({
        title,
        text: rawUrlOrNotes,
        url: detectedUrl,
        source: 'Manual Dreambeans Clip',
      });
      renderModal();
    });

    document.querySelectorAll('[data-db-del]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const idx = Number(btn.getAttribute('data-db-del'));
        const next = getDreambeansLockerItems().filter((_, i) => i !== idx);
        saveDreambeansLockerItems(next);
        renderModal();
      });
    });

    document.querySelectorAll('[data-db-pin-scout]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const idx = Number(btn.getAttribute('data-db-pin-scout'));
        const bean = getDreambeansLockerItems()[idx];
        if (!bean) return;
        if (pinBeanToOpponentScoutBook(bean, game?.awayName || 'Opponent')) {
          if (typeof callbacks.onScoutUpdated === 'function') callbacks.onScoutUpdated();
          if (typeof callbacks.onNotify === 'function') {
            callbacks.onNotify(`Pinned Dreambeans story to ${game?.awayName || 'Opponent'} Scout Book!`);
          }
        }
      });
    });

    document.querySelectorAll('[data-db-pin-game]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const idx = Number(btn.getAttribute('data-db-pin-game'));
        const bean = getDreambeansLockerItems()[idx];
        if (!bean) return;
        if (typeof callbacks.onPinToGameTitle === 'function') {
          callbacks.onPinToGameTitle(bean.title);
        }
      });
    });
  };

  renderModal();
}
