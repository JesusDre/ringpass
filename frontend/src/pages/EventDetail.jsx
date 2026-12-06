import { useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import { donationApi } from '../api/donations.js'
import { useAuth } from '../auth/authContext.js'
import useOnline from '../hooks/useOnline.js'
import DonateDialog from '../components/DonateDialog.jsx'
import { eventsApi } from '../api/events.js'
import EmptyState from '../components/EmptyState.jsx'
import ErrorState from '../components/ErrorState.jsx'
import Spinner from '../components/Spinner.jsx'
import ZonePicker from '../components/ZonePicker.jsx'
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

function Zones({ event, canBuy }) {
  if (event.zones.length === 0) {
    return <p className="muted">El organizador aún no publica las zonas y precios.</p>
  }
  return <ZonePicker event={event} canBuy={canBuy} />
}

function Corner({ fighter, side, total, onSupport }) {
  return (
    <div className={`corner corner-${side}`}>
      <span className="corner-label">{side === 'red' ? 'Esquina roja' : 'Esquina azul'}</span>
      <strong>{fighter.name}</strong>
      {fighter.gym && <span className="muted small">{fighter.gym}</span>}
      {total && <span className="small donated">{formatMoney(total.total)} de {total.donors} {total.donors === 1 ? 'persona' : 'personas'}</span>}
      {onSupport && (
        <button type="button" className="btn-link support" onClick={() => onSupport(fighter)}>
          Apoyar<span className="sr-only"> a {fighter.name}</span>
        </button>
      )}
    </div>
  )
}

function FightCard({ card, totals, onSupport }) {
  if (card.length === 0) return <p className="muted">La cartelera se anunciará pronto.</p>
  return (
    <ol className="fight-card">
      {card.map((b) => (
        <li key={b.id} className="bout">
          <Corner fighter={b.red} side="red" total={totals[b.red.id]} onSupport={onSupport} />
          <div className="bout-vs" aria-hidden="true">VS</div>
          <Corner fighter={b.blue} side="blue" total={totals[b.blue.id]} onSupport={onSupport} />
          <p className="bout-meta muted small">
            Pelea {b.order}
            {b.category && ` · ${b.category}`} · {b.rounds} {b.rounds === 1 ? 'round' : 'rounds'}
          </p>
        </li>
      ))}
    </ol>
  )
}

function Messages({ messages }) {
  if (!messages.length) return null
  return (
    <section className="card" aria-labelledby="apoyos-h">
      <h2 id="apoyos-h">Mensajes de apoyo</h2>
      <ul className="messages">
        {messages.map((m, i) => (
          <li key={i}>
            <p>“{m.message}”</p>
            <span className="muted small">{m.donor} para {m.boxerName} · {formatMoney(m.amount)}</span>
          </li>
        ))}
      </ul>
    </section>
  )
}

export default function EventDetail() {
  const { eventId } = useParams()
  const [now] = useState(() => Date.now())
  const { data: event, loading, error, reload } = useAsync(() => eventsApi.detail(eventId), eventId)
  const donations = useAsync(() => donationApi.forEvent(eventId), eventId)
  const { status, user } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [supporting, setSupporting] = useState(null)
  const online = useOnline()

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

  const opensLater = event.salesStart && new Date(event.salesStart).getTime() > now
  const canBuy = event.salesStatus === 'ON_SALE' && !opensLater
  const canDonate = online && event.salesStatus !== 'CANCELLED' && (status !== 'authenticated' || user.role === 'FAN')
  const totals = Object.fromEntries((donations.data?.fighters ?? []).map((f) => [f.boxerId, f]))
  const onSupport = canDonate
    ? (fighter) => (status === 'authenticated' ? setSupporting(fighter) : navigate('/login', { state: { from: location.pathname } }))
    : null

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
          <Zones event={event} canBuy={canBuy} />
          <p className="muted small">Máximo {event.maxPerOrder} boletos por compra. Se agrega un cargo por servicio.</p>
        </section>
        <section className="card" aria-labelledby="cartelera-title">
          <h2 id="cartelera-title">Cartelera</h2>
          <FightCard card={event.card} totals={totals} onSupport={onSupport} />
          {(donations.data?.fighters ?? []).filter((f) => !f.onCard).length > 0 && (
            <div className="withdrawn">
              <h3>Ya no pelean en esta función</h3>
              <p className="muted small">Sus donaciones se conservan a su nombre.</p>
              <ul>
                {donations.data.fighters.filter((f) => !f.onCard).map((f) => (
                  <li key={f.boxerId}>{f.boxerName} · {formatMoney(f.total)} de {f.donors} {f.donors === 1 ? 'persona' : 'personas'}</li>
                ))}
              </ul>
            </div>
          )}
        </section>
      </div>

      <Messages messages={donations.data?.messages ?? []} />

      {supporting && (
        <DonateDialog
          eventId={event.eventId}
          fighter={supporting}
          onClose={() => setSupporting(null)}
          onDonated={() => {
            setSupporting(null)
            donations.reload()
          }}
        />
      )}

      {event.description && (
        <section className="card" aria-labelledby="acerca-title">
          <h2 id="acerca-title">Acerca del evento</h2>
          <p className="pre-line">{event.description}</p>
        </section>
      )}
    </article>
  )
}
