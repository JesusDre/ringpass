import { forwardRef, useId, useState } from 'react'

/** Campo de contraseña con botón para mostrarla u ocultarla. */
const PasswordField = forwardRef(function PasswordField({ label, error, describedBy, ...props }, ref) {
  const id = useId()
  const [visible, setVisible] = useState(false)
  const ids = [describedBy, error && `${id}-error`].filter(Boolean).join(' ') || undefined
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <div className="input-group">
        <input
          id={id}
          ref={ref}
          type={visible ? 'text' : 'password'}
          aria-invalid={error ? 'true' : undefined}
          aria-describedby={ids}
          {...props}
        />
        <button
          type="button"
          className="input-addon"
          onClick={() => setVisible((v) => !v)}
          aria-pressed={visible}
          aria-label={visible ? 'Ocultar contraseña' : 'Mostrar contraseña'}
        >
          {visible ? 'Ocultar' : 'Ver'}
        </button>
      </div>
      {error && (
        <span id={`${id}-error`} className="field-error">
          {error}
        </span>
      )}
    </div>
  )
})

export default PasswordField
