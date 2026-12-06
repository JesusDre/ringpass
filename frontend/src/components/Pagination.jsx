/** Controles de paginación: anterior / siguiente y "Página X de Y". */
export default function Pagination({ page, totalPages, totalElements, onChange }) {
  if (totalPages <= 1) {
    return <p className="pagination-info">{totalElements} {totalElements === 1 ? 'registro' : 'registros'}</p>
  }
  return (
    <nav className="pagination" aria-label="Paginación">
      <button type="button" className="btn btn-ghost" onClick={() => onChange(page - 1)} disabled={page === 0}>
        ← Anterior
      </button>
      <span className="pagination-info">
        Página {page + 1} de {totalPages} · {totalElements} registros
      </span>
      <button
        type="button"
        className="btn btn-ghost"
        onClick={() => onChange(page + 1)}
        disabled={page >= totalPages - 1}
      >
        Siguiente →
      </button>
    </nav>
  )
}
