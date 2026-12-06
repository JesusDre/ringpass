import { Link } from 'react-router-dom'
import { errorMessage } from '../../api/client.js'
import { reportApi } from '../../api/reports.js'
import { useToast } from '../../components/toastContext.js'
import useAsync from '../../hooks/useAsync.js'
import { formatDateTime, formatMoney } from '../../utils/format.js'
import { SALES_STATUS } from '../../utils/sales.js'

const SECTIONS = [
  {
    to: '/admin/catalogos?tab=recintos',
    icon: '🏟️',
    title: 'Recintos',
    text: 'Lugares donde se realizan las funciones y su aforo.',
  },
  {
    to: '/admin/catalogos?tab=zonas',
    icon: '🎫',
    title: 'Tipos de zona',
    text: 'Ring side, Preferente, General y el orden en que se muestran.',
  },
  {
    to: '/admin/catalogos?tab=pagos',
    icon: '💳',
    title: 'Métodos de pago',
    text: 'Formas de pago habilitadas para boletos y donaciones.',
  },
]

function DashboardStats() {
  const toast = useToast()
  const { data: d } = useAsync(() => reportApi.dashboard())
  if (!d) return null
  return (
    <section aria-labelledby="tablero-h" className="stack dashboard">
      <h2 id="tablero-h" className="sr-only">Tablero</h2>
      <div className="stats">
        <div className="stat"><span className="stat-value">{d.ticketsSold}</span><span className="stat-label">boletos vendidos</span></div>
        <div className="stat"><span className="stat-value">{formatMoney(d.revenue)}</span><span className="stat-label">ventas de boletos</span></div>
        <div className="stat"><span className="stat-value">{formatMoney(d.serviceFees)}</span><span className="stat-label">cargos por servicio</span></div>
        <div className="stat"><span className="stat-value">{formatMoney(d.donationsGross)}</span><span className="stat-label">donaciones</span></div>
        <div className="stat"><span className="stat-value">{formatMoney(d.pendingPayouts)}</span><span className="stat-label">por liquidar a peleadores</span></div>
        <div className="stat"><span className="stat-value">{d.eventsOnSale}</span><span className="stat-label">eventos a la venta</span></div>
      </div>
      {d.events.length > 0 && (
        <div className="card">
          <div className="section-head">
            <h3>Ventas por evento</h3>
            <button type="button" className="btn btn-ghost btn-sm" onClick={() => reportApi.dashboardCsv().catch((e) => toast.error(errorMessage(e)))}>Descargar CSV</button>
          </div>
          <div className="table-wrap">
            <table className="table">
              <thead><tr><th scope="col">Evento</th><th scope="col" className="hide-md">Organizador</th><th scope="col">Estado</th><th scope="col" className="num">Boletos</th><th scope="col" className="num">Ventas</th><th scope="col" className="num">Donaciones</th></tr></thead>
              <tbody>
                {d.events.map((e) => (
                  <tr key={e.eventId}>
                    <td data-label="Evento">{e.eventName}<div className="muted small">{formatDateTime(e.eventDate)}</div></td>
                    <td data-label="Organizador" className="hide-md">{e.organizer}</td>
                    <td data-label="Estado"><span className={`badge ${SALES_STATUS[e.salesStatus].className}`}>{SALES_STATUS[e.salesStatus].label}</span></td>
                    <td data-label="Boletos" className="num">{e.ticketsSold}</td>
                    <td data-label="Ventas" className="num">{formatMoney(e.revenue)}</td>
                    <td data-label="Donaciones" className="num">{formatMoney(e.donations)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </section>
  )
}

/** Panel del SuperAdmin: tablero de ventas y donaciones, y accesos a cada sección. */
export default function AdminHome() {
  return (
    <>
      <header className="page-header">
        <h1>Panel de administración</h1>
        <p>Ventas, donaciones, catálogos y usuarios.</p>
      </header>
      <DashboardStats />
      <h2 className="section-title">Eventos</h2>
      <div className="grid-3">
        <Link to="/admin/funciones" className="card card-link feature">
          <div className="feature-icon" aria-hidden="true">🥊</div>
          <h3>Funciones de RingMatch</h3>
          <p>Habilita la venta de boletos y asigna organizador y recinto.</p>
        </Link>
      </div>
      <h2 className="section-title">Catálogos</h2>
      <div className="grid-3">
        {SECTIONS.map((s) => (
          <Link key={s.to} to={s.to} className="card card-link feature">
            <div className="feature-icon" aria-hidden="true">{s.icon}</div>
            <h3>{s.title}</h3>
            <p>{s.text}</p>
          </Link>
        ))}
      </div>
      <h2 className="section-title">Personas y dinero</h2>
      <div className="grid-3">
        <Link to="/admin/usuarios" className="card card-link feature">
          <div className="feature-icon" aria-hidden="true">👥</div>
          <h3>Usuarios</h3>
          <p>Alta de organizadores y activación de cuentas.</p>
        </Link>
        <Link to="/admin/donaciones" className="card card-link feature">
          <div className="feature-icon" aria-hidden="true">💰</div>
          <h3>Donaciones</h3>
          <p>Saldos por peleador y liquidaciones.</p>
        </Link>
      </div>
      <h2 className="section-title">Cobros</h2>
      <div className="grid-3">
        <Link to="/admin/cargos" className="card card-link feature">
          <div className="feature-icon" aria-hidden="true">％</div>
          <h3>Cargos y comisiones</h3>
          <p>Cargo por servicio de los boletos y comisión sobre donaciones.</p>
        </Link>
      </div>
    </>
  )
}
