import EmptyState from '../../components/EmptyState.jsx'

/** Panel de administración. Su contenido llega en el issue #10–#12 y #23. */
export default function AdminHome() {
  return (
    <>
      <header className="page-header">
        <h1>Panel de administración</h1>
        <p>Catálogos, usuarios, eventos y donaciones.</p>
      </header>
      <div className="card">
        <EmptyState icon="🛠️" title="Aún no hay datos que mostrar">
          Aquí verás las ventas, las donaciones y los saldos por liquidar.
        </EmptyState>
      </div>
    </>
  )
}
