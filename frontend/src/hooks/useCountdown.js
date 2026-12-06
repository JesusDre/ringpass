import { useEffect, useState } from 'react'

/** Segundos restantes hasta cero, contando desde `initialSeconds` (se reinicia si cambia `key`). */
export default function useCountdown(initialSeconds, key) {
  const [state, setState] = useState({ key, left: initialSeconds })
  const left = state.key === key ? state.left : initialSeconds

  useEffect(() => {
    if (left <= 0) return
    const t = setTimeout(() => setState({ key, left: left - 1 }), 1000)
    return () => clearTimeout(t)
  }, [left, key])

  return left
}
