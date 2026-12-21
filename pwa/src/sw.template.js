/* eslint-disable no-restricted-globals */
// PinPoint SST — Offline-First Service Worker (prompt-based updates)
// Version & precache list are automatically stamped on every `npm run build`.
const CACHE_NAME = 'pinpoint-sst-__CACHE_VERSION__';
const PRECACHE_URLS = __PRECACHE_URLS__;

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then(async (cache) => {
      // Precache every app shell asset, stylesheet, script, icon, map image, state mask, and SST JSON data
      await Promise.all(
        PRECACHE_URLS.map(async (url) => {
          const req = new Request(url, { cache: 'reload' });
          const res = await fetch(req);
          if (!res.ok) {
            throw new Error(`Failed to precache ${url}: ${res.status}`);
          }
          await cache.put(url, res);
        })
      );
    })
  );
  // Intentionally do NOT call skipWaiting() automatically (registerType: 'prompt').
  // The UI displays "New update available — Tap to Refresh" and sends SKIP_WAITING on user click.
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    (async () => {
      const keys = await caches.keys();
      await Promise.all(
        keys
          .filter((key) => key.startsWith('pinpoint-sst-') && key !== CACHE_NAME)
          .map((key) => caches.delete(key))
      );
      await self.clients.claim();
    })()
  );
});

self.addEventListener('message', (event) => {
  if (event.data && event.data.type === 'SKIP_WAITING') {
    self.skipWaiting();
  }
});

self.addEventListener('fetch', (event) => {
  const { request } = event;
  if (request.method !== 'GET') return;

  const url = new URL(request.url);
  if (url.origin !== self.location.origin) return;

  // Never intercept sw.js itself so browsers always check for updates cleanly
  if (url.pathname.endsWith('/sw.js')) return;

  // App navigation: cache-first offline shell with fallback to cached index.html
  if (request.mode === 'navigate') {
    event.respondWith(
      (async () => {
        const cache = await caches.open(CACHE_NAME);
        const cached =
          (await cache.match('./index.html')) ||
          (await cache.match('./'));
        if (cached) return cached;
        try {
          const network = await fetch(request);
          if (network && network.ok) {
            cache.put('./index.html', network.clone());
          }
          return network;
        } catch {
          return new Response('Offline — please reconnect once to finish setup.', {
            status: 503,
            headers: { 'Content-Type': 'text/plain; charset=utf-8' }
          });
        }
      })()
    );
    return;
  }

  // All static assets, map images, state mask, icons, and map_data.json: 100% Cache-First (Airplane Mode ready!)
  event.respondWith(
    (async () => {
      const cache = await caches.open(CACHE_NAME);
      const cached =
        (await cache.match(request, { ignoreSearch: true })) ||
        (await cache.match(url.pathname, { ignoreSearch: true }));
      if (cached) return cached;

      try {
        const network = await fetch(request);
        if (network && network.ok && network.type === 'basic') {
          cache.put(request, network.clone());
        }
        return network;
      } catch {
        return new Response('', { status: 504, statusText: 'Offline' });
      }
    })()
  );
});
