import { useCallback, useEffect, useRef, useState } from 'react'
import { errorMessage } from '../api/client.js'

/**
 * Ejecuta una función asíncrona y expone { data, loading, error, reload }
 * para pintar los estados de carga, error y vacío.
 * Vuelve a ejecutarse cuando cambia `key` (por ejemplo, un filtro o un id).
 */
export default function useAsync(fn, key = '') {
  const fnRef = useRef(fn)
  useEffect(() => {
    fnRef.current = fn
  })

  const [attempt, setAttempt] = useState(0)
  const request = `${key}#${attempt}`
  const [result, setResult] = useState({ for: null, data: null, error: null })

  useEffect(() => {
    let active = true
    fnRef.current().then(
      (data) => active && setResult({ for: request, data, error: null }),
      (e) => active && setResult({ for: request, data: null, error: errorMessage(e) }),
    )
    return () => {
      active = false
    }
  }, [request])

  const reload = useCallback(() => setAttempt((n) => n + 1), [])
  const loading = result.for !== request

  return {
    data: loading ? null : result.data,
    error: loading ? null : result.error,
    loading,
    reload,
  }
}
