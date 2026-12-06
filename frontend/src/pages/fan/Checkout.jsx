import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { errorMessage } from '../../api/client.js'
import { orderApi, purchaseApi } from '../../api/purchase.js'
import EmptyState from '../../components/EmptyState.jsx'
import ErrorState from '../../components/ErrorState.jsx'
import Spinner from '../../components/Spinner.jsx'
import { useToast } from '../../components/toastContext.js'
import useAsync from '../../hooks/useAsync.js'
import useCountdown from '../../hooks/useCountdown.js'
import { formatLongDate, formatMoney, formatTime } from '../../utils/format.js'

const mmss = (s) => `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`

/** Resumen del apartado con su cuenta regresiva. El pago se agrega aquí mismo (PaymentForm). */
export default function Checkout({ PaymentForm }) {
  const { holdId } = useParams()
  const navigate = useNavigate()
  const toast = useToast()
  const { data: hold, loading, error, reload } = useAsync(() => purchaseApi.getHold(holdId), holdId)
  const left = useCountdown(hold?.secondsLeft ?? 0, hold?.id)
  const [releasing, setReleasing] = useState(false)

  if (loading && !hold) return <Spinner />
  if (error) return <ErrorState message={error} onRetry={reload} />

  const expired = hold.status !== 'ACTIVE' || left <= 0
  const release = async () => {
    setReleasing(true)
    try {
      await purchaseApi.releaseHold(hold.id)
      toast.info('Liberamos tus lugares.')
      navigate(`/eventos/${hold.eventId}`)
    } catch (e) {
      toast.error(errorMessage(e))
      setReleasing(false)
    }
  }

  if (hold.status === 'CONVERTED') {
    return (
      <div className="card">
        <EmptyState icon="✅" title="Esta compra ya se pagó" action={<Link to="/mis-boletos" className="btn btn-primary">Ver mis boletos</Link>} />
      </div>
    )
  }

  return (
    <div className="checkout">
      <p className="breadcrumb"><Link to={`/eventos/${hold.eventId}`}>← Volver al evento</Link></p>
      <h1>Tu compra</h1>
      <div className={`timer${expired ? ' expired' : left < 60 ? ' warn' : ''}`} role="timer" aria-live="off">
        {expired ? (
          <>Tu apartado venció y los lugares se liberaron.</>
        ) : (
          <>Te guardamos los lugares por <strong>{mmss(left)}</strong></>
        )}
      </div>
      <div className="checkout-grid">
        <section className="card" aria-labelledby="resumen-h">
          <h2 id="resumen-h">Resumen</h2>
          <p><strong>{hold.eventName}</strong><br /><span className="muted">{formatLongDate(hold.eventDate)} · {formatTime(hold.eventDate)} · {hold.venueName}</span></p>
          <dl className="summary">
            <dt>{hold.quantity} × {hold.zoneName} ({formatMoney(hold.unitPrice)})</dt><dd>{formatMoney(hold.subtotal)}</dd>
            <dt>Cargo por servicio</dt><dd>{formatMoney(hold.serviceFee)}</dd>
            <dt className="total">Total</dt><dd className="total">{formatMoney(hold.total)}</dd>
          </dl>
          {!expired && (
            <button type="button" className="btn-link danger" onClick={release} disabled={releasing}>Cancelar y liberar lugares</button>
          )}
        </section>
        <section className="card" aria-labelledby="pago-h">
          <h2 id="pago-h">Pago</h2>
          {expired ? (
            <Link to={`/eventos/${hold.eventId}`} className="btn btn-primary">Volver a elegir</Link>
          ) : PaymentForm ? (
            <PaymentForm
              amount={hold.total}
              onPay={async (body) => {
                const order = await orderApi.pay(hold.id, body)
                toast.success(`¡Listo! Compraste ${order.quantity} ${order.quantity === 1 ? 'boleto' : 'boletos'}.`)
                navigate('/mis-boletos', { replace: true })
              }}
            />
          ) : (
            <p className="muted">El pago en línea estará disponible muy pronto.</p>
          )}
        </section>
      </div>
    </div>
  )
}
