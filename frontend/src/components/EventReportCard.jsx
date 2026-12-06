import { reportApi } from '../api/reports.js'
import useAsync from '../hooks/useAsync.js'
import { formatMoney } from '../utils/format.js'
import { errorMessage } from '../api/client.js'
import { useToast } from './toastContext.js'

/** Reporte del evento para su organizador: ventas por zona, accesos y donaciones. */
export default function EventReportCard({ eventId }) {
  const toast = useToast()
  const { data: r } = useAsync(() => reportApi.event(eventId), eventId)
  if (!r) return null
  const capacity = r.zones.reduce((s, z) => s + z.capacity, 0)
  return (
    <section className="card" aria-labelledby="reporte-h">
      <div className="section-head">
        <h2 id="reporte-h">Reporte</h2>
        <button type="button" className="btn btn-ghost btn-sm" onClick={() => reportApi.eventCsv(eventId).catch((e) => toast.error(errorMessage(e)))}>
          Descargar CSV
        </button>
      </div>
      <div className="stats">
        <div className="stat"><span className="stat-value">{r.ticketsSold}</span><span className="stat-label">boletos vendidos de {capacity}</span></div>
        <div className="stat"><span className="stat-value">{formatMoney(r.revenue)}</span><span className="stat-label">ingresos por boletos</span></div>
        <div className="stat"><span className="stat-value">{r.accesses}</span><span className="stat-label">accesos registrados</span></div>
        <div className="stat"><span className="stat-value">{formatMoney(r.donationsTotal)}</span><span className="stat-label">donado a peleadores</span></div>
      </div>
      {r.zones.length > 0 && (
        <div className="table-wrap">
          <table className="table">
            <thead><tr><th scope="col">Zona</th><th scope="col" className="num">Vendidos</th><th scope="col" className="num">Disponibles</th><th scope="col" className="num">Ingresos</th></tr></thead>
            <tbody>
              {r.zones.map((z) => (
                <tr key={z.zone}>
                  <td data-label="Zona">
                    {z.zone}
                    <div className="bar" aria-hidden="true"><span style={{ width: `${Math.min(100, (z.sold / z.capacity) * 100)}%` }} /></div>
                  </td>
                  <td data-label="Vendidos" className="num">{z.sold} / {z.capacity}</td>
                  <td data-label="Disponibles" className="num">{z.available}</td>
                  <td data-label="Ingresos" className="num">{formatMoney(z.revenue)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {r.donations.length > 0 && (
        <>
          <h3 className="section-title">Donaciones por peleador</h3>
          <ul className="plain-list">
            {r.donations.map((d) => <li key={d.boxerName}>{d.boxerName}: {formatMoney(d.total)} ({d.donations})</li>)}
          </ul>
        </>
      )}
      {r.refundedOrders > 0 && <p className="muted small">{r.refundedOrders} órdenes reembolsadas por cancelación.</p>}
    </section>
  )
}
