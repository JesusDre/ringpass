import { useEffect, useId, useRef } from 'react'

/**
 * Ventana modal accesible basada en <dialog>: atrapa el foco, se cierra con Esc
 * y regresa el foco al elemento que la abrió.
 */
export default function Modal({ open, title, onClose, children, footer, size = 'md' }) {
  const ref = useRef(null)
  const titleId = useId()

  // Al cerrar (o desmontar) regresa el foco a quien abrió la ventana.
  useEffect(() => {
    if (!open) return
    const opener = document.activeElement
    return () => {
      if (opener instanceof HTMLElement && opener.isConnected) opener.focus()
    }
  }, [open])

  useEffect(() => {
    const d = ref.current
    if (!d) return
    if (open && !d.open) {
      d.showModal()
      // showModal() enfoca el primer botón (cerrar); mejor el primer campo editable, si hay.
      d.querySelector('.modal-body input:not([disabled]), .modal-body textarea, .modal-body select')?.focus()
    }
    if (!open && d.open) d.close()
  }, [open])

  return (
    <dialog
      ref={ref}
      className={`modal modal-${size}`}
      aria-labelledby={titleId}
      onCancel={(e) => {
        e.preventDefault()
        onClose()
      }}
      onClick={(e) => {
        if (e.target === ref.current) onClose() // clic en el fondo
      }}
    >
      {open && (
        <div className="modal-body">
          <header className="modal-header">
            <h2 id={titleId}>{title}</h2>
            <button type="button" className="modal-close" onClick={onClose} aria-label="Cerrar">
              ×
            </button>
          </header>
          {children}
          {footer && <footer className="modal-footer">{footer}</footer>}
        </div>
      )}
    </dialog>
  )
}
