/* Service worker de RingPass (PWA).
 * - Precarga la app (index.html) para abrir sin conexión.
 * - Archivos estáticos: primero caché (llevan hash en el nombre).
 * - Navegación: primero red; sin conexión, la app guardada.
 * - Mis boletos y mis compras: primero red; sin conexión, la última copia (RF-45).
 * - El resto de la API nunca se guarda (datos que deben estar al día).
 */
const VERSION = 'v1'
const SHELL = `ringpass-shell-${VERSION}`
const ASSETS = `ringpass-assets-${VERSION}`
const API = 'ringpass-api'
const OFFLINE_API = ['/api/tickets/mine', '/api/orders/mine', '/api/donations/mine']

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(SHELL).then((c) => c.addAll(['/', '/index.html', '/favicon.svg', '/manifest.webmanifest', '/icons/icon-192.png'])),
  )
  self.skipWaiting()
})

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(keys.filter((k) => ![SHELL, ASSETS, API].includes(k)).map((k) => caches.delete(k))),
    ),
  )
  self.clients.claim()
})

// Al cerrar sesión la app pide borrar los boletos guardados en este dispositivo.
self.addEventListener('message', (event) => {
  if (event.data === 'clear-user-cache') event.waitUntil(caches.delete(API))
})

self.addEventListener('fetch', (event) => {
  const req = event.request
  if (req.method !== 'GET') return
  const url = new URL(req.url)
  if (url.origin !== self.location.origin) return

  if (OFFLINE_API.includes(url.pathname)) {
    event.respondWith(networkFirst(req, API))
  } else if (url.pathname.startsWith('/api/')) {
    return // siempre a la red
  } else if (req.mode === 'navigate') {
    event.respondWith(fetch(req).catch(() => caches.match('/index.html')))
  } else if (url.pathname.startsWith('/assets/') || url.pathname.startsWith('/icons/')) {
    event.respondWith(cacheFirst(req, ASSETS))
  }
})

async function networkFirst(req, cacheName) {
  const cache = await caches.open(cacheName)
  try {
    const res = await fetch(req)
    if (res.ok) cache.put(req, res.clone())
    return res
  } catch {
    // La llave de caché incluye la URL; el encabezado Authorization no forma parte de ella.
    const cached = await cache.match(req)
    if (cached) return cached
    throw new Error('sin conexión')
  }
}

async function cacheFirst(req, cacheName) {
  const cached = await caches.match(req)
  if (cached) return cached
  const res = await fetch(req)
  if (res.ok) (await caches.open(cacheName)).put(req, res.clone())
  return res
}
