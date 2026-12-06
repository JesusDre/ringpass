import { Link } from 'react-router-dom'
import { donationApi } from '../../api/donations.js'
import EmptyState from '../../components/EmptyState.jsx'
import ErrorState from '../../components/ErrorState.jsx'
import Spinner from '../../components/Spinner.jsx'
import useAsync from '../../hooks/useAsync.js'
import { formatDateTime, formatMoney } from '../../utils/format.js'

export default function MyDonations() {
  const { data, loading, error, reload } = useAsync(() => donationApi.mine())
  const total = (data ?? []).reduce((s, d) => s + Number(d.amount), 0)
  return (
    <>
      <header className="page-header">
        <h1>Mis donaciones</h1>
        <p>{data && data.length > 0 ? `Has donado ${formatMoney(total)} en total. ¡Gracias!` : 'Apoya a los peleadores desde la cartelera de cada evento.'}</p>
      </header>
      {loading && !data && <Spinner />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && data.length === 0 && (
        <div className="card">
          <EmptyState icon="🥊" title="Aún no has donado" action={<Link to="/eventos" className="btn btn-primary">Ver eventos</Link>}>
            En la cartelera de cada evento puedes apoyar a quien pelea.
          </EmptyState>
        </div>
      )}
      {data && data.length > 0 && (
        <div className="card table-wrap">
          <table className="table">
            <thead><tr><th scope="col">Fecha</th><th scope="col">Peleador</th><th scope="col" className="num">Monto</th><th scope="col" className="hide-md">Mensaje</th><th scope="col" className="hide-md">Pago</th></tr></thead>
            <tbody>
              {data.map((d) => (
                <tr key={d.id}>
                  <td data-label="Fecha">{formatDateTime(d.createdAt)}</td>
                  <td data-label="Peleador"><Link to={`/eventos/${d.eventId}`}>{d.boxerName}</Link>{d.anonymous && <span className="badge inline-badge">Anónima</span>}</td>
                  <td data-label="Monto" className="num">{formatMoney(d.amount)}</td>
                  <td data-label="Mensaje" className="hide-md">{d.message ?? '—'}</td>
                  <td data-label="Pago" className="hide-md">{d.paymentMethod}{d.cardLast4 ? ` •••• ${d.cardLast4}` : ''}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  )
}
