import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { errorMessage, fieldErrors } from '../../api/client.js'
import { salesConfigApi } from '../../api/eventSales.js'
import ErrorState from '../../components/ErrorState.jsx'
import EventReportCard from '../../components/EventReportCard.jsx'
import FormAlert from '../../components/FormAlert.jsx'
import Spinner from '../../components/Spinner.jsx'
import { useToast } from '../../components/toastContext.js'
import useAsync from '../../hooks/useAsync.js'
import { formatLongDate, formatMoney, formatTime } from '../../utils/format.js'
import { SALES_STATUS } from '../../utils/sales.js'

/** "2027-01-04T18:00:00" -> "2027-01-04T18:00" para <input type="datetime-local"> */
const toInput = (v) => (v ? v.slice(0, 16) : '')

function Zones({ config, zoneTypes, eventId, onSaved }) {
  const toast = useToast()
  const [rows, setRows] = useState(() =>
    config.zones.map((z) => ({ zoneTypeId: String(z.zoneTypeId), price: String(z.price), capacity: String(z.capacity), sold: z.sold })),
  )
  const [errors, setErrors] = useState({})
  const [saving, setSaving] = useState(false)
  const total = rows.reduce((s, r) => s + (Number(r.capacity) || 0), 0)
  const over = total > config.venueCapacity
  const used = new Set(rows.map((r) => r.zoneTypeId))
  const set = (i, k, v) => setRows((rs) => rs.map((r, j) => (j === i ? { ...r, [k]: v } : r)))

  const save = async () => {
    setSaving(true)
    setErrors({})
    try {
      const zones = rows.map((r) => ({ zoneTypeId: Number(r.zoneTypeId), price: r.price, capacity: Number(r.capacity) }))
      onSaved(await salesConfigApi.saveZones(eventId, zones))
      toast.success('Zonas guardadas.')
    } catch (e) {
      const f = fieldErrors(e)
      setErrors(Object.keys(f).length ? f : { zones: errorMessage(e) })
    } finally {
      setSaving(false)
    }
  }

  return (
    <section className="card" aria-labelledby="zonas-h">
      <h2 id="zonas-h">Zonas y precios</h2>
      <FormAlert>{errors.zones}</FormAlert>
      {rows.length === 0 && <p className="muted">Agrega al menos una zona para poder publicar la venta.</p>}
      {rows.map((r, i) => (
        <div key={i} className="zone-row">
          <div className="field">
            <label htmlFor={`zt-${i}`}>Zona</label>
            <select
              id={`zt-${i}`}
              value={r.zoneTypeId}
              disabled={r.sold > 0}
              aria-invalid={errors[`zones[${i}].zoneTypeId`] ? 'true' : undefined}
              onChange={(e) => set(i, 'zoneTypeId', e.target.value)}
            >
              <option value="">Elige…</option>
              {zoneTypes.map((t) => (
                <option key={t.id} value={t.id} disabled={used.has(String(t.id)) && String(t.id) !== r.zoneTypeId}>
                  {t.name}
                </option>
              ))}
            </select>
            {errors[`zones[${i}].zoneTypeId`] && <span className="field-error">{errors[`zones[${i}].zoneTypeId`]}</span>}
          </div>
          <div className="field">
            <label htmlFor={`zp-${i}`}>Precio ($)</label>
            <input id={`zp-${i}`} inputMode="decimal" value={r.price} onChange={(e) => set(i, 'price', e.target.value)}
              aria-invalid={errors[`zones[${i}].price`] ? 'true' : undefined} />
            {errors[`zones[${i}].price`] && <span className="field-error">{errors[`zones[${i}].price`]}</span>}
          </div>
          <div className="field">
            <label htmlFor={`zc-${i}`}>Lugares</label>
            <input id={`zc-${i}`} type="number" min={Math.max(1, r.sold)} value={r.capacity}
              onChange={(e) => set(i, 'capacity', e.target.value)}
              aria-invalid={errors[`zones[${i}].capacity`] ? 'true' : undefined} />
            {errors[`zones[${i}].capacity`] ? (
              <span className="field-error">{errors[`zones[${i}].capacity`]}</span>
            ) : (
              r.sold > 0 && <span className="field-hint">{r.sold} vendidos</span>
            )}
          </div>
          <button type="button" className="btn-link danger zone-remove" disabled={r.sold > 0}
            onClick={() => setRows((rs) => rs.filter((_, j) => j !== i))} aria-label={`Quitar zona ${i + 1}`}>
            Quitar
          </button>
        </div>
      ))}
      <div className="zone-foot">
        <button type="button" className="btn btn-ghost" disabled={rows.length >= zoneTypes.length}
          onClick={() => setRows((rs) => [...rs, { zoneTypeId: '', price: '', capacity: '', sold: 0 }])}>
          + Agregar zona
        </button>
        <span className={over ? 'field-error' : 'muted'}>
          {total.toLocaleString('es-MX')} de {config.venueCapacity.toLocaleString('es-MX')} lugares del recinto
        </span>
      </div>
      <button type="button" className="btn btn-primary" onClick={save} disabled={saving || over}>
        {saving ? 'Guardando…' : 'Guardar zonas'}
      </button>
    </section>
  )
}

function Settings({ config, eventId, onSaved }) {
  const toast = useToast()
  const [start, setStart] = useState(toInput(config.salesStart))
  const [end, setEnd] = useState(toInput(config.salesEnd))
  const [max, setMax] = useState(String(config.maxPerOrder))
  const [errors, setErrors] = useState({})
  const [saving, setSaving] = useState(false)

  const save = async (e) => {
    e.preventDefault()
    setSaving(true)
    setErrors({})
    try {
      onSaved(await salesConfigApi.saveSettings(eventId, { salesStart: start || null, salesEnd: end || null, maxPerOrder: Number(max) }))
      toast.success('Ventana de venta guardada.')
    } catch (err) {
      const f = fieldErrors(err)
      setErrors(Object.keys(f).length ? f : { form: errorMessage(err) })
    } finally {
      setSaving(false)
    }
  }

  return (
    <section className="card" aria-labelledby="venta-h">
      <h2 id="venta-h">Ventana de venta</h2>
      <form onSubmit={save} noValidate>
        <FormAlert>{errors.form}</FormAlert>
        <div className="form-grid form-grid-3">
          <div className="field">
            <label htmlFor="s-start">Inicia (opcional)</label>
            <input id="s-start" type="datetime-local" value={start} onChange={(e) => setStart(e.target.value)} />
            {errors.salesStart ? <span className="field-error">{errors.salesStart}</span> : <span className="field-hint">Vacío = en cuanto publiques</span>}
          </div>
          <div className="field">
            <label htmlFor="s-end">Termina</label>
            <input id="s-end" type="datetime-local" value={end} onChange={(e) => setEnd(e.target.value)} />
            {errors.salesEnd && <span className="field-error">{errors.salesEnd}</span>}
          </div>
          <div className="field">
            <label htmlFor="s-max">Máximo por compra</label>
            <select id="s-max" value={max} onChange={(e) => setMax(e.target.value)}>
              {Array.from({ length: 10 }, (_, i) => i + 1).map((n) => (
                <option key={n} value={n}>{n}</option>
              ))}
            </select>
          </div>
        </div>
        <button type="submit" className="btn btn-primary" disabled={saving}>
          {saving ? 'Guardando…' : 'Guardar ventana'}
        </button>
      </form>
    </section>
  )
}

function Staff({ config, eventId, onSaved }) {
  const toast = useToast()
  const [chosen, setChosen] = useState(() => new Set(config.staff.filter((s) => s.assigned).map((s) => s.id)))
  const [saving, setSaving] = useState(false)
  const active = config.staff.filter((s) => s.active)

  const save = async () => {
    setSaving(true)
    try {
      onSaved(await salesConfigApi.saveStaff(eventId, [...chosen]))
      toast.success('Taquilleros asignados.')
    } catch (e) {
      toast.error(errorMessage(e))
    } finally {
      setSaving(false)
    }
  }

  return (
    <section className="card" aria-labelledby="staff-h">
      <h2 id="staff-h">Taquilleros del evento</h2>
      {active.length === 0 ? (
        <p className="muted">
          No tienes taquilleros activos. <Link to="/organizador/taquilleros">Da de alta a tu personal</Link>.
        </p>
      ) : (
        <>
          <fieldset className="check-list">
            <legend className="sr-only">Taquilleros que validan boletos en este evento</legend>
            {active.map((s) => (
              <label key={s.id}>
                <input type="checkbox" checked={chosen.has(s.id)}
                  onChange={(e) => setChosen((c) => { const n = new Set(c); if (e.target.checked) n.add(s.id); else n.delete(s.id); return n })} />
                {s.fullName} <span className="muted small">{s.email}</span>
              </label>
            ))}
          </fieldset>
          <button type="button" className="btn btn-primary" onClick={save} disabled={saving}>
            {saving ? 'Guardando…' : 'Guardar taquilleros'}
          </button>
        </>
      )}
    </section>
  )
}

export default function SalesSetup() {
  const { eventId } = useParams()
  const toast = useToast()
  const { data, loading, error, reload } = useAsync(
    () => Promise.all([salesConfigApi.get(eventId), salesConfigApi.zoneTypes()]),
    eventId,
  )
  const [override, setOverride] = useState(null)
  const [busy, setBusy] = useState(false)

  if (loading && !data) return <Spinner />
  if (error) return <ErrorState message={error} onRetry={reload} />
  const [loaded, zoneTypes] = data
  const config = override && override.eventId === loaded.eventId ? override : loaded
  const st = SALES_STATUS[config.status]
  const readOnly = config.status === 'CANCELLED' || config.status === 'CLOSED'

  const act = async (action, msg) => {
    setBusy(true)
    try {
      setOverride(await salesConfigApi.action(eventId, action))
      toast.success(msg)
    } catch (e) {
      toast.error(errorMessage(e))
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="stack">
      <p className="breadcrumb"><Link to="/organizador">← Mis eventos</Link></p>
      <header className="page-header">
        <h1>{config.eventName}</h1>
        <p>
          {formatLongDate(config.eventDate)} · {formatTime(config.eventDate)} · {config.venueName}
        </p>
      </header>

      <section className="card status-card" aria-labelledby="estado-h">
        <div>
          <h2 id="estado-h">Estado de la venta</h2>
          <span className={`badge ${st.className}`}>{st.label}</span>
          {config.missingToPublish.length > 0 && (
            <ul className="missing">
              {config.missingToPublish.map((m) => <li key={m}>Falta: {m}</li>)}
            </ul>
          )}
          {config.zones.length > 0 && (
            <p className="muted small">
              Precios: {config.zones.map((z) => `${z.name} ${formatMoney(z.price)}`).join(' · ')}
            </p>
          )}
        </div>
        <div className="status-actions">
          {config.status === 'DRAFT' && (
            <button type="button" className="btn btn-accent" disabled={busy || config.missingToPublish.length > 0}
              onClick={() => act('PUBLISH', '¡La venta está abierta!')}>Publicar venta</button>
          )}
          {config.status === 'ON_SALE' && (
            <>
              <Link to={`/eventos/${config.eventId}`} className="btn btn-ghost">Ver página pública</Link>
              <button type="button" className="btn btn-ghost" disabled={busy} onClick={() => act('PAUSE', 'Venta pausada.')}>Pausar</button>
            </>
          )}
          {config.status === 'PAUSED' && (
            <button type="button" className="btn btn-accent" disabled={busy} onClick={() => act('RESUME', 'Venta reanudada.')}>Reanudar</button>
          )}
        </div>
      </section>

      {config.status !== 'DRAFT' && <EventReportCard eventId={eventId} />}

      {!readOnly && (
        <>
          <Zones key={`z-${config.zones.map((z) => z.id).join()}`} config={config} zoneTypes={zoneTypes} eventId={eventId} onSaved={setOverride} />
          <Settings key={`s-${config.salesEnd}`} config={config} eventId={eventId} onSaved={setOverride} />
          <Staff config={config} eventId={eventId} onSaved={setOverride} />
        </>
      )}
    </div>
  )
}
