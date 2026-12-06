import { useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { errorMessage } from '../api/client.js'
import { purchaseApi } from '../api/purchase.js'
import { useAuth } from '../auth/authContext.js'
import { formatMoney } from '../utils/format.js'
import useOnline from '../hooks/useOnline.js'
import { useToast } from './toastContext.js'

/** Zonas con selector de cantidad y botón de compra (aparta los lugares 10 minutos). */
export default function ZonePicker({ event, canBuy }) {
  const { status, user } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const toast = useToast()
  const [qty, setQty] = useState({})
  const [busy, setBusy] = useState(null)
  const online = useOnline()
  const isFan = status === 'authenticated' && user.role === 'FAN'

  const buy = async (zone) => {
    if (status !== 'authenticated') {
      navigate('/login', { state: { from: location.pathname } })
      return
    }
    setBusy(zone.id)
    try {
      const hold = await purchaseApi.hold(zone.id, Number(qty[zone.id] ?? 1))
      navigate(`/compra/${hold.id}`)
    } catch (e) {
      toast.error(errorMessage(e))
    } finally {
      setBusy(null)
    }
  }

  return (
    <ul className="zones">
      {event.zones.map((z) => {
        const max = Math.min(event.maxPerOrder, z.available)
        return (
          <li key={z.id} className={`zone${z.soldOut ? ' sold-out' : ''}`}>
            <div>
              <h3>{z.name}</h3>
              {z.description && <p className="muted small">{z.description}</p>}
              <p className="zone-price-inline">
                <strong>{formatMoney(z.price)}</strong>{' '}
                {z.soldOut ? (
                  <span className="badge badge-danger">Agotado</span>
                ) : z.lowStock ? (
                  <span className="badge badge-warn">Quedan {z.available}</span>
                ) : null}
              </p>
            </div>
            {canBuy && !z.soldOut && (status !== 'authenticated' || isFan) && (
              <div className="zone-buy">
                <label className="sr-only" htmlFor={`qty-${z.id}`}>Boletos de {z.name}</label>
                <select id={`qty-${z.id}`} value={qty[z.id] ?? 1} onChange={(e) => setQty({ ...qty, [z.id]: e.target.value })}>
                  {Array.from({ length: max }, (_, i) => i + 1).map((n) => (
                    <option key={n} value={n}>{n} {n === 1 ? 'boleto' : 'boletos'}</option>
                  ))}
                </select>
                <button type="button" className="btn btn-accent" disabled={busy !== null || !online} onClick={() => buy(z)}>
                  {busy === z.id ? 'Apartando…' : 'Comprar'}
                </button>
              </div>
            )}
          </li>
        )
      })}
    </ul>
  )
}
