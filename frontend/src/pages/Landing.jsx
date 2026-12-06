import { Link } from 'react-router-dom'
import { eventsApi } from '../api/events.js'
import PublicEventCard from '../components/PublicEventCard.jsx'
import useAsync from '../hooks/useAsync.js'

const FEATURES = [
  {
    icon: '🎟️',
    title: 'Compra en 3 pasos',
    text: 'Elige zona y cantidad, paga y recibe tus boletos con QR al instante.',
  },
  {
    icon: '🥊',
    title: 'Apoya a tu peleador',
    text: 'Dona directo a quien pelea en la cartelera y ve cuánto lleva recaudado.',
  },
  {
    icon: '✅',
    title: 'Acceso sin filas',
    text: 'En la puerta escanean tu QR. Cada boleto es único y solo sirve una vez.',
  },
]

function Upcoming() {
  const { data } = useAsync(() => eventsApi.list({ size: 3 }))
  if (!data || data.content.length === 0) return null
  return (
    <section aria-labelledby="proximas-title" className="upcoming">
      <div className="section-head">
        <h2 id="proximas-title">Próximas funciones</h2>
        <Link to="/eventos">Ver todas →</Link>
      </div>
      <ul className="public-events">
        {data.content.map((ev) => (
          <PublicEventCard key={ev.eventId} event={ev} />
        ))}
      </ul>
    </section>
  )
}

export default function Landing() {
  return (
    <>
      <section className="hero" aria-labelledby="hero-title">
        <h1 id="hero-title">
          Vive el boxeo amateur <span>desde la primera fila</span>
        </h1>
        <p>
          Boletos para las funciones publicadas en RingMatch y donaciones para los peleadores que
          suben al ring.
        </p>
        <div className="hero-actions">
          <Link to="/eventos" className="btn btn-accent">
            Ver eventos
          </Link>
        </div>
      </section>

      <Upcoming />

      <section aria-label="Qué puedes hacer" className="grid-3">
        {FEATURES.map((f) => (
          <article key={f.title} className="card feature">
            <div className="feature-icon" aria-hidden="true">{f.icon}</div>
            <h3>{f.title}</h3>
            <p>{f.text}</p>
          </article>
        ))}
      </section>
    </>
  )
}
