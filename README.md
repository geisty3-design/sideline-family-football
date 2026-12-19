# Sideline Family — American Football Scorekeeper & Official Rulebook

**Sideline Family** is a full-featured American Football scorekeeper, official rulebook & penalty enforcer, live NFL & NCAA (D1–D3) roster importer, and **Android 18** native Google Pixel app designed for families from Saturday morning Youth Flag Football all the way up to Sunday Pro NFL.

- **Live Web App:** https://sideline-family.cloud.run *(also active at https://sideline-family-football-160011858577.us-east1.run.app)*
- **Google Pixel & Pixel Watch 4 Installer (`v3.8.0` Pro-Studio Polish + Wireframe Watch AOD + Two-Way Sync + OTA):** https://sideline-family.cloud.run/?install=pixel
- **Direct Pixel Watch 4 APK (`SidelineFamily-PixelWatch4.apk`):** https://sideline-family.cloud.run/downloads/SidelineFamily-PixelWatch4.apk
- **GitHub Releases (`SidelineFamily-Pixel.apk` & `SidelineFamily-PixelWatch4.apk`):** https://github.com/geisty3-design/sideline-family-football/releases

---

## Features

- **Pro-Studio Broadcast Polish Suite (`v3.8.0` — Native Pixel Phone, Pixel Watch 4 & Web):**
  - **🛡 Broadcast Team Shield Crests & Live ESPN NFL/NCAA Logos (`ProStudioUi.java`, `EspnRosterClient.java`, `src/main.js`):** Beveled metallic/glass varsity shields with diagonal athletic sash and automatic condensed monograms (`FT`, `TIG`, `EAG`), plus async `LruCache` transparent official logo rendering for all 32 NFL and 750+ NCAA D1–D3 teams across the Scorebug, Box Score, Play Feed, and Pixel Watch 4 Orbs.
  - **✦ Custom 2dp Geometric Vector Icon Engine (Zero "Emoji Soup"):** Monochromatic anti-aliased `Canvas` vector `Path` icons (`ProStudioUi.VectorIconDrawable`) and `2px`-stroke inline SVGs that inherit dynamic team foreground colors across toolbars, bottom dock, primary gameday controls, and Pixel Watch 4 faces.
  - **⚡ Kinetic `"TOUCHDOWN!"` Broadcast Slash Takeover, Tabular Display Numerals (`tnum`) & Frosted `UNDO` Snackbar:** ESPN/FOX-style diagonal team-color `"TOUCHDOWN!"` graphic takeover on `+6` plays, zero-jitter `tnum` condensed numerals, zero-jump scroll preservation + `260ms` 120Hz `ValueAnimator` team-color morphing (`AmbientMeshView.java`), and an Android 18 floating frosted snackbar with inline 1-tap **`UNDO`** (replacing raw grey OS `Toast` popups).
  - **🏟 Next-Gen Stats Broadcast Turf Canvas (`GridironFieldView.java`, `#gridiron-svg`):** Dual middle-third stadium hash marks every yard, directional goal-line triangles (`◂20`, `40▸`), Red Zone crimson turf glow inside the 20s, diagonal endzone varsity slashes + outlined wordmarks, midfield shield medallion, and live **Last-Play Trajectory Pass Arcs & Ground Rush Lasers** (`prevBallOn` → `ballOn`).
  - **⌚ True Wear OS Burn-In-Safe Wireframe Ambient Always-On Display (AOD) on Pixel Watch 4 (`WatchMainActivity.java`, `WatchRingOverlayView.java`):** Automatically transitions after 22s of wrist inactivity (or 1-tap `Preview AOD`) into a `<2%`-lit-pixel `#000000` Wireframe Scorebug with a `±2.2dp` 60-second pixel-orbit shift and instant touch or **Rotating Crown** wake.
- **Standalone Native Google Pixel Watch 4 Wear OS App & Two-Way Live Sync (`v3.7.0` — `android-watch/`, `/api/watch-sync`):**
  - **⌚ True Standalone Wear OS Smartwatch App (`SidelineFamily-PixelWatch4.apk`, `com.sidelinefamily.football.watch`):** Built natively for the **Google Pixel Watch 4** (`41mm` & `45mm` curved Actua AMOLED dome display) with `<uses-feature android:name="android.hardware.type.watch" />` and `com.google.android.wearable.standalone = true`—runs 100% independently in your watch app launcher even when your phone is zipped inside your bag!
  - **👑 360° Chronograph Dual-Clock Bezel & Rotating Crown Control (`WatchRingOverlayView.java`, `WatchMainActivity.java`):** True-black `#000000` battery-saving OLED dial with 60 bezel ticks, outer 360° Game Clock arc + inner 360° Play/7s Flag Pass Clock arc, Dynamic Highlighted-Team Coloring, horizontal 4-face swipe (`Scorebug` ↔ `Score` ↔ `Chains` ↔ `Sync & Rules`), and **Pixel Watch 4 Rotating Crown** support (cycles faces on Scorebug, dials `±1 yd` live on Chains with micro-haptic clicks, and scrolls rulebooks).
  - **📳 Eyes-Free Referee Haptic Countdowns & Built-In Watch Speaker Whistle (`WatchSoundAndHaptics.java`):** Pulses your wrist at `10s`, `5s`, `4s`, `3s`, `2s`, `1s`, and `0s` horn on the Play / 7s Flag Pass timer + `2:00` Warning so you never have to take your eyes off the quarterback.
  - **🔗 Two-Way 6-Digit PIN Live Sync (`WatchSyncAndStorage.java`, `SidelineSafetyAndCastManager.java`):** Pair your Pixel Watch 4 with your Pixel Phone (or Web App) using a simple 6-digit numeric PIN (`0–9` circular wrist keypad)—tapping `+6 TD` or `Start Clock` on your **Pixel Watch 4** updates your **Pixel Phone**, **Family Bleacher QR Cast**, and **Bluetooth Tailgate PA Speaker** live!
- **Dynamic Highlighted-Team Coloring & Spacious Flagship Android 18 Layout (`v3.6.0` — Native Pixel & Web):**
  - **🎨 Live Highlighted-Team Color Palette (`UiTheme.java`, `AmbientMeshView.java`, `src/main.js`):** Tap either team's Scorebug card, possession badge, or the `Away / Home` scoring selector to highlight that team—dynamically deriving WCAG-contrast-safe Material 3 Expressive accents (`primary`, `primaryContainer`, `onPrimary`, `secondary`, Touchdown tiles, active navigation pill, Scorebug glow ring, and dominant multi-stop ambient mesh lighting) from the **highlighted team's jersey color** in both Daylight and OLED Night modes!
  - **🧰 Decluttered Header, Categorized Sideline Toolbox & Airy Spacing:** Replaces dense horizontal chip ribbons with a sleek **19-Rulebook Picker Drawer/Sheet**, a crisp **4–5 primary gameday action bar** (`🎙 Voice`, `🎥 Highlight Cam`, `🧰 Sideline Tools`, `Save`), a 3-section categorized **Sideline Toolbox** (*Gameday & Clocks*, *Broadcast, PA & Pixel Watch*, *League, Weather, Playoffs & Rosters*), and expanded padding & vertical rhythm across every card.
- **Wave 2 Overachiever Suite (`v3.5.0` — Native Google Pixel, Pixel Watch & Web):**
  - **🎥 Broadcast Highlight Cam Recorder (`BroadcastHighlightRecorder.java`, `src/wave2Suite.js`):** Record 10s or 15s live rear-camera sideline clips with the **ESPN/FOX-style Live Scorebug (`AWAY | HOME • Clock • Down & Distance • Latest Play Ticker`) burned directly onto every H.264 MP4 frame** (plus automatic animated Turf Replay fallback) ready to text via Android's native Share Sheet!
  - **📢 Bluetooth Speaker / Tailgate PA Stadium Announcer (`StadiumPaAnnouncer.java`):** Pair your Pixel to any Bluetooth tailgate speaker for energetic sportscaster TTS play calls (*"Touchdown Fleetwood Tigers! Number 12, Leo!"*) + 16-bit PCM **Hammond Stadium Organ `"CHARGE!"`**, **Crowd Touchdown Roar**, and **3rd-Down Hype Bell** soundboard stingers.
  - **⌚ Pixel Watch / Wear OS Wrist Scorekeeper & Haptic Ref Timer (`LockScreenScorebugReceiver.java`):** Mirrors a 4-button `WearableExtender` wrist card (`▶/⏸ Clock`, `⏭ Next Down`, `+6 Away`, `+6 Home`) onto any paired Pixel Watch, buzzes your wrist at `10s` Play Clock, `3.0s` Flag Pass Clock, and `2:00` Warning, and includes a **Circular OLED Wrist Ref Mode** (`?watch=1`).
  - **🏆 Saturday Jamboree & BAYFL Playoff Bracket / Tiebreaker Engine (`PlayoffGazetteAndAwards.java`):** Auto-seeds `BAYFL 6-Team (Top-2 Byes)`, `4-Team`, `8-Team`, and `Saturday 3-Field Jamboree` schedules using **Official BAYFL Tiebreakers** (`Standings Pts 2/1/0` → `Head-to-Head` → `Fewest Points Allowed`), loads matchups onto the Scoreboard in 1 tap, **automatically advances winners on `FINAL`**, and exports a `1400×960` Bracket PNG.
  - **📰 Postgame "The Sideline Gazette" Sports-Page Story & 🏅 Gold-Foil Youth Award Certificates:** Automatically writes a multi-paragraph hometown newspaper sports column + `1080×1380` Newspaper Front-Page PNG, and generates printable **`1400×1000` Gold-Bordered Youth Player Award Certificates** (`Game Ball Offensive MVP`, `Lockdown Flag Puller / Defensive MVP`, `Ironman 6+ Plays`, `Clutch Playmaker`, `Sportsmanship & Captain`, `Trench Warrior`).
- **Overachiever Sideline Suite (`v3.4.0` — All 6 Pillars on Native Pixel & Web):**
  - **🔒 Google Pixel Lock-Screen Scorebug, 30m PIAA Lightning Delay & Live Turf Wind (`LockScreenScorebugReceiver.java`, `SidelineSafetyAndCastManager.java`):** Ongoing Android 18 Lock-Screen & Always-On Display Scorebug (`▶ Start/Pause`, `+6 Away`, `+6 Home` without unlocking your phone), mandatory **30-Minute PIAA / NFHS Lightning Delay Countdown** (auto-pauses clocks, resets to `30:00` on new thunder/flash, displays earliest safe resume time), and live Open-Meteo **Stadium Weather, PIAA Heat-Index Advisory & Rotated Wind Vector Compass** rendered directly on the turf field.
  - **✓ Youth & BAYFL Participation / Compliance Trackers (`ProSidelineAnalyticsAndCards.java`, `src/overachieverSuite.js`):** Mandatory **6-Play Minimum-Play Requirement (BAYFL JV MPR)** tracker with automatic 4th-Quarter `<6 plays` alert, **BAYFL Tweener (>50% Varsity Snaps)** JV-eligibility tracker, and live **`(1/2 TD)` / `🔒2/2 CAP`** badges directly on player chips *before* the snap.
  - **🪙 Guided Pregame Coin Toss + Halftime Auto-Defer & 📈 Visual Drive Chart:** Animated coin flip (`Heads / Tails`), toss winner & `Receive` vs `Defer to 2nd Half` memory (Sideline Autopilot automatically spots the deferred team at Halftime!), plus a chronological **Visual Drive Chart** plotting team-colored drive arrows & outcomes across the field.
  - **🏆 Season Standings, Career Stat Leaders & 🖼 Broadcast Score Card PNGs:** Automatic Season Hub rolling up saved games into team `W-L-T` + **BAYFL `2/1/0` Standings Points** & Career Athlete Leaders, plus a 1-tap `1080×1320` ESPN/FOX-style **Broadcast Final-Score PNG Card** shared via Android's native Share Sheet or Web Share API.
  - **📺 Native Pixel → Live Family Bleacher QR Cast (`QrCodeGenerator.java`, `/api/bleacher-cast`):** 1-tap live broadcast from the native Pixel app (with offline queueing when rural field signal drops) or Web app, zero-dependency **ISO Version 4-L Scannable QR Code**, zero-login `?cast=XXXXXX` spectator scoreboard for parents & grandparents, and live **`👏 🔥 🏈 📣` Bleacher Cheer Reactions** beamed back to the scorekeeper!
  - **📋 Color-Coded 6-Play QB Wristband Play Designer:** Interactive touch-canvas route drawer (5 color-coded receiver/runner pens across `8v8 BAYFL Flag`, `5v5 Flag`, `7v7`, and `11v11 Tackle`) with 1-tap **`1400×980` 6-Panel Printable QB Wristband Card PNG** export.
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
