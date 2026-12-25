// Filled in at build time by vite.config.ts.
const VERSION = '__VERSION__'
const SHELL = __SHELL__
const API = '__API__'

const SHELL_CACHE = `shell-${VERSION}`
const DATA_CACHE = 'scorecard-v1'
// Public, read-only data needed to show the scorecard offline. Nothing personal is ever cached.
const OFFLINE_DATA = /^\/api\/matches(\/demo\/(scorecard|balls|summaries))?$/

self.addEventListener('install', (event) => {
  event.waitUntil(caches.open(SHELL_CACHE).then((c) => c.addAll(SHELL)).then(() => self.skipWaiting()))
})

self.addEventListener('activate', (event) => {
  event.waitUntil(caches.keys()
    .then((keys) => Promise.all(keys.filter((k) => k.startsWith('shell-') && k !== SHELL_CACHE).map((k) => caches.delete(k))))
    .then(() => self.clients.claim()))
})

async function networkFirst(request, cacheName, fallback) {
  const cache = await caches.open(cacheName)
  try {
    const response = await fetch(request)
    if (response.ok) await cache.put(request, response.clone())
    return response
  } catch (error) {
    const saved = (await cache.match(request)) || (fallback && (await caches.match(fallback)))
    if (saved) return saved
    throw error
  }
}

self.addEventListener('fetch', (event) => {
  const { request } = event
  if (request.method !== 'GET') return
  const url = new URL(request.url)
  if (OFFLINE_DATA.test(url.pathname)) {
    event.respondWith(networkFirst(request, DATA_CACHE))
  } else if (url.origin === self.location.origin && !url.pathname.startsWith('/api/')) {
    if (request.mode === 'navigate') event.respondWith(fetch(request).catch(() => caches.match('/index.html')))
    else event.respondWith(caches.match(request).then((hit) => hit || fetch(request)))
  }
})

// Push messages carry no data, so the latest wicket is fetched here.
self.addEventListener('push', (event) => {
  event.waitUntil((async () => {
    let body = 'A wicket has fallen.'
    try {
      const response = await fetch(`${API}/api/matches/demo/balls?tail=40`)
      const { balls } = await response.json()
      const ball = balls.reverse().find((b) => b.data.wicket)
      if (ball) body = `${ball.data.wicket.player.name} is out. ${ball.data.score.runs}/${ball.data.score.wickets}`
    } catch { /* keep the general message */ }
    await self.registration.showNotification('Wicket!', { body, icon: '/icon-192.png', tag: 'wicket' })
  })())
})

self.addEventListener('notificationclick', (event) => {
  event.notification.close()
  event.waitUntil(self.clients.openWindow('/match'))
})
