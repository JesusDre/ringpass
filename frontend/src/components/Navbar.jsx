import { Link, NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/authContext.js'
import { useToast } from './toastContext.js'

const ROLE_LABEL = {
  SUPERADMIN: 'SuperAdmin',
  ORGANIZER: 'Organizador',
  STAFF: 'Taquilla',
  FAN: 'Aficionado',
}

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
          <img src="/favicon.svg" alt="" />
          <span className="brand-text">
            Ring<span>Pass</span>
          </span>
        </Link>
        <ul className="nav-links">
          <li>
            <NavLink to="/eventos">Eventos</NavLink>
          </li>
          {status === 'guest' && (
            <>
              <li>
                <NavLink to="/login">Entrar</NavLink>
              </li>
              <li className="hide-sm">
                <NavLink to="/registro">Crear cuenta</NavLink>
              </li>
            </>
          )}
          {status === 'authenticated' && (
            <li className="nav-user">
              <NavLink to="/perfil" className="nav-user-name" aria-label={`Mi perfil: ${user.fullName}`}>
                {user.firstName}
                <small>{ROLE_LABEL[user.role]}</small>
              </NavLink>
              <button type="button" className="nav-logout" onClick={onLogout}>
                Salir
              </button>
            </li>
          )}
        </ul>
      </nav>
    </header>
  )
}
