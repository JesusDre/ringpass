import { Link, NavLink } from 'react-router-dom'

export default function Navbar() {
  return (
    <header className="navbar">
      <nav className="container navbar-inner" aria-label="Principal">
        <Link to="/" className="brand" aria-label="RingPass, inicio">
          <img src="/favicon.svg" alt="" />
          <span className="brand-text">
            Ring<span>Pass</span>
          </span>
        </Link>
        <ul className="nav-links">
          <li>
            <NavLink to="/" end>
              Inicio
            </NavLink>
          </li>
          <li>
            <NavLink to="/eventos">Eventos</NavLink>
          </li>
        </ul>
      </nav>
    </header>
  )
}
