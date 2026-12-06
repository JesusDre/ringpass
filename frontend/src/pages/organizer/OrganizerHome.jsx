import { Link } from 'react-router-dom'
import { eventSalesApi } from '../../api/eventSales.js'
import EmptyState from '../../components/EmptyState.jsx'
import ErrorState from '../../components/ErrorState.jsx'
import EventDate from '../../components/EventDate.jsx'
import Spinner from '../../components/Spinner.jsx'
import useAsync from '../../hooks/useAsync.js'
import { formatLongDate, formatTime } from '../../utils/format.js'
import { SALES_STATUS } from '../../utils/sales.js'

/** Eventos que el SuperAdmin asignó al organizador. La configuración de zonas y precios llega en #15. */
export default function OrganizerHome() {
  const { data, loading, error, reload } = useAsync(() => eventSalesApi.mine())
  return (
    <>
      <header className="page-header">
        <h1>Mis eventos</h1>
        <p>Funciones de RingMatch que te asignaron para vender boletos.</p>
      </header>
      {loading && !data && <Spinner />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && data.length === 0 && (
        <div className="card">
          <EmptyState
            icon="📅"
            title="Todavía no tienes eventos asignados"
            action={
              <Link to="/organizador/taquilleros" className="btn btn-ghost">
                Mientras tanto, da de alta a tus taquilleros
              </Link>
            }
          >
            Cuando el administrador te asigne una función de RingMatch, aparecerá aquí para que configures zonas y
            precios.
          </EmptyState>
        </div>
      )}
      {data && data.length > 0 && (
        <ul className="event-list">
          {data.map((ev) => {
            const st = SALES_STATUS[ev.sales.status]
            return (
              <li key={ev.eventId} className={`card event-row${ev.sales.status === 'CANCELLED' ? ' cancelled' : ''}`}>
                <EventDate value={ev.eventDate} />
                <div className="event-info">
                  <h2>{ev.name}</h2>
                  <p className="muted">
                    {formatLongDate(ev.eventDate)} · {formatTime(ev.eventDate)}
                  </p>
                  <p className="muted small">
                    {ev.sales.venueName} · aforo {ev.sales.venueCapacity.toLocaleString('es-MX')} ·{' '}
                    {ev.bouts} {ev.bouts === 1 ? 'pelea' : 'peleas'}
                  </p>
                  <p className="event-sales">
                    <span className={`badge ${st.className}`}>{st.label}</span>
                    {ev.sales.status === 'CANCELLED' && ' La venta se suspendió porque el evento se canceló en RingMatch.'}
                  </p>
                </div>
                {ev.sales.status !== 'CANCELLED' && (
                  <div className="event-actions">
                    <Link to={`/organizador/eventos/${ev.eventId}`} className={`btn ${ev.sales.status === 'DRAFT' ? 'btn-accent' : 'btn-ghost'}`}>
                      {ev.sales.status === 'DRAFT' ? 'Configurar venta' : 'Administrar'}
                    </Link>
                  </div>
                )}
              </li>
            )
          })}
        </ul>
      )}
    </>
  )
}
