import axios from 'axios'

// Varios ambientes comparten dominio (https://ringmatch.duckdns.org/<ambiente>/ringpass/):
// las claves incluyen la ruta base para que test y prod no compartan sesión.
const BASE = import.meta.env.BASE_URL
const SUFIJO = BASE === '/' ? '' : `:${BASE}`
export const TOKEN_KEY = `ringpass.token${SUFIJO}`
const USER_KEY = `ringpass.user${SUFIJO}`
/** Evento que avisa a la app que la sesión venció o fue revocada. */
export const SESSION_EXPIRED = 'ringpass:session-expired'

export function readToken() {
  try {
    return localStorage.getItem(TOKEN_KEY)
  } catch {
    return null // almacenamiento no disponible (modo privado)
  }
}

export function saveToken(token) {
  try {
    if (token) localStorage.setItem(TOKEN_KEY, token)
    else localStorage.removeItem(TOKEN_KEY)
  } catch {
    // sin almacenamiento la sesión dura lo que la pestaña
  }
}

/** Último usuario confirmado por el backend: permite seguir con sesión si el servidor no responde. */
export function readCachedUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) ?? 'null')
  } catch {
    return null
  }
}

export function cacheUser(user) {
  try {
    if (user) localStorage.setItem(USER_KEY, JSON.stringify(user))
    else localStorage.removeItem(USER_KEY)
  } catch {
    // sin almacenamiento no hay copia local
  }
}

/** Cliente HTTP de la API. En Docker, Nginx reenvía /api al backend; en desarrollo lo hace Vite. */
const api = axios.create({ baseURL: `${BASE}api`, timeout: 15000 })

api.interceptors.request.use((config) => {
  const token = readToken()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

// Un 401 con token guardado significa que la sesión ya no sirve (venció o se desactivó la cuenta).
api.interceptors.response.use(
  (r) => r,
  (error) => {
    const sentToken = error.config?.headers?.Authorization
    if (error.response?.status === 401 && sentToken) {
      saveToken(null)
      cacheUser(null)
      window.dispatchEvent(new Event(SESSION_EXPIRED))
    }
    return Promise.reject(error)
  },
)

/** Convierte cualquier error de Axios en un mensaje en español listo para mostrar. */
export function errorMessage(error) {
  if (!error?.response) {
    return navigator.onLine === false
      ? 'Estás sin conexión. Revisa tu internet e intenta de nuevo.'
      : 'No se pudo contactar al servidor. Intenta de nuevo en unos segundos.'
  }
  return error.response.data?.message ?? 'Ocurrió un error inesperado. Intenta de nuevo.'
}

/** Errores por campo que devuelve el backend en validaciones (400). */
export function fieldErrors(error) {
  return error?.response?.data?.fields ?? {}
}

export default api
