/** Registra el service worker (solo en producción) y limpia los datos guardados al cerrar sesión. */
export function registerServiceWorker() {
  if (!('serviceWorker' in navigator) || !import.meta.env.PROD) return
  window.addEventListener('load', () => {
    navigator.serviceWorker.register(`${import.meta.env.BASE_URL}sw.js`, { scope: import.meta.env.BASE_URL }).catch(() => {
      // sin service worker la app funciona igual, solo sin modo sin conexión
    })
  })
}

export function clearOfflineData() {
  navigator.serviceWorker?.controller?.postMessage('clear-user-cache')
}
