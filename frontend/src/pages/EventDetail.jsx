import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { eventsApi } from '../api/events.js'
import EmptyState from '../components/EmptyState.jsx'
import ErrorState from '../components/ErrorState.jsx'
import Spinner from '../components/Spinner.jsx'
import useAsync from '../hooks/useAsync.js'
import { formatDateTime, formatLongDate, formatMoney, formatTime } from '../utils/format.js'

function SalesNotice({ event }) {
  // Hora de referencia tomada una vez al montar (no en cada render).
  const [now] = useState(() => Date.now())
  if (event.salesStatus === 'CANCELLED') {
    return (
      <div className="notice notice-danger" role="alert">
        <strong>Este evento se canceló.</strong> La venta de boletos está suspendida.
      </div>
    )
  }
  if (event.salesStatus === 'PAUSED') {
    return (
      <div className="notice" role="status">
        La venta está pausada por el organizador. Vuelve a intentarlo más tarde.
      </div>
    )
  }
  if (event.salesStatus === 'CLOSED') {
    return (
      <div className="notice" role="status">
        La venta en línea ya cerró.
      </div>
    )
  }
  if (event.salesStart && new Date(event.salesStart).getTime() > now) {
    return (
      <div className="notice" role="status">
        La venta abre el {formatDateTime(event.salesStart)}.
      </div>
    )
  }
  return null
}

function Zones({ event }) {
  if (event.zones.length === 0) {
    return <p className="muted">El organizador aún no publica las zonas y precios.</p>
  }
  return (
    <ul className="zones">
      {event.zones.map((z) => (
        <li key={z.id} className={`zone${z.soldOut ? ' sold-out' : ''}`}>
          <div>
            <h3>{z.name}</h3>
            {z.description && <p className="muted small">{z.description}</p>}
          </div>
          <div className="zone-price">
            <strong>{formatMoney(z.price)}</strong>
            {z.soldOut ? (
              <span className="badge badge-danger">Agotado</span>
            ) : z.lowStock ? (
              <span className="badge badge-warn">Quedan {z.available}</span>
            ) : (
              <span className="muted small">Disponible</span>
            )}
          </div>
        </li>
      ))}
    </ul>
  )
}

function Corner({ fighter, side }) {
  return (
    <div className={`corner corner-${side}`}>
      <span className="corner-label">{side === 'red' ? 'Esquina roja' : 'Esquina azul'}</span>
      <strong>{fighter.name}</strong>
      {fighter.gym && <span className="muted small">{fighter.gym}</span>}
    </div>
  )
}

function FightCard({ card }) {
  if (card.length === 0) return <p className="muted">La cartelera se anunciará pronto.</p>
  return (
    <ol className="fight-card">
      {card.map((b) => (
        <li key={b.id} className="bout">
          <Corner fighter={b.red} side="red" />
          <div className="bout-vs" aria-hidden="true">
            VS
          </div>
          <Corner fighter={b.blue} side="blue" />
          <p className="bout-meta muted small">
            Pelea {b.order}
            {b.category && ` · ${b.category}`} · {b.rounds} {b.rounds === 1 ? 'round' : 'rounds'}
          </p>
        </li>
      ))}
    </ol>
  )
}

export default function EventDetail() {
  const { eventId } = useParams()
  const { data: event, loading, error, reload } = useAsync(() => eventsApi.detail(eventId), eventId)

  if (loading && !event) return <Spinner />
  if (error) {
    return error.includes('no encontrado') ? (
      <div className="card">
        <EmptyState
          icon="🔎"
          title="Evento no encontrado"
          action={
            <Link to="/eventos" className="btn btn-primary">
              Ver eventos
            </Link>
          }
        >
          Puede que todavía no esté a la venta o que el enlace sea incorrecto.
        </EmptyState>
      </div>
    ) : (
      <ErrorState message={error} onRetry={reload} />
    )
  }

  return (
    <article className="event-detail">
      <p className="breadcrumb">
        <Link to="/eventos">← Todos los eventos</Link>
      </p>
      <header className="event-hero">
        <h1>{event.name}</h1>
        <p className="event-hero-when">
          {formatLongDate(event.eventDate)} · {formatTime(event.eventDate)}
        </p>
        <p className="event-hero-where">
          {event.venue.name} · {event.venue.address}, {event.venue.city}, {event.venue.state}
        </p>
      </header>

      <SalesNotice event={event} />

      <div className="event-detail-grid">
        <section className="card" aria-labelledby="zonas-title">
          <h2 id="zonas-title">Boletos</h2>
          <Zones event={event} />
          <p className="muted small">Máximo {event.maxPerOrder} boletos por compra. Se agrega un cargo por servicio.</p>
        </section>
        <section className="card" aria-labelledby="cartelera-title">
          <h2 id="cartelera-title">Cartelera</h2>
          <FightCard card={event.card} />
        </section>
      </div>

      {event.description && (
        <section className="card" aria-labelledby="acerca-title">
          <h2 id="acerca-title">Acerca del evento</h2>
          <p className="pre-line">{event.description}</p>
        </section>
      )}
    </article>
  )
}
