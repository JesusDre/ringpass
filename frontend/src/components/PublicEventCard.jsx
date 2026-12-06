import { Link } from 'react-router-dom'
import { formatLongDate, formatMoney, formatTime } from '../utils/format.js'
import EventDate from './EventDate.jsx'

/** Tarjeta de evento del catálogo público. Toda la tarjeta es un enlace al detalle. */
export default function PublicEventCard({ event }) {
  const soldOut = event.salesStatus === 'ON_SALE' && event.minPrice != null && event.available === 0
  let badge = null
  if (event.salesStatus === 'PAUSED') badge = <span className="badge">Venta pausada</span>
  else if (soldOut) badge = <span className="badge badge-danger">Agotado</span>

  return (
    <li>
      <Link to={`/eventos/${event.eventId}`} className="card card-link public-event">
        <EventDate value={event.eventDate} />
        <div className="public-event-info">
          <h3>{event.name}</h3>
          <p className="muted">
            {formatLongDate(event.eventDate)} · {formatTime(event.eventDate)}
          </p>
          <p className="muted small">
            {event.venueName} · {event.city}, {event.state}
          </p>
          <p className="public-event-foot">
            {event.minPrice != null ? (
              <span>
                Desde <strong>{formatMoney(event.minPrice)}</strong>
              </span>
            ) : (
              <span className="muted">Precios por anunciar</span>
            )}
            {event.bouts > 0 && (
              <span className="muted small">
                {event.bouts} {event.bouts === 1 ? 'pelea' : 'peleas'}
              </span>
            )}
            {badge}
          </p>
        </div>
      </Link>
    </li>
  )
}
