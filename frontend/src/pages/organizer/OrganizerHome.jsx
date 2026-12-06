import EmptyState from '../../components/EmptyState.jsx'

/** Mis eventos. Su contenido llega en el issue #15. */
export default function OrganizerHome() {
  return (
    <>
      <header className="page-header">
        <h1>Mis eventos</h1>
        <p>Configura la venta de tus funciones y revisa cómo van.</p>
      </header>
      <div className="card">
        <EmptyState icon="📅" title="Todavía no tienes eventos asignados">
          Cuando el administrador te asigne una función de RingMatch, aparecerá aquí para que configures zonas y precios.
        </EmptyState>
      </div>
    </>
  )
}
