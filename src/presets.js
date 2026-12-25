// Complete American Football rulesets, official penalty enforcement catalogs,
// play/throw clocks, and overtime rules from Youth Flag Football to Pro NFL.

const FLAG_PENALTIES = [
  {
    id: 'flag_guarding',
    name: 'Flag Guarding / Shielding',
    against: 'offense',
    yards: 5,
    lossOfDown: true,
    autoFirstDown: false,
    ruleNote: 'Ball carrier blocks defender from pulling flag (-5 yds from spot & Loss of Down).',
  },
  {
    id: 'illegal_run_nrz',
    name: 'Illegal Run in No-Run Zone',
    against: 'offense',
    yards: 5,
    lossOfDown: true,
    autoFirstDown: false,
    ruleNote: 'Handoff or QB run inside 5-yard No-Run Zone (-5 yds & Loss of Down).',
  },
  {
    id: 'pass_clock_7s',
    name: '7-Second Pass Clock Violation',
    against: 'offense',
    yards: 0,
    lossOfDown: true,
    autoFirstDown: false,
    ruleNote: 'QB fails to release pass within 7 seconds (Dead ball at LOS & Loss of Down).',
  },
  {
    id: 'diving_jumping',
    name: 'Diving / Hurdling to Advance',
    against: 'offense',
    yards: 5,
    lossOfDown: true,
    autoFirstDown: false,
    ruleNote: 'Runner dives or hurdles to gain extra yards (-5 yds & Loss of Down).',
  },
  {
    id: 'false_start_flag',
    name: 'False Start / Illegal Motion',
    against: 'offense',
    yards: 5,
    lossOfDown: false,
    autoFirstDown: false,
    ruleNote: 'Dead-ball movement before snap (-5 yds, replay down).',
  },
  {
    id: 'illegal_rush_7yd',
    name: 'Illegal Rush (Inside 7-Yd Marker)',
    against: 'defense',
    yards: 5,
    lossOfDown: false,
    autoFirstDown: true,
    ruleNote: 'Defender rushes QB without starting 7+ yards behind LOS (+5 yds & Automatic 1st Down).',
  },
  {
    id: 'illegal_contact_tackling',
    name: 'Illegal Contact / Stripping / Tackling',
    against: 'defense',
    yards: 10,
    lossOfDown: false,
    autoFirstDown: true,
    ruleNote: 'Holding runner, stripping ball, or physical tackle (+10 yds & Automatic 1st Down).',
  },
  {
    id: 'dpi_flag',
    name: 'Defensive Pass Interference',
    against: 'defense',
    yards: 10,
    lossOfDown: false,
    autoFirstDown: true,
    ruleNote: 'Contact hindering eligible receiver (+10 yds & Automatic 1st Down).',
  },
];

const PASSING_7V7_PENALTIES = [
  {
    id: 'sack_4sec',
    name: '4.0-Second QB Throw Violation (Sack)',
    against: 'offense',
    yards: 0,
    lossOfDown: true,
    autoFirstDown: false,
    ruleNote: 'Ball not released before 4.0s buzzer (Dead at spot & Loss of Down).',
  },
  {
    id: 'blocking_pick',
    name: 'Offensive Pass Interference / Blocking',
    against: 'offense',
    yards: 10,
    lossOfDown: true,
    autoFirstDown: false,
    ruleNote: 'Illegal receiver screen/pick or downfield blocking (-10 yds & Loss of Down).',
  },
  {
    id: 'false_start_7v7',
    name: 'False Start / Illegal Run Play',
    against: 'offense',
    yards: 5,
    lossOfDown: false,
    autoFirstDown: false,
    ruleNote: 'Pre-snap flinch or prohibited rushing play (-5 yds, replay down).',
  },
  {
    id: 'def_holding_7v7',
    name: 'Defensive Holding / Jamming Past 5 Yds',
    against: 'defense',
    yards: 5,
    lossOfDown: false,
    autoFirstDown: true,
    ruleNote: 'Grabbing receiver route (+5 yds & Automatic 1st Down).',
  },
  {
    id: 'dpi_7v7',
    name: 'Defensive Pass Interference',
    against: 'defense',
    yards: 15,
    lossOfDown: false,
    autoFirstDown: true,
    ruleNote: 'Early contact while pass is in flight (+15 yds & Automatic 1st Down).',
  },
];

function buildTacklePenalties(ruleSetType) {
  // ruleSetType: 'nfhs' | 'ncaa' | 'nfl'
  const isNfl = ruleSetType === 'nfl';
  const isNcaa = ruleSetType === 'ncaa';
  return [
    {
      id: 'false_start',
      name: 'False Start / Delay of Game / Illegal Formation',
      against: 'offense',
      yards: 5,
      lossOfDown: false,
      autoFirstDown: false,
      ruleNote: 'Pre-snap offensive foul or expired play clock (-5 yds, replay down).',
    },
    {
      id: 'offsides',
      name: 'Offsides / Encroachment / Neutral Zone',
      against: 'defense',
      yards: 5,
      lossOfDown: false,
      autoFirstDown: false,
      ruleNote: 'Defender in neutral zone (+5 yds; 1st Down only if 5 yds reaches line-to-gain).',
    },
    {
      id: 'off_holding',
      name: 'Offensive Holding',
      against: 'offense',
      yards: 10,
      lossOfDown: false,
      autoFirstDown: false,
      ruleNote: 'Illegal grab by blocker (-10 yds, replay down).',
    },
    {
      id: 'opi',
      name: 'Offensive Pass Interference (OPI)',
      against: 'offense',
      yards: isNfl ? 10 : 15,
      lossOfDown: false,
      autoFirstDown: false,
      ruleNote: isNfl
        ? 'NFL rule: -10 yards from previous spot, replay down.'
        : 'HS / College rule: -15 yards from previous spot, replay down.',
    },
    {
      id: 'intentional_grounding',
      name: 'Intentional Grounding',
      against: 'offense',
      yards: 10,
      lossOfDown: true,
      autoFirstDown: false,
      canBeEndzoneSafety: true,
      ruleNote: 'Throwing pass away under pressure inside tackle box (-10 yds & Loss of Down; Safety if in own endzone).',
    },
    {
      id: 'def_holding',
      name: 'Defensive Holding',
      against: 'defense',
      yards: isNfl ? 5 : 10,
      lossOfDown: false,
      autoFirstDown: isNfl || isNcaa,
      ruleNote: isNfl
        ? 'NFL rule: +5 yards & Automatic 1st Down.'
        : isNcaa
          ? 'NCAA rule: +10 yards & Automatic 1st Down.'
          : 'NFHS High School rule: +10 yards (1st Down awarded if penalty crosses line-to-gain).',
    },
    {
      id: 'dpi',
      name: isNfl ? 'Defensive Pass Interference (Spot Foul)' : 'Defensive Pass Interference (15 Yds)',
      against: 'defense',
      yards: 15,
      isSpotFoul: isNfl,
      lossOfDown: false,
      autoFirstDown: isNfl || isNcaa,
      ruleNote: isNfl
        ? 'NFL rule: Spot Foul at point of interference (enter custom spot yards if >15) & Automatic 1st Down!'
        : isNcaa
          ? 'NCAA rule: +15 yards (or spot if under 15 yds) & Automatic 1st Down!'
          : 'NFHS High School rule: +15 yards from previous spot (no automatic 1st down if >15 yds to go!).',
    },
    {
      id: 'personal_foul',
      name: 'Face Mask / Roughing Passer / Horse-Collar / Unnecessary Roughness',
      against: 'defense',
      yards: 15,
      lossOfDown: false,
      autoFirstDown: true,
      ruleNote: 'Major safety personal foul (+15 yds & Automatic 1st Down; half-distance inside the 30).',
    },
    {
      id: 'unsportsmanlike_off',
      name: 'Offensive Personal Foul / Unsportsmanlike / Chop Block',
      against: 'offense',
      yards: 15,
      lossOfDown: false,
      autoFirstDown: false,
      ruleNote: 'Major offensive foul (-15 yds; half-distance inside own 30).',
    },
  ];
}

const BAYFL_FLAG_PENALTIES = [
  {
    id: 'bayfl_flag_offside',
    name: 'Blatant / Repeated Offside (BAYFL Flag)',
    against: 'defense',
    yards: 5,
    lossOfDown: false,
    autoFirstDown: false,
    ruleNote: 'BAYFL Flag Rule M/N: Defenders must remain 5 yds off LOS; blatant/repeated offsides = +5 yds.',
  },
  {
    id: 'bayfl_flag_roughness',
    name: 'Tackling / Leaving Feet / Block Below Waist / Roughing',
    against: 'defense',
    yards: 10,
    lossOfDown: false,
    autoFirstDown: true,
    ruleNote: 'BAYFL Flag Rule M/N: Physical tackle, tripping, leaving feet, or roughing passer = +10 yds.',
  },
  {
    id: 'bayfl_flag_off_rough',
    name: 'Offensive Stiff-Arm / Forearm / Diving / Tackle Block',
    against: 'offense',
    yards: 10,
    lossOfDown: true,
    autoFirstDown: false,
    ruleNote: 'BAYFL Flag Rule M/N/W: Runner leaving feet, stiff-arming, or tackle-style block = -10 yds & Loss of Down.',
  },
  {
    id: 'bayfl_flag_2td_cap',
    name: '2-TD-Per-Half Player Violation (BAYFL Rule BB)',
    against: 'offense',
    yards: 0,
    lossOfDown: true,
    autoFirstDown: false,
    ruleNote: 'BAYFL Flag Rule BB: Player with 2 TDs in current half carried/caught past LOS — gain wiped & Loss of Down!',
  },
  {
    id: 'bayfl_flag_screen_off',
    name: 'Illegal Screen Block / Hand-Slap (2nd Offense - Off)',
    against: 'offense',
    yards: 0,
    lossOfDown: true,
    autoFirstDown: false,
    ruleNote: 'BAYFL Flag Rules O & R: Outstretched arms/shoving or slapping defender hands after warning = Loss of Down.',
  },
  {
    id: 'bayfl_flag_screen_def',
    name: 'Push Out of Bounds / Run Through Screen (2nd Offense - Def)',
    against: 'defense',
    yards: 5,
    lossOfDown: false,
    autoFirstDown: true,
    ruleNote: 'BAYFL Flag Rules O & R: Pushing runner OOB instead of pulling flag after warning = Automatic 1st Down.',
  },
  {
    id: 'bayfl_flag_delay',
    name: 'Continuous Play Delay (>35–45s After Warning)',
    against: 'offense',
    yards: 0,
    lossOfDown: true,
    autoFirstDown: false,
    ruleNote: 'BAYFL Flag Rule U: 30s to snap once spotted; repeated >35–45s delay after coach warning = Loss of Down.',
  },
  {
    id: 'bayfl_flag_dpi',
    name: 'Defensive Pass Interference (Spot Foul)',
    against: 'defense',
    yards: 10,
    lossOfDown: false,
    autoFirstDown: true,
    isSpotFoul: true,
    ruleNote: 'BAYFL Flag Rule W.g: Contact hindering receiver = Possession & Automatic 1st Down at Spot of Foul.',
  },
];

function buildBayflTacklePenalties(blitzAllowed) {
  const list = [];
  if (!blitzAllowed) {
    list.push({
      id: 'bayfl_illegal_blitz',
      name: 'Illegal Blitz + Coach Unsportsmanlike Warning',
      against: 'defense',
      yards: 15,
      lossOfDown: false,
      autoFirstDown: true,
      ruleNote:
        'BAYFL Mighty Mites & JV Mites Rule: Moving forward toward LOS prior to snap = +15 yds, Auto 1st Down & Head Coach Warning!',
    });
  }
  list.push(
    {
      id: 'bayfl_def_scheme',
      name: 'Illegal Defensive Formation (>6 on LOS / LBs <3 Yds)',
      against: 'defense',
      yards: 5,
      lossOfDown: false,
      autoFirstDown: false,
      ruleNote:
        'BAYFL Sec. 10: Max 6 defenders on LOS & LBs 3+ yds back outside 10-yd line (9-2 allowed inside 10) = +5 yds Illegal Procedure.',
    },
    {
      id: 'bayfl_delay_lod',
      name: '45s Play Clock Delay (2nd+ Violation = Loss of Down!)',
      against: 'offense',
      yards: 0,
      lossOfDown: true,
      autoFirstDown: false,
      ruleNote:
        'BAYFL Sec. 9: 45s play clock with 5s ref warning — 1st violation is a warning; subsequent violations = Loss of Down!',
    },
    ...buildTacklePenalties('nfhs')
  );
  return list;
}

const BAYFL_TACKLE_SCORING = [
  { id: 'td', label: 'Touchdown', points: 6, note: 'BAYFL: +1 Run/Pass, +2 from 5-Yd, or +2 Kick!', isTD: true },
  { id: 'kick_pat2', label: 'Kicked PAT (+2)', points: 2, note: 'BAYFL Sec. 3: Kicking PAT = 2 pts' },
  { id: 'try2_5yd', label: '5-Yd Run/Pass PAT (+2)', points: 2, note: 'BAYFL Sec. 3: From 5-yd line = 2 pts' },
  { id: 'run_pat1', label: 'Run / Pass PAT (+1)', points: 1, note: 'BAYFL Sec. 3: Standard try = 1 pt' },
  { id: 'fg', label: 'Field Goal', points: 3, note: 'BAYFL Sec. 3: 3 pts through uprights' },
  { id: 'safety', label: 'Safety', points: 2, note: '2 pts + free kick' },
];

const BAYFL_TACKLE_PATS = [
  { label: '+1 Run/Pass PAT', points: 1 },
  { label: '+2 Run/Pass (5-Yd Line)', points: 2 },
  { label: '+2 Kicked PAT', points: 2 },
  { label: 'No Good (0)', points: 0 },
];

export const FOOTBALL_LEVELS = [
  {
    id: 'bayfl_flag',
    shortName: 'BAYFL Flag (8v8)',
    subLabel: 'U7 Jul 1 • Sat 9:30a',
    fullName: 'BAYFL Flag Football (8v8 • 2026 Bylaws & Rules Handbook)',
    totalPeriods: 2,
    periodType: 'Half',
    periodMinutes: 25,
    timeoutsPerHalf: 2,
    fieldLength: 80,
    defaultStartYard: 10,
    firstDownMode: 'midfield',
    noRunZones: true,
    mercyDiff: 0,
    playClockPresets: [
      { label: '30s Play Clock', seconds: 30, tenths: false },
      { label: '40s Timeout', seconds: 40, tenths: false },
    ],
    overtimeRule: {
      mode: 'conversion_shootout',
      spotFromGoal: 5,
      title: 'BAYFL Flag Friendly (No Playoffs / Trophies)',
      summary:
        'BAYFL Flag emphasizes skill development & fun (Rule HH). Optional untimed +1 (5-yd) or +2 (12-yd) shootout if desired.',
    },
    scoringPlays: [
      { id: 'td', label: 'Touchdown', points: 6, note: 'Max 2 TDs per player/half (Rule BB)!', isTD: true },
      { id: 'xp1', label: '1-Pt Try (5-Yd)', points: 1, note: 'BAYFL Rule H: From 5-yd line' },
      { id: 'xp2', label: '2-Pt Try (12-Yd)', points: 2, note: 'BAYFL Rule H: From 12-yd line' },
      { id: 'safety', label: 'Safety (+2)', points: 2, note: 'BAYFL Rule V: +2 & ball at own 10' },
    ],
    patChoices: [
      { label: '+1 Pt (5-Yd Line)', points: 1 },
      { label: '+2 Pts (12-Yd Line)', points: 2 },
      { label: 'No Good (0)', points: 0 },
    ],
    penalties: BAYFL_FLAG_PENALTIES,
    highlights: ['Popper Flag Pull', 'Interception', 'Pass Breakup', 'Screen Block'],
    familyNotes: [
      'Eligibility (2026 Art. VII): May not turn 7 prior to July 1st • Saturdays @ 9:30 AM • Mandatory soft-shell headgear & 14"+ popper flags.',
      '8v8 on an 80×30 yd field with 5-yd No-Run Zones bordering both endzones (5-yd line to goal). 5 on LOS (C & 2 Guards ineligible).',
      'No Kickoffs & No Fumbles: Drives start at own 10-yd line (4 plays to cross Midfield 40, 4 plays to score). Fumbles stay with offense (loss of down); INTs are live!',
      'Rule BB Player Cap: No player may score more than 2 Touchdowns per HALF (after 2 TDs in a half, cannot carry/catch past LOS).',
      'Rule S Coach Punt: Automatic 30-yd punt (or half-distance to goal at/inside opponent 40). Up to 3 coaches on field (10 yds away); defense 5 yds off LOS (no blitzing).',
    ],
  },
  {
    id: 'bayfl_mighty_jv',
    shortName: 'BAYFL Mighty Mites JV',
    subLabel: 'U9 Jul 1 • Sat 10:30a',
    fullName: 'BAYFL Mighty Mites Junior Varsity (2026 Bylaws & Rules)',
    totalPeriods: 4,
    periodType: 'Quarter',
    periodMinutes: 8,
    timeoutsPerHalf: 3,
    fieldLength: 100,
    defaultStartYard: 40,
    firstDownMode: 'yards_10',
    noRunZones: false,
    mercyDiff: 22,
    playClockPresets: [
      { label: '45s Play Clock', seconds: 45, tenths: false },
      { label: '5s Ref Warning', seconds: 5, tenths: false },
    ],
    overtimeRule: {
      mode: 'kansas_10',
      spotFromGoal: 10,
      title: 'BAYFL JV Developmental (No Official Standings)',
      summary: 'JV games focus on development (min 6 plays per player; scores not reported to BAYFL Secretary).',
    },
    scoringPlays: BAYFL_TACKLE_SCORING,
    patChoices: BAYFL_TACKLE_PATS,
    penalties: buildBayflTacklePenalties(false),
    highlights: ['Big Tackle', '1st Down Run', 'Pass Completion', 'Fumble Rec', 'Interception'],
    familyNotes: [
      'Eligibility (2026 Art. VII): May not turn 9 prior to July 1st • Saturdays @ 10:30 AM • Wilson K-2 or GST K-2 football.',
      'Four 8-min quarters (8-min halftime), 3 timeouts/half, 45s play clock (5s ref warning; 1st violation = warning, 2nd+ = Loss of Down).',
      'No Kickoffs in JV Mighty Mites: Game, 2nd Half, and all post-score drives start on the offense’s own 40-yard line! 20-yd Walk-Off Punt option (outside opp 40).',
      '2 Coaches permitted on field (5+ yds behind deepest player) • Minimum 6 plays per JV player • NO BLITZING (15-yd foul + Coach Warning).',
    ],
  },
  {
    id: 'bayfl_mighty_varsity',
    shortName: 'BAYFL Mighty Mites V',
    subLabel: 'U9 Jul 1 • Sun Varsity',
    fullName: 'BAYFL Mighty Mites Varsity (2026 Bylaws & Rules)',
    totalPeriods: 4,
    periodType: 'Quarter',
    periodMinutes: 8,
    timeoutsPerHalf: 3,
    fieldLength: 100,
    defaultStartYard: 40,
    firstDownMode: 'yards_10',
    noRunZones: false,
    mercyDiff: 22,
    playClockPresets: [
      { label: '45s Play Clock', seconds: 45, tenths: false },
      { label: '5s Ref Warning', seconds: 5, tenths: false },
    ],
    overtimeRule: {
      mode: 'kansas_10',
      spotFromGoal: 10,
      title: 'PIAA 10-Yard Overtime (Playoffs & Championship ONLY)',
      summary: 'Regular season ties earn 1 standings pt. Playoffs & Championship use PIAA 10-yard overtime!',
    },
    scoringPlays: BAYFL_TACKLE_SCORING,
    patChoices: BAYFL_TACKLE_PATS,
    penalties: buildBayflTacklePenalties(false),
    highlights: ['Big Tackle', '1st Down Run', 'Pass Completion', 'Fumble Rec', 'Interception'],
    familyNotes: [
      'Eligibility (2026 Art. VII): May not turn 9 prior to July 1st • Sunday Varsity game #3 • Wilson K-2 / GST K-2 football.',
      'Kickoffs start 1st & 2nd Half, while ALL possessions after a score start automatically on the own 40-yard line!',
      '2 Coaches on field (5+ yds back). Max 6 defenders on LOS (9-2 Goal Line inside 10). NO BLITZING (15-yd foul + Coach Warning).',
    ],
  },
  {
    id: 'bayfl_mites_jv',
    shortName: 'BAYFL Mites JV',
    subLabel: 'U11 Jul 1 • Sat JV',
    fullName: 'BAYFL Mites Junior Varsity (2026 Bylaws & Rules)',
    totalPeriods: 4,
    periodType: 'Quarter',
    periodMinutes: 8,
    timeoutsPerHalf: 3,
    fieldLength: 100,
    defaultStartYard: 30,
    firstDownMode: 'yards_10',
    noRunZones: false,
    mercyDiff: 22,
    playClockPresets: [
      { label: '45s Play Clock', seconds: 45, tenths: false },
      { label: '5s Ref Warning', seconds: 5, tenths: false },
    ],
    overtimeRule: {
      mode: 'kansas_10',
      spotFromGoal: 10,
      title: 'BAYFL JV Developmental (Min 6 Plays/Player)',
      summary: 'JV developmental division (scores not reported to BAYFL Secretary).',
    },
    scoringPlays: BAYFL_TACKLE_SCORING,
    patChoices: BAYFL_TACKLE_PATS,
    penalties: buildBayflTacklePenalties(false),
    highlights: ['Big Tackle / TFL', '1st Down', 'Pass Breakup', 'Fumble Rec', 'Interception'],
    familyNotes: [
      'Eligibility (2026 Art. VII): May not turn 11 prior to July 1st • Saturday JV game #2 • Wilson K-2 / GST K-2 football.',
      '1 Coach permitted on field (5+ yds behind deepest player) • Min 6 plays per JV player • 20-yd Walk-Off Punt option (outside opp 40).',
      'NO BLITZING at JV Mite level (15-yd penalty + Coach Warning). Max 6 defenders on LOS (9-2 Goal Line inside 10).',
    ],
  },
  {
    id: 'bayfl_mites_varsity',
    shortName: 'BAYFL Mites Varsity',
    subLabel: 'U11 Jul 1 • Sun Varsity',
    fullName: 'BAYFL Mites Varsity (2026 Bylaws & Rules)',
    totalPeriods: 4,
    periodType: 'Quarter',
    periodMinutes: 8,
    timeoutsPerHalf: 3,
    fieldLength: 100,
    defaultStartYard: 30,
    firstDownMode: 'yards_10',
    noRunZones: false,
    mercyDiff: 22,
    playClockPresets: [
      { label: '45s Play Clock', seconds: 45, tenths: false },
      { label: '5s Ref Warning', seconds: 5, tenths: false },
    ],
    overtimeRule: {
      mode: 'kansas_10',
      spotFromGoal: 10,
      title: 'PIAA 10-Yard Overtime (Playoffs & Championship ONLY)',
      summary: 'Regular season ties earn 1 standings pt. Playoffs & Championship use PIAA 10-yard overtime!',
    },
    scoringPlays: BAYFL_TACKLE_SCORING,
    patChoices: BAYFL_TACKLE_PATS,
    penalties: buildBayflTacklePenalties(true),
    highlights: ['QB Sack / Blitz', 'Big Tackle', 'Pass TD / Grab', 'Fumble Rec', 'Interception'],
    familyNotes: [
      'Eligibility (2026 Art. VII): May not turn 11 prior to July 1st • Sunday Varsity game #2 • Wilson K-2 / GST K-2 football.',
      'NO Coaches permitted on field for Varsity Mites. BLITZING IS ALLOWED! Max 6 defenders on LOS outside 10-yd line.',
    ],
  },
  {
    id: 'bayfl_midgets_jv',
    shortName: 'BAYFL Midgets JV',
    subLabel: 'U13 Jul 1 • No 8th Gr',
    fullName: 'BAYFL Midgets Junior Varsity (2026 Bylaws & Rules)',
    totalPeriods: 4,
    periodType: 'Quarter',
    periodMinutes: 8,
    timeoutsPerHalf: 3,
    fieldLength: 100,
    defaultStartYard: 30,
    firstDownMode: 'yards_10',
    noRunZones: false,
    mercyDiff: 22,
    playClockPresets: [
      { label: '45s Play Clock', seconds: 45, tenths: false },
      { label: '5s Ref Warning', seconds: 5, tenths: false },
    ],
    overtimeRule: {
      mode: 'kansas_10',
      spotFromGoal: 10,
      title: 'BAYFL Midgets JV Developmental',
      summary: 'Min 6 non-special-teams plays per JV player; >50% Varsity play restricts next-week JV eligibility.',
    },
    scoringPlays: BAYFL_TACKLE_SCORING,
    patChoices: BAYFL_TACKLE_PATS,
    penalties: buildBayflTacklePenalties(true),
    highlights: ['QB Sack', 'Big Tackle / TFL', 'Clutch Catch', 'Fumble Rec', 'Interception'],
    familyNotes: [
      'Eligibility (2026 Art. VII): May not turn 13 prior to July 1st — 8th grade students strictly INELIGIBLE regardless of age.',
      'Football: Wilson GST TDJ (Leather or Composite) • NO Coaches on field • Blitzing ALLOWED.',
      'Tweener Ejection Rule (2026 Art. XV): Tweener ejected Saturday JV is suspended 7 full days through the following Sunday.',
    ],
  },
  {
    id: 'bayfl_midgets_varsity',
    shortName: 'BAYFL Midgets Varsity',
    subLabel: 'U13 • Sun 12:30p',
    fullName: 'BAYFL Midgets Varsity (2026 Bylaws & Rules)',
    totalPeriods: 4,
    periodType: 'Quarter',
    periodMinutes: 8,
    timeoutsPerHalf: 3,
    fieldLength: 100,
    defaultStartYard: 30,
    firstDownMode: 'yards_10',
    noRunZones: false,
    mercyDiff: 22,
    playClockPresets: [
      { label: '45s Play Clock', seconds: 45, tenths: false },
      { label: '5s Ref Warning', seconds: 5, tenths: false },
    ],
    overtimeRule: {
      mode: 'kansas_10',
      spotFromGoal: 10,
      title: 'PIAA 10-Yard Overtime (Playoffs & Championship ONLY)',
      summary: 'Regular season ties earn 1 standings pt. Playoffs & Championship use PIAA 10-yard overtime!',
    },
    scoringPlays: BAYFL_TACKLE_SCORING,
    patChoices: BAYFL_TACKLE_PATS,
    penalties: buildBayflTacklePenalties(true),
    highlights: ['QB Sack', 'Big Tackle / TFL', 'Deep Pass', 'Fumble Rec', 'Interception'],
    familyNotes: [
      'Eligibility (2026 Art. VII): May not turn 13 prior to July 1st — 8th graders strictly INELIGIBLE • Opens Sunday Varsity slate @ 12:30 PM!',
      'Football: Wilson GST TDJ (Leather or Composite) • NO Coaches on field • Blitzing ALLOWED • 22-pt (35-pt mandatory) 2nd-half Mercy Clock.',
    ],
  },
  {
    id: 'youth_flag',
    shortName: 'Youth Flag',
    subLabel: '5v5 / 7v7 • Ages 5–14',
    fullName: 'Youth Flag Football (NFL FLAG / Rec 5v5 & 7v7)',
    totalPeriods: 2,
    periodType: 'Half',
    periodMinutes: 20,
    timeoutsPerHalf: 2,
    fieldLength: 50,
    defaultStartYard: 5,
    firstDownMode: 'midfield',
    noRunZones: true,
    mercyDiff: 28,
    playClockPresets: [
      { label: '7s Pass Clock', seconds: 7, tenths: true },
      { label: '25s Play Clock', seconds: 25, tenths: false },
    ],
    overtimeRule: {
      mode: 'conversion_shootout',
      spotFromGoal: 5,
      title: 'Youth Flag Conversion Shootout OT',
      summary:
        'Each team gets 1 untimed conversion play per round: go for +1 from the 5-yard line (pass only) or +2 from the 10-yard line. Highest score after both teams go wins!',
    },
    scoringPlays: [
      { id: 'td', label: 'Touchdown', points: 6, note: 'Triggers 1-pt or 2-pt try', isTD: true },
      { id: 'xp1', label: '1-Pt Conversion', points: 1, note: 'From 5-yd line (pass only)' },
      { id: 'xp2', label: '2-Pt Conversion', points: 2, note: 'From 10-yd line (run or pass)' },
      { id: 'safety', label: 'Safety', points: 2, note: 'Flag pulled in own endzone' },
      { id: 'def_pat', label: 'Def PAT Return', points: 2, note: 'Intercepted try returned' },
    ],
    patChoices: [
      { label: '+1 Pt (5-yd Pass)', points: 1 },
      { label: '+2 Pts (10-yd Try)', points: 2 },
      { label: '+2 Def Return (Other Team)', points: 2, toOpponent: true },
      { label: 'No Good (0)', points: 0 },
    ],
    penalties: FLAG_PENALTIES,
    highlights: ['Flag Pull', 'Pass Breakup', 'Interception', 'Big Catch', '7-Yd Rusher Sack'],
    familyNotes: [
      'Two 20-minute halves on a 50-yard field; clock runs continuously until the final 2 minutes of the 2nd half.',
      'Offense starts on its own 5-yard line with 4 downs to cross Midfield (25), then 4 downs to score. No kickoffs or punts.',
      'No-Run Zones sit 5 yards before Midfield and 5 yards before the Goal Line—all plays there must be forward passes!',
      'QB has 7 seconds to throw; defenders may rush only from 7+ yards behind the line of scrimmage.',
      'Flag Guarding, Diving, or Running in a No-Run Zone carries a -5 yd penalty AND Loss of Down.',
    ],
  },
  {
    id: 'olympic_flag',
    shortName: 'Olympic / Adult Flag',
    subLabel: 'IFAF 5v5 • LA28 Rules',
    fullName: 'Olympic & Adult Competitive 5v5 Flag (IFAF Rules)',
    totalPeriods: 2,
    periodType: 'Half',
    periodMinutes: 20,
    timeoutsPerHalf: 2,
    fieldLength: 50,
    defaultStartYard: 5,
    firstDownMode: 'midfield',
    noRunZones: true,
    mercyDiff: 35,
    playClockPresets: [
      { label: '7s QB Pass', seconds: 7, tenths: true },
      { label: '25s Snap Clock', seconds: 25, tenths: false },
    ],
    overtimeRule: {
      mode: 'conversion_shootout',
      spotFromGoal: 5,
      title: 'IFAF / Olympic Alternating Conversion Shootout',
      summary:
        '1st OT round: each team attempts a 1-pt (5-yd) or 2-pt (10-yd) conversion. From 2nd OT onward, 2-pt tries from the 10-yard line are required until one team leads after equal possessions!',
    },
    scoringPlays: [
      { id: 'td', label: 'Touchdown', points: 6, note: '6 pts + 5-yd or 10-yd try', isTD: true },
      { id: 'xp1', label: '1-Pt Try (5-yd)', points: 1, note: '5-yd No-Run pass try' },
      { id: 'xp2', label: '2-Pt Try (10-yd)', points: 2, note: '10-yd run or pass try' },
      { id: 'safety', label: 'Safety', points: 2, note: '2 pts + ball back at own 5' },
      { id: 'def_pat', label: 'Def PAT Return', points: 2, note: 'Intercepted try returned' },
    ],
    patChoices: [
      { label: '+1 Pt (5-yd)', points: 1 },
      { label: '+2 Pts (10-yd)', points: 2 },
      { label: '+2 Def Return (Other Team)', points: 2, toOpponent: true },
      { label: 'Incomplete (0)', points: 0 },
    ],
    penalties: FLAG_PENALTIES,
    highlights: ['7-Yd Blitz Sack', 'Toe-Tap TD Grab', 'Flag Pull for Loss', 'Interception'],
    familyNotes: [
      'Official IFAF / Olympic 5v5 format: 50-yard playing field (plus two 10-yd endzones), two 20-minute halves.',
      '25-second play clock between snaps and strict 7-second QB pass clock; blitzers must align 7 yards off the ball.',
      '35-point mercy rule inside the final 2 minutes of the second half.',
    ],
  },
  {
    id: 'youth_tackle',
    shortName: 'Youth Tackle',
    subLabel: 'Pee Wee / Pop Warner',
    fullName: 'Youth Tackle / Pee Wee (Pop Warner & AYF)',
    totalPeriods: 4,
    periodType: 'Quarter',
    periodMinutes: 8,
    timeoutsPerHalf: 3,
    fieldLength: 100,
    defaultStartYard: 25,
    firstDownMode: 'yards_10',
    noRunZones: false,
    mercyDiff: 28,
    playClockPresets: [
      { label: '35s Youth Clock', seconds: 35, tenths: false },
      { label: '25s Ready Clock', seconds: 25, tenths: false },
    ],
    overtimeRule: {
      mode: 'kansas_10',
      spotFromGoal: 10,
      title: 'Youth 10-Yard Kansas Plan Overtime',
      summary:
        'Each team gets 4 downs from the opponent 10-yard line to score (no first downs possible). Remember: Kicked PATs are worth +2 points in Youth Tackle!',
    },
    scoringPlays: [
      { id: 'td', label: 'Touchdown', points: 6, note: '6 pts + youth PAT try', isTD: true },
      { id: 'kick_pat2', label: 'Kicked PAT (+2)', points: 2, note: 'Youth 2-pt kick bonus!' },
      { id: 'run_pat1', label: 'Run / Pass PAT (+1)', points: 1, note: '1-pt offensive try' },
      { id: 'fg', label: 'Field Goal', points: 3, note: '3 pts through uprights' },
      { id: 'safety', label: 'Safety', points: 2, note: 'Tackled in own endzone' },
    ],
    patChoices: [
      { label: '+2 Kicked PAT', points: 2 },
      { label: '+1 Run/Pass Try', points: 1 },
      { label: 'No Good (0)', points: 0 },
    ],
    penalties: buildTacklePenalties('nfhs'),
    highlights: ['Solo Tackle', 'Fumble Recovery', 'Sack', 'Interception', 'Special Teams Stop'],
    familyNotes: [
      'Four 8-minute (or 10-minute) quarters with 3 timeouts per half and a 35-second play clock.',
      'Kicked extra points are worth +2 points while run/pass tries are worth +1 point to reward developing kickers.',
      '28-point lead in the second half triggers a running clock (and minimum play-count rules ensure every kid plays!).',
    ],
  },
  {
    id: 'passing_7v7',
    shortName: '7v7 Passing',
    subLabel: '4.0s Throw Clock',
    fullName: '7-on-7 Passing League & Touch Tournament',
    totalPeriods: 2,
    periodType: 'Half',
    periodMinutes: 20,
    timeoutsPerHalf: 1,
    fieldLength: 40,
    defaultStartYard: 1,
    firstDownMode: 'yards_15',
    noRunZones: false,
    mercyDiff: 24,
    playClockPresets: [
      { label: '4.0s QB Throw!', seconds: 4, tenths: true },
      { label: '25s Huddle Clock', seconds: 25, tenths: false },
    ],
    overtimeRule: {
      mode: 'conversion_shootout',
      spotFromGoal: 10,
      title: '7v7 Sudden-Shootout Overtime',
      summary:
        'Each team gets 1 pass play from the 10-yard line (or deepest yardage gained tiebreaker in tourney play) with the strict 4.0-second QB throw clock!',
    },
    scoringPlays: [
      { id: 'td', label: 'Touchdown', points: 6, note: '4.0s QB throw limit', isTD: true },
      { id: 'xp1', label: '1-Pt Try (5-yd)', points: 1, note: 'From 5-yard line' },
      { id: 'xp2', label: '2-Pt Try (10-yd)', points: 2, note: 'From 10-yard line' },
      { id: 'def_stop', label: 'Defensive Stop (+2)', points: 2, note: '4th-down stop = +2 pts' },
      { id: 'def_int', label: 'Interception (+3)', points: 3, note: 'Turnover pick = +3 pts' },
    ],
    patChoices: [
      { label: '+1 Pt (5-yd)', points: 1 },
      { label: '+2 Pts (10-yd)', points: 2 },
      { label: 'Incomplete (0)', points: 0 },
    ],
    penalties: PASSING_7V7_PENALTIES,
    highlights: ['4.0s Coverage Sack', 'One-Hand Grab', 'Pass Breakup', '40-Yd Deep TD'],
    familyNotes: [
      'One-way 40-yard offensive zone: drives start on the 40 going in, with 3 downs to reach the 25, 3 downs to the 10, and 3 downs to score.',
      'Use the built-in 4.0s QB Throw Clock—if the ball is not out in 4.0 seconds, it is an automatic sack & loss of down!',
      'Defense scores directly on the scoreboard: +2 points for a turnover on downs and +3 points for an interception.',
    ],
  },
  {
    id: 'middle_school',
    shortName: 'Middle School',
    subLabel: '6th–8th Grade Tackle',
    fullName: 'Middle School / Junior High Tackle (NFHS Modified)',
    totalPeriods: 4,
    periodType: 'Quarter',
    periodMinutes: 8,
    timeoutsPerHalf: 3,
    fieldLength: 100,
    defaultStartYard: 20,
    firstDownMode: 'yards_10',
    noRunZones: false,
    mercyDiff: 30,
    playClockPresets: [
      { label: '40s Play Clock', seconds: 40, tenths: false },
      { label: '25s Ready Clock', seconds: 25, tenths: false },
    ],
    overtimeRule: {
      mode: 'kansas_10',
      spotFromGoal: 10,
      title: 'NFHS 10-Yard Overtime',
      summary:
        'Alternating 4-down possessions starting at the 10-yard line (1st & Goal). Both teams get an equal number of possessions.',
    },
    scoringPlays: [
      { id: 'td', label: 'Touchdown', points: 6, note: '6 pts + PAT try', isTD: true },
      { id: 'pat1', label: 'PAT Kick', points: 1, note: '1-pt placekick' },
      { id: 'pat2', label: '2-Pt Conversion', points: 2, note: 'Run or pass from 3' },
      { id: 'fg', label: 'Field Goal', points: 3, note: '3 pts through uprights' },
      { id: 'safety', label: 'Safety', points: 2, note: '2 pts + free kick' },
    ],
    patChoices: [
      { label: '+1 PAT Kick', points: 1 },
      { label: '+2 Conversion', points: 2 },
      { label: 'No Good (0)', points: 0 },
    ],
    penalties: buildTacklePenalties('nfhs'),
    highlights: ['Tackle for Loss', 'Sack', 'Interception', 'Kickoff Return', '4th-Down Stop'],
    familyNotes: [
      'Four 8-minute quarters following NFHS High School rules (1-pt kicked PAT, 2-pt conversion, 3-pt field goal).',
      'Note NFHS DPI difference: Defensive Pass Interference is 15 yards from the previous spot, NOT an automatic 1st down unless 15 yards passes the line to gain!',
    ],
  },
  {
    id: 'six_man',
    shortName: '6-Man Football',
    subLabel: '80-Yd • 15 Yds=1st • +4 FG',
    fullName: '6-Man High School & Community Tackle',
    totalPeriods: 4,
    periodType: 'Quarter',
    periodMinutes: 10,
    timeoutsPerHalf: 3,
    fieldLength: 80,
    defaultStartYard: 20,
    firstDownMode: 'yards_15',
    noRunZones: false,
    mercyDiff: 45,
    playClockPresets: [
      { label: '40s Play Clock', seconds: 40, tenths: false },
      { label: '25s Ready Clock', seconds: 25, tenths: false },
    ],
    overtimeRule: {
      mode: 'kansas_15',
      spotFromGoal: 15,
      title: '6-Man 15-Yard Overtime',
      summary:
        'Alternating 4-down possessions from the 15-yard line (1st & Goal). Remember: Kicked PATs are +2 and Field Goals are +4!',
    },
    scoringPlays: [
      { id: 'td', label: 'Touchdown', points: 6, note: 'All 6 players eligible!', isTD: true },
      { id: 'kick_pat2', label: 'Kicked PAT (+2)', points: 2, note: '6-Man placekick = 2 pts' },
      { id: 'run_pat1', label: 'Run / Pass PAT (+1)', points: 1, note: '6-Man try = 1 pt' },
      { id: 'fg4', label: 'Field Goal (+4)', points: 4, note: '6-Man field goal = 4 pts!' },
      { id: 'safety', label: 'Safety', points: 2, note: 'Tackled in own endzone' },
    ],
    patChoices: [
      { label: '+2 Kicked PAT', points: 2 },
      { label: '+1 Run/Pass PAT', points: 1 },
      { label: 'No Good (0)', points: 0 },
    ],
    penalties: buildTacklePenalties('nfhs'),
    highlights: ['Clear Pitch & Run', 'Double-Pass Play', 'Open-Field Tackle', 'Blocked Kick'],
    familyNotes: [
      '80-yard × 40-yard field requiring 15 yards for a First Down; all 6 players are eligible receivers!',
      'The player taking the snap CANNOT run past the line of scrimmage unless there is a clear toss/pitch ("clear pass") first.',
      'Field Goals are worth 4 points, Kicked PATs are 2 points, and games end immediately at halftime or later on a 45-point lead.',
    ],
  },
  {
    id: 'eight_man',
    shortName: '8-Man / 9-Man',
    subLabel: '80-Yd • 10 Yds=1st • +3 FG',
    fullName: '8-Man & 9-Man High School Football (NFHS)',
    totalPeriods: 4,
    periodType: 'Quarter',
    periodMinutes: 12,
    timeoutsPerHalf: 3,
    fieldLength: 80,
    defaultStartYard: 15,
    firstDownMode: 'yards_10',
    noRunZones: false,
    mercyDiff: 40,
    playClockPresets: [
      { label: '40s Play Clock', seconds: 40, tenths: false },
      { label: '25s Ready Clock', seconds: 25, tenths: false },
    ],
    overtimeRule: {
      mode: 'kansas_10',
      spotFromGoal: 10,
      title: '8-Man / 9-Man 10-Yard Overtime',
      summary:
        'Standard NFHS 10-yard overtime: alternating 4-down possessions from the 10-yard line (+1 Kick / +2 Conversion).',
    },
    scoringPlays: [
      { id: 'td', label: 'Touchdown', points: 6, note: '6 pts + standard PAT', isTD: true },
      { id: 'pat1', label: 'PAT Kick (+1)', points: 1, note: 'Standard 1-pt kick' },
      { id: 'pat2', label: '2-Pt Conversion', points: 2, note: 'Run or pass from 3' },
      { id: 'fg', label: 'Field Goal (+3)', points: 3, note: 'Standard 3-pt FG' },
      { id: 'safety', label: 'Safety', points: 2, note: '2 pts' },
    ],
    patChoices: [
      { label: '+1 PAT Kick', points: 1 },
      { label: '+2 Conversion', points: 2 },
      { label: 'No Good (0)', points: 0 },
    ],
    penalties: buildTacklePenalties('nfhs'),
    highlights: ['QB Keeper TD', 'Edge Sack', 'Interception', 'Kickoff Return TD'],
    familyNotes: [
      'Unlike 6-Man, 8-Man & 9-Man use standard 10 yards for a First Down, standard 3-point Field Goals, and 1-pt Kicks / 2-pt Tries!',
      'At least 5 offensive players must be on the line of scrimmage at the snap (3 interior linemen + 2 eligible ends).',
    ],
  },
  {
    id: 'high_school',
    shortName: 'High School',
    subLabel: 'NFHS 11v11 Varsity',
    fullName: 'High School Varsity / JV (NFHS Rules)',
    totalPeriods: 4,
    periodType: 'Quarter',
    periodMinutes: 12,
    timeoutsPerHalf: 3,
    fieldLength: 100,
    defaultStartYard: 20,
    firstDownMode: 'yards_10',
    noRunZones: false,
    mercyDiff: 35,
    playClockPresets: [
      { label: '40s Play Clock', seconds: 40, tenths: false },
      { label: '25s Ready Clock', seconds: 25, tenths: false },
    ],
    overtimeRule: {
      mode: 'kansas_10',
      spotFromGoal: 10,
      title: 'NFHS 10-Yard Kansas Plan Overtime',
      summary:
        'Each team gets 4 downs from the 10-yard line (1st & Goal) per OT round. Defense cannot score on turnovers in pure NFHS rules (play blows dead on turnover).',
    },
    scoringPlays: [
      { id: 'td', label: 'Touchdown', points: 6, note: '6 pts + try from 3-yd line', isTD: true },
      { id: 'pat1', label: 'PAT Kick', points: 1, note: '1-pt placekick' },
      { id: 'pat2', label: '2-Pt Conversion', points: 2, note: 'Run or pass from 3' },
      { id: 'fg', label: 'Field Goal', points: 3, note: '3 pts through uprights' },
      { id: 'safety', label: 'Safety', points: 2, note: 'Defense scores 2 pts' },
    ],
    patChoices: [
      { label: '+1 PAT Kick', points: 1 },
      { label: '+2 Conversion', points: 2 },
      { label: 'No Good (0)', points: 0 },
    ],
    penalties: buildTacklePenalties('nfhs'),
    highlights: ['Sack', 'Interception', '4th-Down Stop', 'Blocked Punt', 'Big Kick Return'],
    familyNotes: [
      'Four 12-minute quarters, 3 timeouts per half, 40s/25s play clock, and touchbacks placed at the 20-yard line.',
      'In NFHS High School rules, a kickoff entering the endzone is an automatic dead-ball touchback (cannot be returned out of the endzone).',
      'Defensive Pass Interference is 15 yards (not a spot foul, and NOT an automatic 1st down if more than 15 yards remain!).',
    ],
  },
  {
    id: 'arena_indoor',
    shortName: 'Indoor / Arena',
    subLabel: '50-Yd Walled • Drop-Kick',
    fullName: 'Indoor & Arena 8v8 Football',
    totalPeriods: 4,
    periodType: 'Quarter',
    periodMinutes: 15,
    timeoutsPerHalf: 3,
    fieldLength: 50,
    defaultStartYard: 5,
    firstDownMode: 'yards_10',
    noRunZones: false,
    mercyDiff: 0,
    playClockPresets: [
      { label: '25s Arena Snap', seconds: 25, tenths: false },
      { label: '15s Hurry Clock', seconds: 15, tenths: false },
    ],
    overtimeRule: {
      mode: 'kansas_15',
      spotFromGoal: 15,
      title: 'Arena 15-Yard Overtime',
      summary:
        'Each team gets one possession starting from the 15-yard line; once both teams have possessed, next score wins!',
    },
    scoringPlays: [
      { id: 'td', label: 'Touchdown', points: 6, note: '6 pts + Arena try', isTD: true },
      { id: 'pat1', label: 'Placekick PAT (+1)', points: 1, note: 'Narrow 9-ft uprights!' },
      { id: 'pat2', label: '2-Pt Try / Drop-Kick', points: 2, note: 'Run, pass, or drop-kick!' },
      { id: 'fg3', label: 'Placekick FG (+3)', points: 3, note: '3 pts through uprights' },
      { id: 'fg4', label: 'Drop-Kick FG (+4)', points: 4, note: '4-pt Arena drop-kick!' },
      { id: 'deuce', label: 'Kickoff Deuce / Rouge', points: 2, note: 'Kickoff through uprights!' },
      { id: 'safety', label: 'Safety', points: 2, note: 'Tackled in own endzone' },
    ],
    patChoices: [
      { label: '+1 Placekick PAT', points: 1 },
      { label: '+2 Run/Pass/Drop-Kick', points: 2 },
      { label: '+2 Def Net Return (Other Team)', points: 2, toOpponent: true },
      { label: 'Missed Off Rebound Net (0)', points: 0 },
    ],
    penalties: buildTacklePenalties('ncaa'),
    highlights: ['High-Motion WR TD', 'Rebound Net Recovery', 'Wall Check Stop', 'Mac Line Sack'],
    familyNotes: [
      '50-yard padded indoor field with 8-yard endzones and 9-foot-wide goalposts flanked by live rebound nets!',
      'One offensive receiver may run at full speed toward the line of scrimmage before the snap ("high motion").',
      'No punting is allowed! Drop-kick extra points earn +2, drop-kick field goals earn +4, and kicking off through the uprights scores a Deuce (+2).',
    ],
  },
  {
    id: 'college',
    shortName: 'College (NCAA)',
    subLabel: 'Saturday • 2OT/3OT Rules',
    fullName: 'College Football (NCAA Rules)',
    totalPeriods: 4,
    periodType: 'Quarter',
    periodMinutes: 15,
    timeoutsPerHalf: 3,
    fieldLength: 100,
    defaultStartYard: 25,
    firstDownMode: 'yards_10',
    noRunZones: false,
    mercyDiff: 0,
    playClockPresets: [
      { label: '40s Play Clock', seconds: 40, tenths: false },
      { label: '25s Admin Clock', seconds: 25, tenths: false },
    ],
    overtimeRule: {
      mode: 'ncaa',
      spotFromGoal: 25,
      title: 'NCAA Multi-Stage Overtime',
      summary:
        '1OT: start at 25-yd line. 2OT: start at 25-yd line, MUST attempt 2-Pt Conversion after a TD! 3OT+: alternating 2-Pt Conversion shootout from the 3-yard line!',
    },
    scoringPlays: [
      { id: 'td', label: 'Touchdown', points: 6, note: '6 pts + PAT from 3-yd line', isTD: true },
      { id: 'pat1', label: 'PAT Kick', points: 1, note: '1-pt kick (1OT & reg only)' },
      { id: 'pat2', label: '2-Pt Conversion', points: 2, note: 'Required starting in 2OT!' },
      { id: 'fg', label: 'Field Goal', points: 3, note: '3 pts' },
      { id: 'safety', label: 'Safety', points: 2, note: '2 pts' },
      { id: 'def_pat', label: 'Def 2-Pt Return', points: 2, note: 'Blocked/INT try returned' },
    ],
    patChoices: [
      { label: '+1 PAT Kick', points: 1, disallowFrom2OT: true },
      { label: '+2 Conversion', points: 2 },
      { label: '+2 Def Return (Other Team)', points: 2, toOpponent: true },
      { label: 'No Good (0)', points: 0 },
    ],
    penalties: buildTacklePenalties('ncaa'),
    highlights: ['Two-Minute Timeout', 'Targeting Ejection Check', 'Red Zone Stand', 'Sack', 'Interception'],
    familyNotes: [
      'Four 15-minute quarters with the official Two-Minute Timeout; inside 2:00, the game clock pauses on first downs until chains set.',
      'Only ONE foot inbounds is needed for a catch, and a runner is down immediately if a knee/elbow touches even untouched.',
      'NCAA Overtime automatically enforces mandatory 2-pt tries starting in 2OT and 3-yard-line 2-pt shootouts starting in 3OT!',
    ],
  },
  {
    id: 'backyard',
    shortName: 'Backyard Bowl',
    subLabel: '5-Mississippi • Park',
    fullName: 'Backyard & Family Thanksgiving Turkey Bowl',
    totalPeriods: 2,
    periodType: 'Half',
    periodMinutes: 15,
    timeoutsPerHalf: 2,
    fieldLength: 50,
    defaultStartYard: 5,
    firstDownMode: 'midfield',
    noRunZones: false,
    mercyDiff: 0,
    playClockPresets: [
      { label: '5-Mississippi Rush!', seconds: 5, tenths: true },
      { label: '20s Huddle', seconds: 20, tenths: false },
    ],
    overtimeRule: {
      mode: 'conversion_shootout',
      spotFromGoal: 10,
      title: 'Turkey Bowl Backyard Shootout OT',
      summary:
        'Each family squad gets 1 play per round from 10 paces out (+2 deep or +1 short)—first lead after equal turns takes bragging rights!',
    },
    scoringPlays: [
      { id: 'td', label: 'Touchdown', points: 6, note: '6 pts + quick try', isTD: true },
      { id: 'xp1', label: '1-Pt Short Try', points: 1, note: '5 paces out' },
      { id: 'xp2', label: '2-Pt Deep Try', points: 2, note: '10 paces out' },
      { id: 'picksix', label: 'Pick-Six TD!', points: 6, note: 'Instant interception score', isTD: true },
      { id: 'safety', label: 'Safety', points: 2, note: 'Tagged behind own cone' },
    ],
    patChoices: [
      { label: '+1 Short Try', points: 1 },
      { label: '+2 Deep Try', points: 2 },
      { label: 'Skip / No Good (0)', points: 0 },
    ],
    penalties: FLAG_PENALTIES,
    highlights: ['5-Mississippi Sack', 'One-Hand Bush Catch', 'Hook & Ladder', 'Two-Hand Tag'],
    familyNotes: [
      'Two 15-minute halves on a 50-yard park or yard field; tap the 5-Mississippi Rush Timer on every snap before rushing the QB!',
      'Two-hand touch or flag pull stops the play; cross the midfield cone/tree for a First Down.',
    ],
  },
  {
    id: 'pro_nfl',
    shortName: 'Pro (NFL)',
    subLabel: 'Sunday Pro & OT Rules',
    fullName: 'Professional Football (NFL Rules)',
    totalPeriods: 4,
    periodType: 'Quarter',
    periodMinutes: 15,
    timeoutsPerHalf: 3,
    fieldLength: 100,
    defaultStartYard: 30,
    firstDownMode: 'yards_10',
    noRunZones: false,
    mercyDiff: 0,
    playClockPresets: [
      { label: '40s Play Clock', seconds: 40, tenths: false },
      { label: '25s Admin Clock', seconds: 25, tenths: false },
    ],
    overtimeRule: {
      mode: 'nfl',
      spotFromGoal: 70,
      title: 'NFL Guaranteed-Possession Overtime',
      summary:
        '10:00 OT period (15:00 in Playoffs): BOTH teams are guaranteed a possession—even if the first team scores a Touchdown (only a defensive Safety ends it on drive 1). Once both possess, next score wins!',
    },
    scoringPlays: [
      { id: 'td', label: 'Touchdown', points: 6, note: 'PAT kick from 15 or 2-pt from 2', isTD: true },
      { id: 'pat1', label: 'PAT Kick (33-yd)', points: 1, note: 'Snapped from 15-yd line' },
      { id: 'pat2', label: '2-Pt Conversion', points: 2, note: 'Snapped from 2-yd line' },
      { id: 'fg', label: 'Field Goal', points: 3, note: '3 pts' },
      { id: 'safety', label: 'Safety', points: 2, note: '2 pts + free kick' },
      { id: 'def_pat', label: 'Def 2-Pt Return', points: 2, note: 'Returned 98+ yds' },
      { id: 'conv_safety', label: '1-Pt Conv Safety', points: 1, note: 'Rare safety during PAT try' },
    ],
    patChoices: [
      { label: '+1 PAT Kick (15-yd)', points: 1 },
      { label: '+2 Try (2-yd)', points: 2 },
      { label: '+2 Def Return (Other Team)', points: 2, toOpponent: true },
      { label: '+1 Conv Safety', points: 1 },
      { label: 'No Good (0)', points: 0 },
    ],
    penalties: buildTacklePenalties('nfl'),
    highlights: ['Two-Minute Warning', 'Coach Challenge Won', 'Strip Sack', 'Two-Feet Toe-Drag', 'Dynamic Kick Return'],
    familyNotes: [
      'Four 15-minute quarters, Two-Minute Warning, two feet inbounds required for a catch, and runners must be touched down by contact!',
      'Dynamic Kickoff touchbacks spot at the 30-yard line; Defensive Pass Interference is a Spot Foul + Automatic 1st Down.',
      'Unified NFL Overtime guarantees both teams at least one possession (even after an opening-drive TD!).',
    ],
  },
];

export function getLevelById(levelId) {
  const base = FOOTBALL_LEVELS.find((lvl) => lvl.id === levelId) || FOOTBALL_LEVELS[0];
  try {
    if (typeof localStorage === 'undefined') return base;
    const raw = localStorage.getItem('sideline_rule_overrides_2027_v1');
    if (!raw) return base;
    const map = JSON.parse(raw);
    const ov = map?.[base.id];
    if (!ov) return base;
    const clone = { ...base };
    if (Number(ov.periodMinutes) > 0) clone.periodMinutes = Number(ov.periodMinutes);
    if (Number(ov.playClockSec) > 0 && Array.isArray(clone.playClockPresets) && clone.playClockPresets.length > 0) {
      clone.playClockPresets = [
        { label: `${Math.round(Number(ov.playClockSec))}s Play Clock`, seconds: Math.round(Number(ov.playClockSec)), tenths: false },
        ...clone.playClockPresets.slice(1),
      ];
    }
    if (Number(ov.mercyDiffPts) > 0) clone.mercyDiff = Math.round(Number(ov.mercyDiffPts));
    if (Number(ov.minPlaysPerPlayer) >= 0 && ov.minPlaysPerPlayer !== '') {
      clone.minPlaysOverride = Math.round(Number(ov.minPlaysPerPlayer));
    }
    if (ov.seasonTag) clone.subLabel = `${ov.seasonTag} • ${clone.subLabel || ''}`.replace(/\s+•\s+$/, '');
    const extra = [];
    if (ov.weightAndAgeNote) extra.push(`[${ov.seasonTag || '2027'}] ${ov.weightAndAgeNote}`);
    if (ov.customRuleSummary) extra.push(`[${ov.seasonTag || '2027'} Override] ${ov.customRuleSummary}`);
    if (extra.length > 0) clone.familyNotes = [...extra, ...(clone.familyNotes || [])];
    return clone;
  } catch {
    return base;
  }
}

export const FOOTBALL_ORGANIZATION_SECTIONS = [
  {
    id: 'bayfl',
    shortLabel: 'BAYFL Youth',
    title: 'BAYFL — Berks Area Youth Football League',
    subtitle: '7 Official Youth Divisions (8v8 Flag, Mighty Mites, Mites & Midgets JV/Varsity)',
    accent: '#FCC934',
    levelIds: [
      'bayfl_flag',
      'bayfl_mighty_jv',
      'bayfl_mighty_varsity',
      'bayfl_mites_jv',
      'bayfl_mites_varsity',
      'bayfl_midgets_jv',
      'bayfl_midgets_varsity',
    ],
  },
  {
    id: 'flag_rec',
    shortLabel: 'Flag & 7v7',
    title: 'Flag, 7v7 Passing & Recreation Organizations',
    subtitle: 'NFL FLAG Youth 5v5, Olympic / Adult Flag, 7v7 Passing & Backyard Bowl',
    accent: '#38BDF8',
    levelIds: ['youth_flag', 'olympic_flag', 'passing_7v7', 'backyard'],
  },
  {
    id: 'youth_ms_tackle',
    shortLabel: 'Youth & MS Tackle',
    title: 'Youth & Middle School Tackle Organizations',
    subtitle: 'National Youth Tackle (Pop Warner / AYF) & Junior High / Middle School',
    accent: '#50E39A',
    levelIds: ['youth_tackle', 'middle_school'],
  },
  {
    id: 'nfhs_hs',
    shortLabel: 'High School (NFHS)',
    title: 'High School / NFHS & Small-Sided Varsity',
    subtitle: 'NFHS 11-Man Varsity, 8-Man / 9-Man & 6-Man State High School Associations',
    accent: '#FB923C',
    levelIds: ['high_school', 'eight_man', 'six_man'],
  },
  {
    id: 'ncaa_college',
    shortLabel: 'College (NCAA)',
    title: 'College Football — NCAA (D1 FBS, D1 FCS, D2 & D3)',
    subtitle: 'Official NCAA Collegiate Rulebook & 750+ D1–D3 School Rosters',
    accent: '#60A5FA',
    levelIds: ['college'],
  },
  {
    id: 'pro_leagues',
    shortLabel: 'Pro (NFL & Arena)',
    title: 'Professional Football — NFL & Indoor / Arena',
    subtitle: 'National Football League (32 Franchises) & 50-Yard Indoor / Arena Football',
    accent: '#C084FC',
    levelIds: ['pro_nfl', 'arena_indoor'],
  },
];

export function getFootballOrganizationGroups() {
  const placed = new Set();
  const groups = FOOTBALL_ORGANIZATION_SECTIONS.map((sec) => {
    const levels = sec.levelIds
      .map((id) => FOOTBALL_LEVELS.find((l) => l.id === id))
      .filter(Boolean);
    levels.forEach((l) => placed.add(l.id));
    return { ...sec, levels };
  });
  const ungrouped = FOOTBALL_LEVELS.filter((l) => !placed.has(l.id));
  if (ungrouped.length > 0) {
    groups.push({
      id: 'other_orgs',
      shortLabel: 'Other Leagues',
      title: 'Additional Football Rulebooks',
      subtitle: 'Custom & Specialty Rulebooks',
      accent: '#94A3B8',
      levels: ungrouped,
    });
  }
  return groups;
}


