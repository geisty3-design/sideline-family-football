// Official Berks Area Youth Football League (BAYFL) 2026 Bylaws (Rev. 7/10/2026, Approved Aug 18, 2026)
// & Rules Handbook module — with built-in 2026 -> 2027 Season Switcher & Member Club Editor.

export const DEFAULT_BAYFL_2026_CLUBS = [
  {
    id: 'fleetwood',
    organization: 'Fleetwood',
    mascot: 'Tigers',
    territory: 'Fleetwood School District',
    uniformSpec: 'Red Jersey • White Pants • White Helmet',
    primaryHex: '#C8102E',
    charterMember: true,
    active: true,
  },
  {
    id: 'hamburg',
    organization: 'Hamburg',
    mascot: 'Hawks',
    territory: 'Hamburg School District',
    uniformSpec: 'White Jersey • Black Pants • Red Helmet',
    primaryHex: '#B31B1B',
    charterMember: true,
    active: true,
  },
  {
    id: 'oley_valley',
    organization: 'Oley Valley',
    mascot: 'Lynx',
    territory: 'Antietam, Exeter & Oley Valley SD',
    uniformSpec: 'Blue/White Jersey • Grey Pants • White Helmet',
    primaryHex: '#1D4ED8',
    charterMember: true,
    active: true,
  },
  {
    id: 'schuylkill_valley',
    organization: 'Schuylkill Valley',
    mascot: 'Panthers',
    territory: 'Schuylkill Valley School District',
    uniformSpec: 'Black/Red Jersey • Black Pants • Black Helmet',
    primaryHex: '#DC2626',
    charterMember: true,
    active: true,
  },
  {
    id: 'blue_mountain',
    organization: 'Blue Mountain',
    mascot: 'Eagles',
    territory: 'Blue Mountain SD (Reinstated 5/2025)',
    uniformSpec: 'Blue Jersey • Blue Pants • Blue Helmet',
    primaryHex: '#0E4D92',
    charterMember: false,
    active: true,
  },
  {
    id: 'conrad_weiser',
    organization: 'Conrad Weiser',
    mascot: 'Little Scouts',
    territory: 'Conrad Weiser School District',
    uniformSpec: 'Blue Jersey • Grey Pants • White Helmet',
    primaryHex: '#1E40AF',
    charterMember: false,
    active: true,
  },
  {
    id: 'kutztown',
    organization: 'Kutztown Brandywine',
    mascot: 'Cougars',
    territory: 'Kutztown & Brandywine SD',
    uniformSpec: 'Navy/Maroon Jersey • Navy Pants • White Helmet',
    primaryHex: '#7A1C33',
    charterMember: false,
    active: true,
  },
  {
    id: 'lebanon_cedar',
    organization: 'Lebanon Cedar',
    mascot: 'Lions',
    territory: 'Lebanon School District (Joined 5/2025)',
    uniformSpec: 'Blue/Red Jersey • White Pants • Blue Helmet',
    primaryHex: '#0B4F9E',
    charterMember: false,
    active: true,
  },
  {
    id: 'muhlenberg',
    organization: 'Muhlenberg',
    mascot: 'Muhls',
    territory: 'Muhlenberg School District',
    uniformSpec: 'Navy/White Jersey • Navy/White Pants • Gold Helmet',
    primaryHex: '#162E5C',
    charterMember: false,
    active: true,
  },
  {
    id: 'myerstown',
    organization: 'Myerstown',
    mascot: 'Panthers',
    territory: 'ELCO School District',
    uniformSpec: 'Black/Red Jersey • Black Pants • Red Helmet',
    primaryHex: '#991B1B',
    charterMember: false,
    active: true,
  },
  {
    id: 'reading_nightmare',
    organization: 'Reading',
    mascot: 'Nightmare',
    territory: 'Reading School District',
    uniformSpec: 'Purple/Green Jersey • Black Pants • Black Helmet',
    primaryHex: '#5B21B6',
    charterMember: false,
    active: true,
  },
  {
    id: 'twin_valley',
    organization: 'Twin Valley',
    mascot: 'Raiders',
    territory: 'Twin Valley School District',
    uniformSpec: 'White/Green Jersey • Green Pants • White Helmet',
    primaryHex: '#166534',
    charterMember: false,
    active: true,
  },
];

export const BAYFL_DIVISIONS_META = [
  {
    levelId: 'bayfl_flag',
    badge: 'FLAG (8v8)',
    title: 'BAYFL Flag Football',
    ageCutoff: 'May not turn 7 prior to July 1st • Soft-shell headgear & 14"+ popper flags',
    scheduleSlot: 'Saturdays @ 9:30 AM • 2×25-min running halves (10-min halftime)',
    coachesAndBlitz: 'Up to 3 coaches on field (10 yds back) • Def 5 yds off LOS • Max 2 TDs/player per half!',
    ballAndPunt: '80×30 yd field (start own 10, cross midfield 40) • 30-yd / half-dist coach punt',
  },
  {
    levelId: 'bayfl_mighty_jv',
    badge: 'MIGHTY MITES • JV',
    title: 'BAYFL Mighty Mites JV',
    ageCutoff: 'May not turn 9 prior to July 1st • Min 6 plays per JV player',
    scheduleSlot: 'Saturdays @ 10:30 AM (1st game) • 4×8-min quarters • 45s play clock',
    coachesAndBlitz: '2 coaches on field (5 yds back) • Max 6 on LOS • NO blitzing (15-yd foul)',
    ballAndPunt: 'Wilson K-2 / GST K-2 • No kickoffs (all drives start own 40) • 20-yd Walk-Off Punt',
  },
  {
    levelId: 'bayfl_mighty_varsity',
    badge: 'MIGHTY MITES • VARSITY',
    title: 'BAYFL Mighty Mites Varsity',
    ageCutoff: 'May not turn 9 prior to July 1st • Standings & Championship eligible',
    scheduleSlot: 'Sundays (3rd game after Midgets & Mites) • 4×8-min quarters • 45s play clock',
    coachesAndBlitz: '2 coaches on field (5 yds back) • Max 6 on LOS • NO blitzing (15-yd foul)',
    ballAndPunt: 'Wilson K-2 / GST K-2 • Kickoff starts halves; post-score drives start own 40',
  },
  {
    levelId: 'bayfl_mites_jv',
    badge: 'MITES • JV',
    title: 'BAYFL Mites JV',
    ageCutoff: 'May not turn 11 prior to July 1st • Min 6 plays per JV player',
    scheduleSlot: 'Saturdays (2nd game after Mighty Mites JV) • 4×8-min quarters • 45s play clock',
    coachesAndBlitz: '1 coach on field (5 yds back) • Max 6 on LOS • NO blitzing at JV Mites',
    ballAndPunt: 'Wilson K-2 / GST K-2 • Standard kickoffs • 20-yd Walk-Off Punt option',
  },
  {
    levelId: 'bayfl_mites_varsity',
    badge: 'MITES • VARSITY',
    title: 'BAYFL Mites Varsity',
    ageCutoff: 'May not turn 11 prior to July 1st • Standings & Championship eligible',
    scheduleSlot: 'Sundays (2nd game after Midgets) • 4×8-min quarters • 45s play clock',
    coachesAndBlitz: '0 coaches on field • Blitzing ALLOWED • Max 6 on LOS (9-2 inside 10)',
    ballAndPunt: 'Wilson K-2 / GST K-2 • Full kickoffs & punts • Report score within 12 hrs',
  },
  {
    levelId: 'bayfl_midgets_jv',
    badge: 'MIDGETS • JV',
    title: 'BAYFL Midgets JV',
    ageCutoff: 'May not turn 13 prior to July 1st • 8th graders INELIGIBLE • Min 6 JV plays',
    scheduleSlot: 'Saturdays (3rd game after Mites JV) • 4×8-min quarters • 45s play clock',
    coachesAndBlitz: '0 coaches on field • Blitzing ALLOWED • Tweener >50% Varsity rule',
    ballAndPunt: 'Wilson GST TDJ (Leather/Composite) • Standard kickoffs & PIAA punts',
  },
  {
    levelId: 'bayfl_midgets_varsity',
    badge: 'MIDGETS • VARSITY',
    title: 'BAYFL Midgets Varsity',
    ageCutoff: 'May not turn 13 prior to July 1st • 8th graders strictly INELIGIBLE',
    scheduleSlot: 'Sundays @ 12:30 PM (Opening Varsity game) • 4×8-min quarters • 45s play clock',
    coachesAndBlitz: '0 coaches on field • Blitzing ALLOWED • Max 6 on LOS (9-2 inside 10)',
    ballAndPunt: 'Wilson GST TDJ (Leather/Composite) • PIAA Overtime in Playoffs/Champ ONLY',
  },
];

export const BAYFL_BYLAWS_2026_DIGEST = [
  '2026 Bylaws Revision (7/10/2026, Approved Aug 18, 2026) • Board: Pres. Ryan Horvath, VP Tony Garipoli, Sec/Treas. Jennifer Lawhorne, Sgt. at Arms Lester Kissinger.',
  'Article VII Age Cutoffs (July 1st): Flag <7 • Mighty Mites <9 • Mites <11 • Midgets <13 (8th grade students strictly ineligible regardless of age; dual Jr. High participation forfeits games).',
  'Article VII Rosters: Final digital roster + government-seal birth certificates due prior to Week 1 (forfeit each week until submitted). Last day to add players is Sept 30th.',
  'Article IX Schedule: Saturday Flag @ 9:30 AM; Saturday JV @ 10:30 AM (Mighty Mites → Mites → Midgets); Sunday Varsity @ 12:30 PM (Midgets → Mites → Mighty Mites). No game starts after 9:00 PM.',
  'Scoring & Mercy Rule: TD = 6, Run/Pass PAT = +1, Run/Pass PAT from 5-yd = +2, Kicked PAT = +2, FG = +3. Continuous Mercy Clock at 22+ pts after Halftime (mandatory PIAA at 35+).',
  'Standings & Playoffs: Win = 2 pts, Tie = 1 pt, Loss = 0 pts (total points scored/allowed NEVER used in tiebreakers). PIAA 10-yd Overtime in Playoffs & Championship ONLY.',
  'Article X Coach Certifications & Clearances: 1st-year coaches must complete USA Football. Returning coaches: USA Football, NFHS (Concussion/Heat/Cardiac), or Sports Safety Intl + PA State Police, Child Abuse & FBI clearances by July meeting.',
  'Articles XIV & XV Protests & Ejections: Protests within 24 hrs ($100 fee); Appeals within 24 hrs ($250 refundable fee). Ejection = 1-week suspension (Tweener ejected Sat JV = 7 full days through following Sunday); 2nd ejection = season.',
];

export function isBayflLevel(levelId) {
  return typeof levelId === 'string' && levelId.startsWith('bayfl_');
}

export function isBayflWalkOff20PuntLevel(levelId) {
  return levelId === 'bayfl_mighty_jv' || levelId === 'bayfl_mites_jv';
}

export function loadBayflSeasonConfig() {
  try {
    const year = localStorage.getItem('bayfl_season_year') || '2026';
    const notes = localStorage.getItem('bayfl_season_notes') || '';
    const playoffMode = localStorage.getItem('bayfl_playoff_ot_mode') === 'true';
    const rawClubs = localStorage.getItem('bayfl_clubs_json_v1');
    const clubs = rawClubs ? JSON.parse(rawClubs) : DEFAULT_BAYFL_2026_CLUBS;
    return {
      seasonYear: year,
      seasonNotes: notes,
      playoffMode,
      clubs: Array.isArray(clubs) && clubs.length > 0 ? clubs : DEFAULT_BAYFL_2026_CLUBS,
    };
  } catch {
    return {
      seasonYear: '2026',
      seasonNotes: '',
      playoffMode: false,
      clubs: DEFAULT_BAYFL_2026_CLUBS,
    };
  }
}

export function saveBayflSeasonConfig({ seasonYear, seasonNotes, playoffMode, clubs }) {
  try {
    if (seasonYear !== undefined) localStorage.setItem('bayfl_season_year', seasonYear || '2026');
    if (seasonNotes !== undefined) localStorage.setItem('bayfl_season_notes', seasonNotes || '');
    if (playoffMode !== undefined) localStorage.setItem('bayfl_playoff_ot_mode', String(Boolean(playoffMode)));
    if (Array.isArray(clubs)) localStorage.setItem('bayfl_clubs_json_v1', JSON.stringify(clubs));
  } catch {
    // Ignored
  }
}
