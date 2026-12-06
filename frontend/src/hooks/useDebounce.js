import { useEffect, useState } from 'react'

/** Devuelve `value` cuando deja de cambiar durante `ms` (para búsquedas mientras se escribe). */
export default function useDebounce(value, ms = 300) {
  const [debounced, setDebounced] = useState(value)
  useEffect(() => {
    const t = setTimeout(() => setDebounced(value), ms)
    return () => clearTimeout(t)
  }, [value, ms])
  return debounced
}
