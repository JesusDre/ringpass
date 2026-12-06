import EmptyState from '../../components/EmptyState.jsx'

/** Mis boletos. Su contenido llega en el issue #18. */
export default function MyTickets() {
  return (
    <>
      <header className="page-header">
        <h1>Mis boletos</h1>
        <p>Tus boletos y donaciones.</p>
      </header>
      <div className="card">
        <EmptyState icon="🎟️" title="Aún no tienes boletos">
          Cuando compres boletos para una función, aparecerán aquí con su código QR.
        </EmptyState>
      </div>
    </>
  )
}
