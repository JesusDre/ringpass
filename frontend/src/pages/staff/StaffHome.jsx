import EmptyState from '../../components/EmptyState.jsx'

/** Taquilla. Su contenido llega en el issue #19. */
export default function StaffHome() {
  return (
    <>
      <header className="page-header">
        <h1>Taquilla</h1>
        <p>Valida los boletos en la entrada.</p>
      </header>
      <div className="card">
        <EmptyState icon="📷" title="No tienes eventos asignados">
          Cuando un organizador te asigne a una función, podrás escanear sus boletos desde aquí.
        </EmptyState>
      </div>
    </>
  )
}
