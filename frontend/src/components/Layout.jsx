import { Outlet } from 'react-router-dom'
import Navbar from './Navbar.jsx'
import OfflineBanner from './OfflineBanner.jsx'

export default function Layout() {
  return (
    <div className="app">
      <a href="#contenido" className="skip-link">
        Saltar al contenido
      </a>
      <Navbar />
      <OfflineBanner />
      <main id="contenido" className="app-main" tabIndex={-1}>
        <div className="container">
          <Outlet />
        </div>
      </main>
      <footer className="footer">
        <div className="container">RingPass · Boletos y donaciones para el boxeo amateur</div>
      </footer>
    </div>
  )
}
