import axios from 'axios'

export const TOKEN_KEY = 'ringpass.token'

/** Cliente HTTP de la API. En Docker, Nginx reenvía /api al backend; en desarrollo lo hace Vite. */
const api = axios.create({ baseURL: '/api', timeout: 15000 })

api.interceptors.request.use((config) => {
  let token = null
  try {
    token = localStorage.getItem(TOKEN_KEY)
  } catch {
    // almacenamiento no disponible (modo privado): se sigue sin token
  }
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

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
