import { useState } from 'react'
import { errorMessage, fieldErrors } from '../api/client.js'
import { orderApi } from '../api/purchase.js'
import useAsync from '../hooks/useAsync.js'
import useOnline from '../hooks/useOnline.js'
import { formatMoney } from '../utils/format.js'
import FormAlert from './FormAlert.jsx'
import Spinner from './Spinner.jsx'

const newKey = () => (crypto.randomUUID ? crypto.randomUUID() : `${Date.now()}-${Math.random()}`)
const groups = (v) => v.replace(/\D/g, '').slice(0, 19).replace(/(\d{4})(?=\d)/g, '$1 ')

/**
 * Pago en la pasarela sandbox (sin cobros reales). La tarjeta no se guarda.
 * onPay(body) recibe { paymentMethod, card?, idempotencyKey } y debe devolver una promesa.
 */
export default function PaymentForm({ amount, onPay, children }) {
  const methods = useAsync(() => orderApi.methods())
  const [method, setMethod] = useState('CARD_SANDBOX')
  const [card, setCard] = useState({ number: '', holder: '', exp: '', cvv: '' })
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [paying, setPaying] = useState(false)
  const online = useOnline()

  const set = (k) => (e) => setCard({ ...card, [k]: k === 'number' ? groups(e.target.value) : e.target.value })

  const submit = async (e) => {
    e.preventDefault()
    setErrors({})
    setFormError('')
    const body = { paymentMethod: method, idempotencyKey: newKey() }
    if (method === 'CARD_SANDBOX') {
      const [mm, yy] = card.exp.split('/').map((s) => s?.trim())
      const errs = {}
      if (card.number.replace(/\D/g, '').length < 13) errs.number = 'Escribe el número completo'
      if (!card.holder.trim()) errs.holder = 'Escribe el nombre del titular'
      if (!/^(0[1-9]|1[0-2])$/.test(mm ?? '') || !/^\d{2}$/.test(yy ?? '')) errs.exp = 'Usa el formato MM/AA'
      if (!/^\d{3,4}$/.test(card.cvv)) errs.cvv = '3 o 4 dígitos'
      if (Object.keys(errs).length) return setErrors(errs)
      body.card = { number: card.number, holder: card.holder, expMonth: mm, expYear: yy, cvv: card.cvv }
    }
    setPaying(true)
    try {
      await onPay(body)
    } catch (err) {
      const f = fieldErrors(err)
      if (Object.keys(f).length) setErrors(Object.fromEntries(Object.entries(f).map(([k, v]) => [k.replace('card.', ''), v])))
      // Errores propios de la pantalla (no del servidor) traen su mensaje listo
      else setFormError(err.isAxiosError || err.response ? errorMessage(err) : err.message)
    } finally {
      setPaying(false)
    }
  }

  if (methods.loading && !methods.data) return <Spinner />
  return (
    <form onSubmit={submit} noValidate>
      <FormAlert>{formError}</FormAlert>
      {children}
      <fieldset className="radio-group">
        <legend>Método de pago</legend>
        {(methods.data ?? []).map((m) => (
          <label key={m.code}>
            <input type="radio" name="metodo" value={m.code} checked={method === m.code} onChange={() => setMethod(m.code)} />
            {m.name}
          </label>
        ))}
      </fieldset>
      {method === 'CARD_SANDBOX' && (
        <>
          <p className="notice small">
            Pago de prueba: no se hacen cargos reales. Usa una tarjeta válida que termine en número <strong>par</strong> para
            aprobar (ej. 4242 4242 4242 4242) o en <strong>impar</strong> para simular un rechazo.
          </p>
          <div className="field">
            <label htmlFor="c-num">Número de tarjeta</label>
            <input id="c-num" inputMode="numeric" autoComplete="cc-number" value={card.number} onChange={set('number')} aria-invalid={errors.number ? 'true' : undefined} />
            {errors.number && <span className="field-error">{errors.number}</span>}
          </div>
          <div className="field">
            <label htmlFor="c-name">Nombre del titular</label>
            <input id="c-name" autoComplete="cc-name" value={card.holder} onChange={set('holder')} aria-invalid={errors.holder ? 'true' : undefined} />
            {errors.holder && <span className="field-error">{errors.holder}</span>}
          </div>
          <div className="form-row">
            <div className="field">
              <label htmlFor="c-exp">Vence (MM/AA)</label>
              <input id="c-exp" inputMode="numeric" autoComplete="cc-exp" placeholder="12/30" maxLength={5} value={card.exp} onChange={set('exp')} aria-invalid={errors.exp ? 'true' : undefined} />
              {errors.exp && <span className="field-error">{errors.exp}</span>}
            </div>
            <div className="field">
              <label htmlFor="c-cvv">CVV</label>
              <input id="c-cvv" inputMode="numeric" autoComplete="cc-csc" maxLength={4} value={card.cvv} onChange={set('cvv')} aria-invalid={errors.cvv ? 'true' : undefined} />
              {errors.cvv && <span className="field-error">{errors.cvv}</span>}
            </div>
          </div>
        </>
      )}
      <button type="submit" className="btn btn-accent btn-block" disabled={paying || !online}>
        {paying ? 'Procesando pago…' : `Pagar ${formatMoney(amount)}`}
      </button>
    </form>
  )
}
