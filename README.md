# Sideline Family — American Football Scorekeeper & Official Rulebook

**Sideline Family** is a full-featured American Football scorekeeper, official rulebook & penalty enforcer, live NFL & NCAA (D1–D3) roster importer, and **Android 18** native Google Pixel app designed for families from Saturday morning Youth Flag Football all the way up to Sunday Pro NFL.

- **Live Web App:** https://sideline-family.cloud.run *(also active at https://sideline-family-football-160011858577.us-east1.run.app)*
- **Google Pixel Installer (`v3.3.0` Native + BAYFL + Autopilot + OTA):** https://sideline-family.cloud.run/?install=pixel
- **GitHub Releases (`SidelineFamily-Pixel.apk`):** https://github.com/geisty3-design/sideline-family-football/releases

---

## Features

- **Official Berks Area Youth Football League (BAYFL) Youth Hub & 2027 Season Editor (`v3.3.0`):**
  - **7 Official BAYFL Divisions (`BayflLeagueManager.java`, `src/bayfl.js`):** `BAYFL Flag (8v8)`, `BAYFL Mighty Mites JV`, `BAYFL Mighty Mites Varsity`, `BAYFL Mites JV`, `BAYFL Mites Varsity`, `BAYFL Midgets JV`, and `BAYFL Midgets Varsity`—with exact July 1st age cutoffs, Saturday/Sunday game slots, coach-on-field & blitz restrictions, ball specifications (`Wilson K-2` / `Wilson GST TDJ`), and official BAYFL penalty catalogs.
  - **All 12 Official 2026 BAYFL Member Organizations:** 1-tap `Set Away` / `Set Home` matchup picker with Charter status (`2×` weighted board vote), school district territories, and jersey colors (`Fleetwood Tigers`, `Hamburg Hawks`, `Oley Valley Lynx`, `Schuylkill Valley Panthers`, `Blue Mountain Eagles`, `Conrad Weiser Little Scouts`, `Kutztown Brandywine Cougars`, `Lebanon Cedar Lions`, `Muhlenberg Muhls`, `Myerstown Panthers`, `Reading Nightmare`, and `Twin Valley Raiders`).
  - **Automated BAYFL On-Field Rules:** 2nd-half-only `22+` / `35+ PIAA` Mercy Running Clock, BAYFL Flag 80-yard field with endzone-only 5-yd No-Run Zones + own-10 spotting + `30-yd / half-distance` automatic coach punt + No-Fumbles rule + **automated Rule BB 2-TD-per-half player cap alert**, JV Mighty Mites & JV Mites **`Walk-Off Punt (+20)`** (blocked inside opponent's 40), and Regular-Season Tie (`+1` standings pt) vs Playoff PIAA 10-Yard Overtime toggle.
  - **Built-In `2026 → 2027` Season & Club Editor:** Switch season year to `2027`, save 2027 bylaws amendment notes, toggle active/inactive member clubs, or add new BAYFL organizations directly on-device when 2027 bylaws are released.
- **Smart Sideline Autopilot, Hands-Free Voice Play Caller & Live ESPN Auto-Sync (`v3.2.0`):**
  - **⚡ Smart Sideline Autopilot:** Auto-links game & play/pass clocks, enforces official dead-ball clock stoppages & the Two-Minute Warning (respecting Mercy Running Clock), auto-advances quarters/halftime/overtime/final when `00:00` hits, and automatically archives finished games to SQLite.
  - **Auto-Chained Plays, Downs & Turnovers:** Reaching the endzone automatically awards a Touchdown, negative plays into your own endzone award a `+2 Safety`, 4th-down stops automatically flip possession (`1st & 10`), and 1-tap quick plays (`Incomplete`, `Out of Bounds`, `Sack`, `Punt`, `Walk-Off Punt (+20)`, `INT / Fumble ⇄`) update clock, yardage, chains, possession, and play log in one tap.
  - **🎙 Hands-Free Voice Play Caller (`VoicePlayParser.java`):** Tap `🎙 Voice Play` and say *"Gain of 8"*, *"Incomplete pass"*, *"Touchdown #12"*, *"Pick six"*, *"Holding on defense"*, or *"Punt"* to run every step hands-free.
  - **📡 Live ESPN Game Auto-Sync (`EspnRosterClient.java`, `/api/live-scoreboard`):** Attach any live NFL or NCAA College matchup to automatically pull real-time score, quarter, clock, possession, ball spot, down & distance, timeouts, play-by-play, and team rosters every 20 seconds.
- **19 Complete Official Football Rulebooks (`src/presets.js` & `FootballRulesEngine.java`):**
  - **7 Official BAYFL Youth Divisions** (`Flag 8v8`, `Mighty Mites JV & Varsity`, `Mites JV & Varsity`, `Midgets JV & Varsity`) plus **12 National Rulebooks:**
  1. **Youth Flag (5v5)** — NFL FLAG / USA Football (50-yd field, 5-yd No-Run Zones, 7-yd Rusher Blitz line, 7s pass clock, 1pt/2pt conversions, shootout OT)
  2. **Olympic / Adult Flag** — IFAF / LA28 Olympic Flag rules (guaranteed OT possessions + 2OT sudden-death 2-pt try)
  3. **Youth Tackle / Pee Wee** — Pop Warner & AYF (2-point kicked PATs, 1-point run/pass tries, running-clock mercy alert)
  4. **7v7 Passing League** — 40-yd one-way field, 4.0s QB sack timer, 15 yds for 1st down, defensive stop points
  5. **Middle School / Junior High (11v11)** — NFHS Junior High rules & 10-yd Kansas Plan overtime
  6. **6-Man High School** — UIL / State 6-Man (80×40 field, 15 yds for 1st down, 4-pt Field Goals, 2-pt kicked PATs)
  7. **8-Man High School** — NFHS 8-Man (80×40 field, 10 yds for 1st down, 10-yd overtime)
  8. **High School Varsity (11v11)** — NFHS Varsity rules, 40s/25s play clocks & 10-yd Kansas Plan overtime
  9. **Arena / Indoor (8v8)** — 50-yd indoor turf, 4-pt Drop-Kick FG, 2-pt Drop-Kick PAT & 1-pt Uno kickoff
  10. **College (NCAA)** — NCAA 40s/25s clocks, 1st-down clock rules & 1OT / mandatory-2pt 2OT / 3OT+ alternating 2-pt shootout engine
  11. **Backyard / Turkey Bowl** — 5-Mississippi rush timer, configurable 2-completion or midfield first downs & next-score-wins OT
  12. **Pro (NFL)** — Official NFL scoring, spot-foul Defensive Pass Interference, Dynamic Kickoff & Playoff/Regular-Season guaranteed-possession overtime engine
- **Official Penalty Flag Enforcer:** Division-specific foul catalogs with automatic yardage, half-distance-to-goal math, loss-of-down, automatic first downs, end-zone intentional-grounding safeties, and declined-penalty logging.
- **Live Pro (NFL) & NCAA D1–D3 Roster Importer (`EspnRosterClient.java`, `server.js`, `src/rostersApi.js`):** Browse all 32 NFL franchises and 750+ NCAA Division I (FBS & FCS), Division II, and Division III football programs to load live rosters, jersey numbers, positions, and team colors—plus a paste parser for small-college athletics roster tables.
- **100% Standalone Native Android 18 Google Pixel App (`android-pixel/src/main/java/com/sidelinefamily/football/`):**
  - Compiled directly to native Dalvik DEX bytecode (`v3.3.0`, SDK 36) with **zero Chrome or WebView dependency**.
  - **Built-In GitHub Releases OTA Auto-Updater (`AppUpdater.java`, `ApkFileProvider.java`):** Modeled directly after Geist Command Center—automatically checks GitHub Releases on launch, displays the gold floating `"Update ready to install"` capsule banner, downloads signed Pixel updates with live percentage progress, and triggers in-place Android `PackageInstaller` upgrades preserving all SQLite games & family rosters.
  - Custom interactive native `Canvas` Gridiron turf view (`GridironFieldView.java`) with touch/drag ball spotting, Flag 5-yd No-Run Zones, dashed 7-yd Rusher Blitz marker, and glowing 1st-down line-to-gain.
  - Dynamic team-reactive multi-stop `RadialGradient` ambient mesh shader (`AmbientMeshView.java`), translucent frosted-glass cards with 1dp specular rims (`UiTheme.java`), Live Updates top-bar pill, floating capsule bottom dock, and 120Hz spring physics (`MainActivity.java`).
  - Offline-first on-device **SQLite** database (`SidelineDatabaseHelper.java`) for instant sideline autosave, archived matchups, and family player rosters, plus 16-bit PCM `AudioTrack` referee whistle/horn synthesis and Pixel `VibrationEffect` haptics (`SoundHapticsEngine.java`).
- **Companion Web App & Family Cloud Sync (`src/firebase.js`, `firestore.rules`):** Android 18 Progressive Blur & Frosted Glass web experience with Google Sign-In, real-time Firestore scoreboard sync, 1-tap group-text box-score recaps, and live family spectator links.

---

## Running Locally

Requires **Node.js 22+** (zero external npm runtime dependencies):

```bash
npm run build   # Syntax verification across server & ES modules
npm start       # Starts server on http://localhost:8080
```

## Building the Native Google Pixel APK

With Android SDK (`platforms;android-36` and `build-tools;35.0.0`) and JDK 21 installed:

```bash
SIDELINE_KEYSTORE_PASS="your-keystore-password" bash android-pixel/build_pixel_apk.sh
```

The signed APK is output to `public/downloads/SidelineFamily-Pixel.apk` along with the matching SHA-256 Digital Asset Links manifest in `public/.well-known/assetlinks.json`.
