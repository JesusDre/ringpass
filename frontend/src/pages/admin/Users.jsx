import { adminAccountsApi } from '../../api/accounts.js'
import AccountManager from '../../components/AccountManager.jsx'

const config = {
  key: 'usuarios',
  api: adminAccountsApi,
  newLabel: 'Nuevo organizador',
  emptyTitle: 'Aún no hay usuarios',
  emptyText: 'Crea el primer organizador con “Nuevo organizador”.',
  roleFilter: true,
  showRole: true,
  showOrganizer: true,
}

export default function Users() {
  return (
    <>
      <header className="page-header">
        <h1>Usuarios</h1>
        <p>Todas las cuentas. Aquí das de alta a los organizadores y activas o desactivas cualquier cuenta.</p>
      </header>
      <section className="card">
        <AccountManager config={config} />
      </section>
    </>
  )
}
