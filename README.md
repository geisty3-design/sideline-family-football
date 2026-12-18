# Sideline Family — American Football Scorekeeper & Official Rulebook

**Sideline Family** is a full-featured American Football scorekeeper, official rulebook & penalty enforcer, live NFL & NCAA (D1–D3) roster importer, and **Android 18** native Google Pixel app designed for families from Saturday morning Youth Flag Football all the way up to Sunday Pro NFL.

- **Live Web App:** https://sideline-family.cloud.run *(also active at https://sideline-family-football-160011858577.us-east1.run.app)*
- **Google Pixel Installer (`v3.1.0` Native + OTA):** https://sideline-family.cloud.run/?install=pixel
- **GitHub Releases (`SidelineFamily-Pixel.apk`):** https://github.com/geisty3-design/sideline-family-football/releases

---

## Features

- **12 Complete Official Football Rulebooks (`src/presets.js` & `FootballRulesEngine.java`):**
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
  - Compiled directly to native Dalvik DEX bytecode (`v3.1.0`, SDK 36) with **zero Chrome or WebView dependency**.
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
