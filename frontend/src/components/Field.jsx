import { forwardRef, useId } from 'react'

/**
 * Campo de formulario con etiqueta, ayuda y error accesibles.
 * Uso con React Hook Form: <Field label="Correo" error={errors.email?.message} {...register('email')} />
 */
const Field = forwardRef(function Field({ label, hint, error, as = 'input', children, ...props }, ref) {
  const id = useId()
  const describedBy = [hint && `${id}-hint`, error && `${id}-error`].filter(Boolean).join(' ') || undefined
  const Control = as

  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <Control id={id} ref={ref} aria-invalid={error ? 'true' : undefined} aria-describedby={describedBy} {...props}>
        {children}
      </Control>
      {hint && !error && <span id={`${id}-hint`} className="field-hint">{hint}</span>}
      {error && <span id={`${id}-error`} className="field-error">{error}</span>}
    </div>
  )
})

export default Field
