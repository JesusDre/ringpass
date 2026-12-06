import { useMemo, useState } from 'react'
import { errorMessage, fieldErrors } from '../../api/client.js'
import { eventSalesApi } from '../../api/eventSales.js'
import EmptyState from '../../components/EmptyState.jsx'
import ErrorState from '../../components/ErrorState.jsx'
import EventDate from '../../components/EventDate.jsx'
import FormAlert from '../../components/FormAlert.jsx'
import Modal from '../../components/Modal.jsx'
import Pagination from '../../components/Pagination.jsx'
import Spinner from '../../components/Spinner.jsx'
import { useToast } from '../../components/toastContext.js'
import useAsync from '../../hooks/useAsync.js'
import useDebounce from '../../hooks/useDebounce.js'
import { formatLongDate, formatTime } from '../../utils/format.js'
import { SALES_STATUS } from '../../utils/sales.js'

const PAGE_SIZE = 10

/** Funciones publicadas en RingMatch y la habilitación de su venta en RingPass. */
export default function EventsAdmin() {
  const [q, setQ] = useState('')
  const [page, setPage] = useState(0)
  const [editing, setEditing] = useState(null)
  const query = useDebounce(q.trim())
  const params = useMemo(() => ({ q: query || undefined, page, size: PAGE_SIZE }), [query, page])
  const { data, loading, error, reload } = useAsync(() => eventSalesApi.upcoming(params), JSON.stringify(params))

  return (
    <>
      <header className="page-header">
        <h1>Funciones</h1>
        <p>
          Eventos publicados en RingMatch. Habilita la venta asignando un organizador y un recinto; el organizador
          configura después las zonas y los precios.
        </p>
      </header>

      <div className="toolbar">
        <div className="field toolbar-search">
          <label htmlFor="buscar-funciones" className="sr-only">
            Buscar función
          </label>
          <input
            id="buscar-funciones"
            type="search"
            placeholder="Buscar por nombre o sede…"
            value={q}
            onChange={(e) => {
              setQ(e.target.value)
              setPage(0)
            }}
          />
        </div>
      </div>

      {loading && !data && <Spinner />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && data.content.length === 0 && (
        <div className="card">
          <EmptyState icon="🥊" title={query ? 'Sin resultados' : 'No hay funciones próximas en RingMatch'}>
            {query
              ? 'Prueba con otra búsqueda.'
              : 'Cuando un entrenador publique un evento en RingMatch, aparecerá aquí para habilitar su venta.'}
          </EmptyState>
        </div>
      )}
      {data && data.content.length > 0 && (
        <>
          <ul className="event-list" aria-busy={loading}>
            {data.content.map((ev) => (
              <li key={ev.eventId} className="card event-row">
                <EventDate value={ev.eventDate} />
                <div className="event-info">
                  <h2>{ev.name}</h2>
                  <p className="muted">
                    {formatLongDate(ev.eventDate)} · {formatTime(ev.eventDate)} · {ev.ringmatchVenue}
                  </p>
                  <p className="muted small">
                    {ev.bouts === 0 ? 'Cartelera aún sin peleas' : `${ev.bouts} ${ev.bouts === 1 ? 'pelea' : 'peleas'} en cartelera`}
                  </p>
                  {ev.sales && (
                    <p className="event-sales">
                      <span className={`badge ${SALES_STATUS[ev.sales.status].className}`}>
                        {SALES_STATUS[ev.sales.status].label}
                      </span>{' '}
                      Organiza <strong>{ev.sales.organizerName}</strong> en <strong>{ev.sales.venueName}</strong>
                    </p>
                  )}
                </div>
                <div className="event-actions">
                  {ev.sales ? (
                    <button
                      type="button"
                      className="btn btn-ghost"
                      disabled={ev.sales.status === 'CANCELLED'}
                      onClick={() => setEditing(ev)}
                      aria-label={`Cambiar organizador o recinto de ${ev.name}`}
                    >
                      Cambiar
                    </button>
                  ) : (
                    <button type="button" className="btn btn-accent" onClick={() => setEditing(ev)}>
                      Habilitar venta
                    </button>
                  )}
                </div>
              </li>
            ))}
          </ul>
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            totalElements={data.totalElements}
            onChange={setPage}
          />
        </>
      )}

      {editing && (
        <SalesDialog
          event={editing}
          onClose={() => setEditing(null)}
          onSaved={() => {
            setEditing(null)
            reload()
          }}
        />
      )}
    </>
  )
}

function SalesDialog({ event, onClose, onSaved }) {
  const toast = useToast()
  const options = useAsync(() => Promise.all([eventSalesApi.organizers(), eventSalesApi.venues()]))
  const [organizerId, setOrganizerId] = useState(event.sales?.organizerId ?? '')
  const [venueId, setVenueId] = useState(event.sales?.venueId ?? '')
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [saving, setSaving] = useState(false)
  const isNew = !event.sales

  const submit = async (e) => {
    e.preventDefault()
    const errs = {}
    if (!organizerId) errs.organizerId = 'Elige el organizador'
    if (!venueId) errs.venueId = 'Elige el recinto'
    setErrors(errs)
    setFormError('')
    if (Object.keys(errs).length) return
    setSaving(true)
    try {
      const body = { organizerId: Number(organizerId), venueId: Number(venueId) }
      if (isNew) await eventSalesApi.enable({ eventId: event.eventId, ...body })
      else await eventSalesApi.reassign(event.sales.id, body)
      toast.success(isNew ? `Venta habilitada para ${event.name}.` : 'Cambios guardados.')
      onSaved()
    } catch (err) {
      const fields = fieldErrors(err)
      setErrors(fields)
      if (!Object.keys(fields).length || fields.eventId) setFormError(fields.eventId ?? errorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const [organizers, venues] = options.data ?? [[], []]
  return (
    <Modal
      open
      title={isNew ? 'Habilitar venta' : 'Cambiar organizador o recinto'}
      onClose={onClose}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose}>
            Cancelar
          </button>
          <button type="submit" form="form-venta" className="btn btn-primary" disabled={saving || !options.data}>
            {saving ? 'Guardando…' : isNew ? 'Habilitar venta' : 'Guardar'}
          </button>
        </>
      }
    >
      <p>
        <strong>{event.name}</strong>
        <br />
        <span className="muted">
          {formatLongDate(event.eventDate)} · {event.ringmatchVenue}
        </span>
      </p>
      {options.loading && !options.data && <Spinner label="Cargando opciones…" />}
      {options.error && <ErrorState message={options.error} onRetry={options.reload} />}
      {options.data && (
        <form id="form-venta" onSubmit={submit} noValidate>
          <FormAlert>{formError}</FormAlert>
          {organizers.length === 0 || venues.length === 0 ? (
            <div className="notice">
              {organizers.length === 0 && <p>No hay organizadores activos. Crea uno en Usuarios.</p>}
              {venues.length === 0 && <p>No hay recintos activos. Agrega uno en Catálogos.</p>}
            </div>
          ) : null}
          <SelectField
            id="venta-organizador"
            label="Organizador"
            value={organizerId}
            onChange={setOrganizerId}
            error={errors.organizerId}
            options={organizers.map((o) => ({ value: o.id, label: `${o.fullName} (${o.email})` }))}
          />
          <SelectField
            id="venta-recinto"
            label="Recinto"
            value={venueId}
            onChange={setVenueId}
            error={errors.venueId}
            hint="Su aforo limita los boletos que se pueden vender"
            options={venues.map((v) => ({
              value: v.id,
              label: `${v.name} · ${v.city} · ${v.maxCapacity.toLocaleString('es-MX')} personas`,
            }))}
          />
        </form>
      )}
    </Modal>
  )
}

function SelectField({ id, label, value, onChange, options, error, hint }) {
  const describedBy = [hint && `${id}-hint`, error && `${id}-error`].filter(Boolean).join(' ') || undefined
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <select
        id={id}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        aria-invalid={error ? 'true' : undefined}
        aria-describedby={describedBy}
      >
        <option value="">Elige…</option>
        {options.map((o) => (
          <option key={o.value} value={o.value}>
            {o.label}
          </option>
        ))}
      </select>
      {hint && !error && (
        <span id={`${id}-hint`} className="field-hint">
          {hint}
        </span>
      )}
      {error && (
        <span id={`${id}-error`} className="field-error">
          {error}
        </span>
      )}
    </div>
  )
}
