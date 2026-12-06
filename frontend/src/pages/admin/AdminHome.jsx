import { Link } from 'react-router-dom'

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

/** Panel del SuperAdmin. Los indicadores de ventas y donaciones llegan en el issue #23. */
export default function AdminHome() {
  return (
    <>
      <header className="page-header">
        <h1>Panel de administración</h1>
        <p>Catálogos, usuarios, eventos y donaciones.</p>
      </header>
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
      <h2 className="section-title">Personas</h2>
      <div className="grid-3">
        <Link to="/admin/usuarios" className="card card-link feature">
          <div className="feature-icon" aria-hidden="true">👥</div>
          <h3>Usuarios</h3>
          <p>Alta de organizadores y activación de cuentas.</p>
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
