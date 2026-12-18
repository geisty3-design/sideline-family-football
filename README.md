# Sideline Family — American Football Scorekeeper & Official Rulebook

**Sideline Family** is a full-featured American Football scorekeeper, official rulebook & penalty enforcer, live NFL & NCAA (D1–D3) roster importer, and **Android 18** native Google Pixel app designed for families from Saturday morning Youth Flag Football all the way up to Sunday Pro NFL.

- **Live Web App:** https://sideline-family-football-160011858577.us-east1.run.app
- **Google Pixel Installer (`v2.2`):** https://sideline-family-football-160011858577.us-east1.run.app/?install=pixel

---

## Features

- **12 Complete Official Football Rulebooks (`src/presets.js`):**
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
- **Live Pro (NFL) & NCAA D1–D3 Roster Importer (`server.js`, `src/rostersApi.js`, `src/d2Schools.js`):** Browse all 32 NFL franchises and 750+ NCAA Division I (FBS & FCS), Division II, and Division III football programs to load live rosters, jersey numbers, positions, and team colors—plus a paste parser for small-college athletics roster tables.
- **Android 18 Spatial Frosted Glass UI & Native Pixel App (`android-pixel/`):**
  - Dynamic team-color multi-stop mesh shaders, directional progressive blur veils, floating frosted-glass capsule dock, top-bar Live Updates score/clock pill, and thumb swipe-to-dismiss bottom sheets.
  - Native signed Trusted Web Activity (`com.sidelinefamily.football`) compiled against Android SDK 36 with Material You monochrome/adaptive launcher icons, home-screen shortcuts, Web Audio referee whistle + Pixel haptics, Screen Wake Lock, and offline Service Worker app-shell caching.
- **Family Cloud Sync & Live Spectator Links (`src/firebase.js`, `firestore.rules`):** Google Sign-In, real-time scoreboard & family athlete sync, 1-tap group-text box-score recaps, and read-only live family spectator links.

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
