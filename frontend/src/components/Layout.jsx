import { Outlet, useLocation } from 'react-router-dom'
import ErrorBoundary from './ErrorBoundary.jsx'
import Navbar from './Navbar.jsx'
import RouteFocus from './RouteFocus.jsx'
import OfflineBanner from './OfflineBanner.jsx'

export default function Layout() {
  const { pathname } = useLocation()
  return (
    <div className="app">
      <a href="#contenido" className="skip-link">
        Saltar al contenido
      </a>
      <Navbar />
      <OfflineBanner />
      <RouteFocus />
      <main id="contenido" className="app-main" tabIndex={-1}>
        <div className="container">
          {/* key: un error en una página no bloquea las demás al navegar */}
          <ErrorBoundary key={pathname}>
            <Outlet />
          </ErrorBoundary>
        </div>
      </main>
      <footer className="footer">
        <div className="container">RingPass · Boletos y donaciones para el boxeo amateur</div>
      </footer>
    </div>
  )
}
