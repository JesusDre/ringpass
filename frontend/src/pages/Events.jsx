import { useMemo } from 'react'
import { useSearchParams } from 'react-router-dom'
import { eventsApi } from '../api/events.js'
import EmptyState from '../components/EmptyState.jsx'
import ErrorState from '../components/ErrorState.jsx'
import Pagination from '../components/Pagination.jsx'
import PublicEventCard from '../components/PublicEventCard.jsx'
import Spinner from '../components/Spinner.jsx'
import useAsync from '../hooks/useAsync.js'
import useDebounce from '../hooks/useDebounce.js'

const PAGE_SIZE = 12

/** Catálogo público. Los filtros viven en la URL para poder compartir la búsqueda. */
export default function Events() {
  const [params, setParams] = useSearchParams()
  const q = params.get('q') ?? ''
  const state = params.get('estado') ?? ''
  const from = params.get('desde') ?? ''
  const to = params.get('hasta') ?? ''
  const page = Number(params.get('pagina') ?? 0)
  const query = useDebounce(q.trim())

  const update = (changes) => {
    const next = new URLSearchParams(params)
    Object.entries(changes).forEach(([k, v]) => (v === '' || v == null ? next.delete(k) : next.set(k, v)))
    if (!('pagina' in changes)) next.delete('pagina')
    setParams(next, { replace: true })
  }

  const apiParams = useMemo(
    () => ({
      q: query || undefined,
      state: state || undefined,
      from: from || undefined,
      to: to || undefined,
      page,
      size: PAGE_SIZE,
    }),
    [query, state, from, to, page],
  )
  const { data, loading, error, reload } = useAsync(() => eventsApi.list(apiParams), JSON.stringify(apiParams))
  const states = useAsync(() => eventsApi.states())
  const filtered = Boolean(query || state || from || to)

  return (
    <>
      <header className="page-header">
        <h1>Eventos</h1>
        <p>Funciones de boxeo amateur con boletos a la venta.</p>
      </header>

      <form className="filters card" role="search" onSubmit={(e) => e.preventDefault()}>
        <div className="field filters-search">
          <label htmlFor="f-q">Buscar</label>
          <input
            id="f-q"
            type="search"
            placeholder="Nombre del evento, recinto o ciudad"
            value={q}
            onChange={(e) => update({ q: e.target.value })}
          />
        </div>
        <div className="field">
          <label htmlFor="f-estado">Estado</label>
          <select id="f-estado" value={state} onChange={(e) => update({ estado: e.target.value })}>
            <option value="">Todos</option>
            {(states.data ?? []).map((s) => (
              <option key={s} value={s}>
                {s}
              </option>
            ))}
          </select>
        </div>
        <div className="field">
          <label htmlFor="f-desde">Desde</label>
          <input id="f-desde" type="date" value={from} onChange={(e) => update({ desde: e.target.value })} />
        </div>
        <div className="field">
          <label htmlFor="f-hasta">Hasta</label>
          <input id="f-hasta" type="date" value={to} min={from || undefined} onChange={(e) => update({ hasta: e.target.value })} />
        </div>
        {filtered && (
          <button type="button" className="btn btn-ghost filters-clear" onClick={() => setParams({}, { replace: true })}>
            Limpiar filtros
          </button>
        )}
      </form>

      {loading && !data && <Spinner />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && data.content.length === 0 && (
        <div className="card">
          <EmptyState icon="🎟️" title={filtered ? 'Sin resultados' : 'Aún no hay eventos a la venta'}>
            {filtered
              ? 'Prueba con otras fechas o quita algún filtro.'
              : 'Cuando un organizador abra la venta de una función, aparecerá aquí.'}
          </EmptyState>
        </div>
      )}
      {data && data.content.length > 0 && (
        <>
          <ul className="public-events" aria-busy={loading}>
            {data.content.map((ev) => (
              <PublicEventCard key={ev.eventId} event={ev} />
            ))}
          </ul>
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            totalElements={data.totalElements}
            onChange={(p) => update({ pagina: p })}
          />
        </>
      )}
    </>
  )
}
