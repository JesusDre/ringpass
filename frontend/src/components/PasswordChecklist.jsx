import { PASSWORD_RULES } from '../utils/schemas.js'

/** Muestra en vivo qué requisitos de la contraseña ya se cumplen. */
export default function PasswordChecklist({ value = '', id }) {
  return (
    <ul className="checklist" id={id} aria-label="Requisitos de la contraseña">
      {PASSWORD_RULES.map((r) => {
        const ok = r.test(value)
        return (
          <li key={r.id} className={ok ? 'ok' : undefined}>
            <span aria-hidden="true">{ok ? '✓' : '•'}</span> {r.label}
            <span className="sr-only">{ok ? ' (cumplido)' : ' (pendiente)'}</span>
          </li>
        )
      })}
    </ul>
  )
}
