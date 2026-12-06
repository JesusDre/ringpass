import { useState } from 'react'
import { donationApi } from '../api/donations.js'
import { formatMoney } from '../utils/format.js'
import Modal from './Modal.jsx'
import PaymentForm from './PaymentForm.jsx'
import { useToast } from './toastContext.js'

const PRESETS = [50, 100, 200, 500]

/** Donar a un peleador: monto sugerido o libre ($20 a $10,000), mensaje y opción anónima. */
export default function DonateDialog({ eventId, fighter, onClose, onDonated }) {
  const toast = useToast()
  const [preset, setPreset] = useState(100)
  const [custom, setCustom] = useState('')
  const [message, setMessage] = useState('')
  const [anonymous, setAnonymous] = useState(false)
  const amount = preset === 'otro' ? Number(custom) : preset
  const amountError =
    preset === 'otro' && (!(amount >= 20) || amount > 10000 || !/^\d+(\.\d{1,2})?$/.test(custom))
      ? 'Escribe un monto de $20 a $10,000'
      : null

  const pay = async (body) => {
    if (amountError) throw new Error(amountError)
    await donationApi.donate({ ...body, eventId, boxerId: fighter.id, amount: String(amount), message: message.trim() || null, anonymous })
    toast.success(`¡Gracias! Donaste ${formatMoney(amount)} a ${fighter.name}.`)
    onDonated()
  }

  return (
    <Modal open title={`Apoya a ${fighter.name}`} onClose={onClose}>
      <PaymentForm amount={amountError ? 0 : amount} onPay={pay}>
        <fieldset className="amount-presets">
          <legend>Monto</legend>
          {PRESETS.map((v) => (
            <label key={v} className={preset === v ? 'on' : undefined}>
              <input type="radio" name="monto" checked={preset === v} onChange={() => setPreset(v)} />
              {formatMoney(v)}
            </label>
          ))}
          <label className={preset === 'otro' ? 'on' : undefined}>
            <input type="radio" name="monto" checked={preset === 'otro'} onChange={() => setPreset('otro')} />
            Otro
          </label>
        </fieldset>
        {preset === 'otro' && (
          <div className="field">
            <label htmlFor="d-otro">Monto ($)</label>
            <input id="d-otro" inputMode="decimal" value={custom} onChange={(e) => setCustom(e.target.value)} aria-invalid={amountError ? 'true' : undefined} />
            {amountError && <span className="field-error">{amountError}</span>}
          </div>
        )}
        <div className="field">
          <label htmlFor="d-msg">Mensaje (opcional)</label>
          <textarea id="d-msg" rows={2} maxLength={200} value={message} onChange={(e) => setMessage(e.target.value)} />
          <span className="field-hint">{message.length}/200 · se muestra en la página del evento</span>
        </div>
        <label className="check">
          <input type="checkbox" checked={anonymous} onChange={(e) => setAnonymous(e.target.checked)} /> Donar de forma anónima
        </label>
      </PaymentForm>
    </Modal>
  )
}
