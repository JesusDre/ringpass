import { Navigate, Outlet, useLocation } from 'react-router-dom'
import Spinner from '../components/Spinner.jsx'
import { useAuth } from './authContext.js'

/** Rutas que piden sesión iniciada. Sin sesión, lleva al login y regresa aquí después. */
export default function RequireAuth() {
  const { status } = useAuth()
  const location = useLocation()
  if (status === 'loading') return <Spinner label="Verificando tu sesión…" />
  if (status !== 'authenticated') {
    return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />
  }
  return <Outlet />
}
