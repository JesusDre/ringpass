import { Navigate, Outlet, useLocation } from 'react-router-dom'
import Spinner from '../components/Spinner.jsx'
import Forbidden from '../pages/Forbidden.jsx'
import { useAuth } from './authContext.js'

/**
 * Protege rutas. Sin sesión lleva al login (y regresa aquí después).
 * Con `roles`, solo esos roles pasan; los demás ven la página de "sin permiso".
 * El backend aplica las mismas reglas: esto solo evita mostrar pantallas inútiles.
 * Con contraseña temporal, solo se puede usar Mi perfil hasta cambiarla.
 */
export default function RequireAuth({ roles }) {
  const { status, user } = useAuth()
  const location = useLocation()
  if (status === 'loading') return <Spinner label="Verificando tu sesión…" />
  if (status !== 'authenticated') {
    return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />
  }
  if (user.mustChangePassword && location.pathname !== '/perfil') return <Navigate to="/perfil" replace />
  if (roles && !roles.includes(user.role)) return <Forbidden />
  return <Outlet />
}
