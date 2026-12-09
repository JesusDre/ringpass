import { useSyncExternalStore } from 'react'

const subscribe = (cb) => {
  window.addEventListener('online', cb)
  window.addEventListener('offline', cb)
  return () => {
    window.removeEventListener('online', cb)
    window.removeEventListener('offline', cb)
  }
}

/** true si el navegador tiene conexión (RF-44). */
export default function useOnline() {
  return useSyncExternalStore(subscribe, () => navigator.onLine, () => true)
}
