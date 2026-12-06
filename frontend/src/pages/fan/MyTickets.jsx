import { Link } from 'react-router-dom'
import { orderApi, ticketApi } from '../../api/purchase.js'
import EmptyState from '../../components/EmptyState.jsx'
import ErrorState from '../../components/ErrorState.jsx'
import QrCode from '../../components/QrCode.jsx'
import Spinner from '../../components/Spinner.jsx'
import useAsync from '../../hooks/useAsync.js'
import { formatDateTime, formatLongDate, formatMoney, formatTime } from '../../utils/format.js'
import { TICKET_STATUS } from '../../utils/sales.js'

/** Compras del aficionado con sus boletos y su código QR. */
export default function MyTickets() {
  const { data, loading, error, reload } = useAsync(() => Promise.all([orderApi.mine(), ticketApi.mine()]))
  const [orders, tickets] = data ?? [[], []]

  return (
    <>
      <header className="page-header">
        <h1>Mis boletos</h1>
        <p>Muestra el código QR en la entrada. Cada boleto sirve una sola vez.</p>
      </header>
      {loading && !data && <Spinner />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && orders.length === 0 && (
        <div className="card">
          <EmptyState icon="🎟️" title="Aún no tienes boletos" action={<Link to="/eventos" className="btn btn-primary">Ver eventos</Link>}>
            Cuando compres boletos para una función, aparecerán aquí con su código QR.
          </EmptyState>
        </div>
      )}
      <ul className="event-list">
        {orders.map((o) => (
          <li key={o.id} className={`card order${o.status === 'REFUNDED' ? ' cancelled' : ''}`}>
            <div className="order-head">
              <div>
                <h2>{o.eventName}</h2>
                <p className="muted">{formatLongDate(o.eventDate)} · {formatTime(o.eventDate)} · {o.venueName}</p>
              </div>
              {o.status === 'REFUNDED' && <span className="badge badge-danger">Reembolsada</span>}
            </div>
            <ul className="ticket-grid">
              {tickets.filter((t) => t.orderId === o.id).map((t) => {
                const st = TICKET_STATUS[t.status]
                return (
                  <li key={t.id}>
                    <Link to={`/mis-boletos/${t.id}`} className={`ticket-mini${t.status !== 'VALID' ? ' off' : ''}`}
                      aria-label={`Abrir boleto ${t.seq} de ${t.ofTotal}, ${t.zoneName}, ${st.label}`}>
                      {t.qr ? <QrCode value={t.qr} size={96} label="" /> : <div className="qr-placeholder" style={{ width: 96, height: 96 }} />}
                      <span>{t.zoneName} · {t.seq}/{t.ofTotal}</span>
                      <span className={`badge ${st.className}`}>{st.label}</span>
                    </Link>
                  </li>
                )
              })}
            </ul>
            <p className="muted small">
              Orden #{o.id} · {formatDateTime(o.createdAt)} · {o.quantity} × {o.zoneName} · {formatMoney(o.total)} · {o.paymentMethod}
              {o.cardLast4 ? ` •••• ${o.cardLast4}` : ''}
            </p>
          </li>
        ))}
      </ul>
    </>
  )
}
