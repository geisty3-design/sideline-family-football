const CACHE_NAME = 'sideline-family-pixel-v10.0.5';
const APP_SHELL = [
  '/',
  '/index.html',
  '/styles.css',
  '/manifest.webmanifest',
  '/icons/icon-192.png',
  '/icons/icon-512.png',
  '/images/stadium-hero.jpg',
  '/images/football-macro.jpg',
  '/images/stadium-aerial.jpg',
  '/images/td-pylon.jpg',
  '/images/fg-uprights.jpg',
  '/images/helmet-turf.jpg',
  '/src/main.js',
  '/src/presets.js',
  '/src/bayfl.js',
  '/src/overachieverSuite.js',
  '/src/wave2Suite.js',
  '/src/wave4Suite.js',
  '/src/wave5Suite.js',
  '/src/wave6Suite.js',
  '/src/wave7LiveHub.js',
  '/src/wave8ProEcosystem.js',
  '/src/wave9UtilitySuite.js',
  '/src/wave10Season2027Suite.js',
  '/src/dreambeansBridge.js',
  '/src/wave12FlagshipSuite.js',
  '/src/wave13V5MajorSuite.js',
  '/src/wave14V6MajorSuite.js',
  '/src/wave15V7MajorSuite.js',
  '/src/wave16SeasonAndSidelineOps.js',
  '/src/wave17FieldSafetyAndCoaching.js',
  '/src/wave18V8MajorSuite.js',
  '/src/wave19PositionRecognitionSuite.js',
  '/src/wave20TeamOpsAndParentCommsSuite.js',
  '/src/wave21Watch4SuperpowersSuite.js',
  '/src/wave22YouthComplianceSuite.js',
  '/src/wave23LiveGamedayProSuite.js',
  '/src/wave24OcIntelligenceSuite.js',
  '/src/wave25HighlightsAndKeepsakesSuite.js',
  '/src/wave26ProOfficiatingSuite.js',
  '/src/wave27Offseason7v7AndFavoritesSuite.js',
  '/src/wave28FastBreakErgonomicsSuite.js',
  '/src/wave29DcWarRoomSuite.js',
  '/src/wave30SpecialTeamsMasterySuite.js',
  '/src/wave31V10MultiDeviceMeshSuite.js',
  '/src/wave32YouthAthleteDevSuite.js',
  '/src/wave33QbAndWrPassingLabSuite.js',
  '/src/wave34OlineAndRbTeLabSuite.js',
  '/src/firebase.js',
  '/src/rostersApi.js',
  '/src/d2Schools.js',
  '/firebase-applet-config.js',
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches
      .open(CACHE_NAME)
      .then((cache) => cache.addAll(APP_SHELL))
      .then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((keys) =>
        Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k)))
      )
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (event) => {
  const req = event.request;
  if (req.method !== 'GET') return;

  const url = new URL(req.url);
  // Never cache live API calls, APK binary downloads, or Firebase/Google Auth requests
  if (
    url.origin !== self.location.origin ||
    url.pathname.startsWith('/api/') ||
    url.pathname.startsWith('/downloads/') ||
    url.pathname.startsWith('/.well-known/')
  ) {
    return;
  }

  // Network-first with offline app-shell fallback for unreliable sideline cell signal
  event.respondWith(
    fetch(req)
      .then((networkResp) => {
        if (networkResp && networkResp.status === 200) {
          const clone = networkResp.clone();
          caches.open(CACHE_NAME).then((c) => c.put(req, clone));
        }
        return networkResp;
      })
      .catch(() =>
        caches.match(req).then((cached) => cached || caches.match('/index.html'))
      )
  );
});
