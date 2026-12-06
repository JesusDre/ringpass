import { Link } from 'react-router-dom'
import EmptyState from '../components/EmptyState.jsx'

export default function NotFound() {
  return (
    <div className="card">
      <h1 className="sr-only">Página no encontrada</h1>
      <EmptyState
        icon="?"
        title="Página no encontrada"
        action={
          <Link to="/" className="btn btn-primary">
            Volver al inicio
          </Link>
        }
      >
        La dirección que abriste no existe o cambió.
      </EmptyState>
    </div>
  )
}
