import { useState } from 'react'
import { errorMessage, fieldErrors } from '../../api/client.js'
import { donationApi } from '../../api/donations.js'
import EmptyState from '../../components/EmptyState.jsx'
import ErrorState from '../../components/ErrorState.jsx'
import FormAlert from '../../components/FormAlert.jsx'
import Modal from '../../components/Modal.jsx'
import Spinner from '../../components/Spinner.jsx'
import { useToast } from '../../components/toastContext.js'
import useAsync from '../../hooks/useAsync.js'
import { formatMoney } from '../../utils/format.js'

function PayoutDialog({ balance, onClose, onSaved }) {
  const toast = useToast()
  const [amount, setAmount] = useState(String(balance.pending))
  const [reference, setReference] = useState('')
  const [paidAt, setPaidAt] = useState('')
  const [errors, setErrors] = useState({})
  const [saving, setSaving] = useState(false)

  const save = async (e) => {
    e.preventDefault()
    setSaving(true)
    setErrors({})
    try {
      await donationApi.registerPayout({ boxerId: balance.boxerId, amount, reference, paidAt: paidAt || null })
      toast.success(`Liquidación registrada para ${balance.boxerName}.`)
      onSaved()
    } catch (err) {
      const f = fieldErrors(err)
      setErrors(Object.keys(f).length ? f : { form: errorMessage(err) })
    } finally {
      setSaving(false)
    }
  }

  return (
    <Modal open title={`Liquidar a ${balance.boxerName}`} onClose={onClose}
      footer={<><button type="button" className="btn btn-ghost" onClick={onClose}>Cancelar</button><button type="submit" form="f-payout" className="btn btn-primary" disabled={saving}>{saving ? 'Guardando…' : 'Registrar'}</button></>}>
      <p>Saldo pendiente: <strong>{formatMoney(balance.pending)}</strong></p>
      <form id="f-payout" onSubmit={save} noValidate>
        <FormAlert>{errors.form}</FormAlert>
        <div className="field">
          <label htmlFor="p-amount">Monto entregado ($)</label>
          <input id="p-amount" inputMode="decimal" value={amount} onChange={(e) => setAmount(e.target.value)} aria-invalid={errors.amount ? 'true' : undefined} />
          {errors.amount && <span className="field-error">{errors.amount}</span>}
        </div>
        <div className="field">
          <label htmlFor="p-ref">Referencia</label>
          <input id="p-ref" value={reference} onChange={(e) => setReference(e.target.value)} placeholder="Folio SPEI, recibo…" aria-invalid={errors.reference ? 'true' : undefined} />
          {errors.reference && <span className="field-error">{errors.reference}</span>}
        </div>
        <div className="field">
          <label htmlFor="p-date">Fecha de entrega (opcional)</label>
          <input id="p-date" type="date" value={paidAt} onChange={(e) => setPaidAt(e.target.value)} />
          {errors.paidAt ? <span className="field-error">{errors.paidAt}</span> : <span className="field-hint">Vacío = hoy</span>}
        </div>
      </form>
    </Modal>
  )
}

/** Saldos por peleador (donado − comisión − liquidado) y registro de liquidaciones. */
export default function Donations() {
  const { data, loading, error, reload } = useAsync(() => Promise.all([donationApi.balances(), donationApi.payouts()]))
  const [paying, setPaying] = useState(null)
  const [balances, payouts] = data ?? [[], []]
  const pending = balances.reduce((s, b) => s + Number(b.pending), 0)

  return (
    <>
      <header className="page-header">
        <h1>Donaciones</h1>
        <p>Lo que cada peleador ha recibido y lo que falta entregarle.</p>
      </header>
      {loading && !data && <Spinner />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && (
        <div className="stack">
          <div className="stats">
            <div className="stat"><span className="stat-value">{formatMoney(balances.reduce((s, b) => s + Number(b.gross), 0))}</span><span className="stat-label">donado en total</span></div>
            <div className="stat"><span className="stat-value">{formatMoney(balances.reduce((s, b) => s + Number(b.fees), 0))}</span><span className="stat-label">comisión de plataforma</span></div>
            <div className="stat"><span className="stat-value">{formatMoney(pending)}</span><span className="stat-label">por liquidar</span></div>
          </div>
          <section className="card" aria-labelledby="saldos-h">
            <h2 id="saldos-h" className="card-title">Saldos por peleador</h2>
            {balances.length === 0 ? (
              <EmptyState icon="🥊" title="Aún no hay donaciones" />
            ) : (
              <div className="table-wrap">
                <table className="table">
                  <thead><tr><th scope="col">Peleador</th><th scope="col" className="num">Donaciones</th><th scope="col" className="num">Neto</th><th scope="col" className="num">Liquidado</th><th scope="col" className="num">Pendiente</th><th scope="col" className="actions-col"><span className="sr-only">Acciones</span></th></tr></thead>
                  <tbody>
                    {balances.map((b) => (
                      <tr key={b.boxerId}>
                        <td data-label="Peleador">{b.boxerName}</td>
                        <td data-label="Donaciones" className="num">{b.donations}</td>
                        <td data-label="Neto" className="num">{formatMoney(b.net)}</td>
                        <td data-label="Liquidado" className="num">{formatMoney(b.paidOut)}</td>
                        <td data-label="Pendiente" className="num"><strong>{formatMoney(b.pending)}</strong></td>
                        <td className="actions-col">
                          <button type="button" className="btn btn-ghost btn-sm" disabled={Number(b.pending) <= 0} onClick={() => setPaying(b)}
                            aria-label={`Registrar liquidación para ${b.boxerName}`}>Liquidar</button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
          <section className="card" aria-labelledby="liq-h">
            <h2 id="liq-h" className="card-title">Liquidaciones registradas</h2>
            {payouts.length === 0 ? <p className="muted">Todavía no hay liquidaciones.</p> : (
              <div className="table-wrap">
                <table className="table">
                  <thead><tr><th scope="col">Fecha</th><th scope="col">Peleador</th><th scope="col" className="num">Monto</th><th scope="col">Referencia</th><th scope="col" className="hide-md">Registró</th></tr></thead>
                  <tbody>
                    {payouts.map((p) => (
                      <tr key={p.id}>
                        <td data-label="Fecha">{p.paidAt}</td>
                        <td data-label="Peleador">{p.boxerName}</td>
                        <td data-label="Monto" className="num">{formatMoney(p.amount)}</td>
                        <td data-label="Referencia">{p.reference}</td>
                        <td data-label="Registró" className="hide-md">{p.registeredBy}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </div>
      )}
      {paying && <PayoutDialog balance={paying} onClose={() => setPaying(null)} onSaved={() => { setPaying(null); reload() }} />}
    </>
  )
}
