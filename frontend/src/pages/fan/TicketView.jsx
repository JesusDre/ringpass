import { Link, useParams } from 'react-router-dom'
import { ticketApi } from '../../api/purchase.js'
import EmptyState from '../../components/EmptyState.jsx'
import ErrorState from '../../components/ErrorState.jsx'
import QrCode from '../../components/QrCode.jsx'
import Spinner from '../../components/Spinner.jsx'
import useAsync from '../../hooks/useAsync.js'
import { formatDateTime, formatLongDate, formatTime } from '../../utils/format.js'
import { TICKET_STATUS } from '../../utils/sales.js'

/** Boleto a pantalla completa para mostrar en la entrada. Se puede imprimir o guardar como PDF. */
export default function TicketView() {
  const { ticketId } = useParams()
  const { data, loading, error, reload } = useAsync(() => ticketApi.mine())
  if (loading && !data) return <Spinner />
  if (error) return <ErrorState message={error} onRetry={reload} />
  const t = data.find((x) => String(x.id) === ticketId)
  if (!t) {
    return (
      <div className="card">
        <EmptyState icon="🔎" title="Boleto no encontrado" action={<Link to="/mis-boletos" className="btn btn-primary">Mis boletos</Link>} />
      </div>
    )
  }
  const st = TICKET_STATUS[t.status]
  return (
    <div className="ticket-view">
      <p className="breadcrumb no-print"><Link to="/mis-boletos">← Mis boletos</Link></p>
      <article className="ticket-card">
        <header>
          <img src={`${import.meta.env.BASE_URL}favicon.svg`} alt="" width="32" height="32" />
          <span>RingPass</span>
          <span className={`badge ${st.className}`}>{st.label}</span>
        </header>
        <h1>{t.eventName}</h1>
        <p className="ticket-when">{formatLongDate(t.eventDate)} · {formatTime(t.eventDate)}</p>
        <p>{t.venueName}<br /><span className="ticket-muted">{t.venueAddress}</span></p>
        <div className="ticket-qr">
          {t.qr ? <QrCode value={t.qr} size={260} label={`Código QR del boleto ${t.seq} de ${t.ofTotal}`} /> : <p>Este boleto fue cancelado.</p>}
        </div>
        <p className="ticket-zone"><strong>{t.zoneName}</strong> · Boleto {t.seq} de {t.ofTotal}</p>
        {t.status === 'USED' && <p className="ticket-muted">Usado el {formatDateTime(t.usedAt)}</p>}
        <p className="ticket-muted small">Orden #{t.orderId} · Boleto #{t.id}. No compartas este código: el primero que lo escanee entra.</p>
      </article>
      <button type="button" className="btn btn-ghost no-print" onClick={() => window.print()}>Imprimir o guardar como PDF</button>
    </div>
  )
}
