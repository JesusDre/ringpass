import { useCallback, useEffect, useMemo, useState } from 'react'
import { authApi } from '../api/auth.js'
import { SESSION_EXPIRED, cacheUser, readCachedUser, readToken, saveToken } from '../api/client.js'
import { useToast } from '../components/toastContext.js'
import { clearOfflineData } from '../pwa.js'
import { AuthContext } from './authContext.js'

const RETRY_MS = 5000

export function AuthProvider({ children }) {
  const toast = useToast()
  // Con token guardado se arranca con el último usuario conocido (si lo hay) y se confirma con el backend.
  const [user, setUser] = useState(() => (readToken() ? readCachedUser() : null))
  const [status, setStatus] = useState(() => {
    if (!readToken()) return 'guest'
    return readCachedUser() ? 'authenticated' : 'loading'
  })
  const [verified, setVerified] = useState(false)
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    if (verified || !readToken()) return
    let active = true
    let timer
    authApi.me().then(
      (u) => {
        if (!active) return
        cacheUser(u)
        setUser(u)
        setStatus('authenticated')
        setVerified(true)
      },
      (e) => {
        if (!active) return
        const code = e.response?.status
        if (code === 401 || code === 403) {
          // La sesión ya no es válida (el interceptor ya borró el token).
          cacheUser(null)
          setUser(null)
          setStatus('guest')
          setVerified(true)
        } else {
          // Servidor caído o sin conexión: se conserva la sesión y se reintenta.
          if (!readCachedUser()) setStatus('guest')
          timer = setTimeout(() => setAttempt((n) => n + 1), RETRY_MS)
        }
      },
    )
    return () => {
      active = false
      clearTimeout(timer)
    }
  }, [verified, attempt])

  useEffect(() => {
    const onExpired = () => {
      cacheUser(null)
      setUser(null)
      setStatus('guest')
      toast.info('Tu sesión terminó. Inicia sesión de nuevo.')
    }
    window.addEventListener(SESSION_EXPIRED, onExpired)
    return () => window.removeEventListener(SESSION_EXPIRED, onExpired)
  }, [toast])

  const start = useCallback((res) => {
    saveToken(res.token)
    cacheUser(res.user)
    setUser(res.user)
    setStatus('authenticated')
    setVerified(true)
    return res.user
  }, [])

  const login = useCallback((data) => authApi.login(data).then(start), [start])
  const register = useCallback((data) => authApi.register(data).then(start), [start])
  /** Tras editar el perfil. */
  const updateUser = useCallback((u) => {
    cacheUser(u)
    setUser(u)
  }, [])

  const logout = useCallback(() => {
    clearOfflineData()
    saveToken(null)
    cacheUser(null)
    setUser(null)
    setStatus('guest')
  }, [])

  const value = useMemo(
    // replaceSession: tras cambiar la contraseña el backend entrega un token nuevo
    () => ({ user, status, login, register, logout, updateUser, replaceSession: start }),
    [user, status, login, register, logout, updateUser, start],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
