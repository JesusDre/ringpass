import EmptyState from '../components/EmptyState.jsx'

/** Catálogo de eventos. Se conecta a la API en el issue #14. */
export default function Events() {
  return (
    <>
      <header className="page-header">
        <h1>Eventos</h1>
        <p>Funciones de boxeo amateur con venta de boletos.</p>
      </header>
      <div className="card">
        <EmptyState title="Aún no hay eventos a la venta">
          Cuando un organizador abra la venta de una función, aparecerá aquí.
        </EmptyState>
      </div>
    </>
  )
}
