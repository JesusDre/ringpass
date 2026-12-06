import { useCallback, useMemo, useRef, useState } from 'react'
import { ToastContext } from './toastContext.js'

/** Avisos breves en la esquina inferior; se anuncian a lectores de pantalla. */
export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([])
  const nextId = useRef(1)

  const dismiss = useCallback((id) => setToasts((t) => t.filter((x) => x.id !== id)), [])

  const show = useCallback(
    (message, type = 'info', ms = 4500) => {
      const id = nextId.current++
      setToasts((t) => [...t, { id, message, type }])
      setTimeout(() => dismiss(id), ms)
    },
    [dismiss],
  )

  const api = useMemo(
    () => ({
      info: (m) => show(m, 'info'),
      success: (m) => show(m, 'success'),
      error: (m) => show(m, 'error', 7000),
    }),
    [show],
  )

  return (
    <ToastContext.Provider value={api}>
      {children}
      <div className="toasts" role="status" aria-live="polite">
        {toasts.map((t) => (
          <div key={t.id} className={`toast toast-${t.type}`}>
            <p>{t.message}</p>
            <button type="button" onClick={() => dismiss(t.id)} aria-label="Cerrar aviso">
              ×
            </button>
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  )
}

