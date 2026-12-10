import { Link, NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/authContext.js'
import { ROLE_LABEL, ROLE_NAV } from '../auth/roles.js'
import { useToast } from './toastContext.js'

export default function Navbar() {
  const { user, status, logout } = useAuth()
  const toast = useToast()
  const navigate = useNavigate()

  const onLogout = () => {
    logout()
    toast.info('Cerraste sesión.')
    navigate('/')
  }

  return (
    <header className="navbar">
      <nav className="container navbar-inner" aria-label="Principal">
        <Link to="/" className="brand" aria-label="RingPass, inicio">
          <img src={`${import.meta.env.BASE_URL}favicon.svg`} alt="" />
          <span className="brand-text">
            Ring<span>Pass</span>
          </span>
        </Link>

        <ul className="nav-links">
          <li>
            <NavLink to="/eventos">Eventos</NavLink>
          </li>
          {status === 'authenticated' &&
            ROLE_NAV[user.role].map((l) => (
              <li key={l.to}>
                <NavLink to={l.to} end={l.end}>
                  {l.label}
                </NavLink>
              </li>
            ))}
          {status === 'guest' && (
            <>
              <li>
                <NavLink to="/login">Entrar</NavLink>
              </li>
              <li>
                <NavLink to="/registro">Crear cuenta</NavLink>
              </li>
            </>
          )}
        </ul>

        {status === 'authenticated' && (
          <div className="nav-account">
            <NavLink to="/perfil" className="nav-user-name" aria-label={`Mi perfil: ${user.fullName}`}>
              {user.firstName}
              <small>{ROLE_LABEL[user.role]}</small>
            </NavLink>
            <button type="button" className="nav-logout" onClick={onLogout}>
              Salir
            </button>
          </div>
        )}
      </nav>
    </header>
  )
}
