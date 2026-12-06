import { useRef, useState } from 'react'
import { staffAccessApi } from '../../api/staff.js'
import { errorMessage } from '../../api/client.js'
import EmptyState from '../../components/EmptyState.jsx'
import ErrorState from '../../components/ErrorState.jsx'
import QrScanner from '../../components/QrScanner.jsx'
import Spinner from '../../components/Spinner.jsx'
import useAsync from '../../hooks/useAsync.js'
import useOnline from '../../hooks/useOnline.js'
import { formatLongDate, formatTime } from '../../utils/format.js'

const RESULT = {
  VALID: { title: 'VÁLIDO', className: 'result-ok' },
  ALREADY_USED: { title: 'YA USADO', className: 'result-warn' },
  INVALID: { title: 'INVÁLIDO', className: 'result-bad' },
}

function Scanner({ event, onBack }) {
  const [result, setResult] = useState(null)
  const [manual, setManual] = useState('')
  const [busy, setBusy] = useState(false)
  const [count, setCount] = useState(event.used)
  const online = useOnline()
  const last = useRef({ code: null, at: 0 })

  const check = async (code) => {
    const now = Date.now()
    // El mismo código leído varias veces seguidas por la cámara se procesa una sola vez.
    if (!code || busy || (code === last.current.code && now - last.current.at < 4000)) return
    last.current = { code, at: now }
    setBusy(true)
    try {
      const r = await staffAccessApi.validate(event.eventId, code.trim())
      setResult(r)
      if (r.result === 'VALID') setCount((c) => c + 1)
      if (navigator.vibrate) navigator.vibrate(r.result === 'VALID' ? 80 : [80, 60, 80])
    } catch (e) {
      setResult({ result: 'INVALID', message: errorMessage(e) })
    } finally {
      setBusy(false)
    }
  }

  const r = result && RESULT[result.result]
  return (
    <div className="stack">
      <p className="breadcrumb"><button type="button" className="btn-link" onClick={onBack}>← Cambiar evento</button></p>
      <header className="page-header">
        <h1>{event.name}</h1>
        <p>{count} de {event.sold} boletos registrados</p>
      </header>
      <div role="status" aria-live="assertive" className={`scan-result ${r ? r.className : 'result-idle'}`}>
        {r ? (
          <>
            <strong>{r.title}</strong>
            <span>{result.message}</span>
            {result.zoneName && <span>{result.zoneName} · boleto {result.seq} de {result.ofTotal}</span>}
            {result.result === 'ALREADY_USED' && result.usedAt && <span>Primer acceso: {formatTime(result.usedAt)}</span>}
          </>
        ) : (
          <span>Escanea un boleto</span>
        )}
      </div>
      <section className="card">
        <QrScanner onCode={check} paused={busy || !online} />
      </section>
      <section className="card">
        <form onSubmit={(e) => { e.preventDefault(); last.current = { code: null, at: 0 }; check(manual); setManual('') }}>
          <div className="field">
            <label htmlFor="manual">Captura manual o lector USB</label>
            <input id="manual" value={manual} onChange={(e) => setManual(e.target.value)} placeholder="RP1.…" autoComplete="off" />
          </div>
          <button type="submit" className="btn btn-primary" disabled={busy || !manual.trim() || !online}>Validar</button>
        </form>
      </section>
    </div>
  )
}

/** Taquilla: elegir el evento asignado y validar boletos. */
export default function StaffHome() {
  const { data, loading, error, reload } = useAsync(() => staffAccessApi.events())
  const [event, setEvent] = useState(null)
  if (event) return <Scanner event={event} onBack={() => { setEvent(null); reload() }} />
  return (
    <>
      <header className="page-header">
        <h1>Taquilla</h1>
        <p>Elige el evento y valida los boletos en la entrada.</p>
      </header>
      {loading && !data && <Spinner />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && data.length === 0 && (
        <div className="card">
          <EmptyState icon="📷" title="No tienes eventos asignados">
            Cuando un organizador te asigne a una función, podrás escanear sus boletos desde aquí.
          </EmptyState>
        </div>
      )}
      {data && data.length > 0 && (
        <ul className="event-list">
          {data.map((ev) => (
            <li key={ev.eventId} className="card event-row staff-event">
              <div className="event-info">
                <h2>{ev.name}</h2>
                <p className="muted">{formatLongDate(ev.eventDate)} · {formatTime(ev.eventDate)} · {ev.venueName}</p>
                <p className="small">{ev.used} de {ev.sold} boletos registrados</p>
              </div>
              <div className="event-actions">
                <button type="button" className="btn btn-accent" onClick={() => setEvent(ev)}>Escanear</button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </>
  )
}
