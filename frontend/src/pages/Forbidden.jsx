import { Link } from 'react-router-dom'
import { useAuth } from '../auth/authContext.js'
import { ROLE_HOME, ROLE_LABEL } from '../auth/roles.js'
import EmptyState from '../components/EmptyState.jsx'

export default function Forbidden() {
  const { user } = useAuth()
  return (
    <div className="card">
      <EmptyState
        icon="🔒"
        title="No tienes acceso a esta sección"
        action={
          <Link to={ROLE_HOME[user.role]} className="btn btn-primary">
            Ir a mi inicio
          </Link>
        }
      >
        Tu cuenta es de tipo {ROLE_LABEL[user.role]} y esta página es para otro tipo de usuario.
      </EmptyState>
    </div>
  )
}
