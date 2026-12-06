import { staffApi } from '../../api/accounts.js'
import AccountManager from '../../components/AccountManager.jsx'

const config = {
  key: 'taquilleros',
  api: staffApi,
  newLabel: 'Nuevo taquillero',
  emptyTitle: 'Aún no tienes taquilleros',
  emptyText: 'Crea cuentas para el personal que validará los boletos en la entrada.',
  roleFilter: false,
  showRole: false,
  showOrganizer: false,
}

/** Taquilleros del organizador. La asignación a cada evento se hace al configurar la venta (#15). */
export default function Staff() {
  return (
    <>
      <header className="page-header">
        <h1>Taquilleros</h1>
        <p>Personal que escanea los boletos en la entrada de tus funciones.</p>
      </header>
      <section className="card">
        <AccountManager config={config} />
      </section>
    </>
  )
}
