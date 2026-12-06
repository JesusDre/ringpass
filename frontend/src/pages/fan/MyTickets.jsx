import { Link } from 'react-router-dom'
import { orderApi } from '../../api/purchase.js'
import EmptyState from '../../components/EmptyState.jsx'
import ErrorState from '../../components/ErrorState.jsx'
import Spinner from '../../components/Spinner.jsx'
import useAsync from '../../hooks/useAsync.js'
import { formatDateTime, formatLongDate, formatMoney, formatTime } from '../../utils/format.js'

/** Compras del aficionado. Los boletos con QR se muestran en cada orden (#18). */
export default function MyTickets() {
  const { data, loading, error, reload } = useAsync(() => orderApi.mine())
  return (
    <>
      <header className="page-header">
        <h1>Mis boletos</h1>
        <p>Tus compras y sus boletos.</p>
      </header>
      {loading && !data && <Spinner />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && data.length === 0 && (
        <div className="card">
          <EmptyState icon="🎟️" title="Aún no tienes boletos" action={<Link to="/eventos" className="btn btn-primary">Ver eventos</Link>}>
            Cuando compres boletos para una función, aparecerán aquí con su código QR.
          </EmptyState>
        </div>
      )}
      {data && data.length > 0 && (
        <ul className="event-list">
          {data.map((o) => (
            <li key={o.id} className={`card order${o.status === 'REFUNDED' ? ' cancelled' : ''}`}>
              <div className="order-head">
                <div>
                  <h2>{o.eventName}</h2>
                  <p className="muted">{formatLongDate(o.eventDate)} · {formatTime(o.eventDate)} · {o.venueName}</p>
                  <p className="small">{o.quantity} × {o.zoneName} · Total {formatMoney(o.total)}</p>
                </div>
                {o.status === 'REFUNDED' && <span className="badge badge-danger">Reembolsada</span>}
              </div>
              <p className="muted small">Orden #{o.id} · {formatDateTime(o.createdAt)} · {o.paymentMethod}{o.cardLast4 ? ` •••• ${o.cardLast4}` : ''}</p>
            </li>
          ))}
        </ul>
      )}
    </>
  )
}
