/** Marco centrado para las pantallas de inicio de sesión y registro. */
export default function AuthShell({ title, subtitle, children, footer }) {
  return (
    <div className="auth-shell">
      <div className="card auth-card">
        <header className="auth-header">
          <img src={`${import.meta.env.BASE_URL}favicon.svg`} alt="" width="44" height="44" />
          <h1>{title}</h1>
          {subtitle && <p>{subtitle}</p>}
        </header>
        {children}
      </div>
      {footer && <p className="auth-footer">{footer}</p>}
    </div>
  )
}
