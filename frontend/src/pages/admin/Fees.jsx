import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { z } from 'zod'
import { errorMessage, fieldErrors } from '../../api/client.js'
import { feesApi } from '../../api/fees.js'
import ConfirmDialog from '../../components/ConfirmDialog.jsx'
import ErrorState from '../../components/ErrorState.jsx'
import Field from '../../components/Field.jsx'
import FormAlert from '../../components/FormAlert.jsx'
import Spinner from '../../components/Spinner.jsx'
import { useToast } from '../../components/toastContext.js'
import useAsync from '../../hooks/useAsync.js'
import { donationFee, ticketFee } from '../../utils/fees.js'
import { formatDateTime, formatMoney, formatPercent } from '../../utils/format.js'

const EXAMPLE_PRICE = 350
const EXAMPLE_DONATION = 100
const STATUS = {
  CURRENT: { label: 'Vigente', className: 'badge-success' },
  SCHEDULED: { label: 'Programada', className: 'badge-info' },
  PAST: { label: 'Anterior', className: '' },
}

// Reglas iguales a FeeDtos.java
const twoDecimals = (v) => /^\d+(\.\d{1,2})?$/.test(String(v))
const amount = (label, max, maxMsg) =>
  z
    .string()
    .trim()
    .min(1, label)
    .refine((v) => !Number.isNaN(Number(v)), 'Escribe un número')
    .refine((v) => Number(v) >= 0, 'No puede ser negativo')
    .refine((v) => Number(v) <= max, maxMsg)
    .refine(twoDecimals, 'Usa hasta 2 decimales')

const schema = z
  .object({
    ticketFeePercent: amount('Escribe el porcentaje por boleto', 30, 'El máximo es 30 %'),
    ticketFeeFixed: amount('Escribe el cargo fijo por boleto', 200, 'El máximo es $200'),
    donationFeePercent: amount('Escribe la comisión sobre donaciones', 20, 'El máximo es 20 %'),
    when: z.enum(['now', 'date']),
    validFrom: z.string().optional(),
    note: z.string().trim().max(255, 'Máximo 255 caracteres').optional(),
  })
  .refine((d) => d.when === 'now' || (d.validFrom && new Date(d.validFrom) > new Date()), {
    path: ['validFrom'],
    message: 'Elige una fecha y hora futura',
  })

function Example({ config }) {
  const fee = ticketFee(EXAMPLE_PRICE, 1, config.ticketFeePercent, config.ticketFeeFixed)
  const don = donationFee(EXAMPLE_DONATION, config.donationFeePercent)
  return (
    <ul className="fee-example">
      <li>
        Boleto de {formatMoney(EXAMPLE_PRICE)}: cargo de <strong>{formatMoney(fee)}</strong>, el aficionado paga{' '}
        <strong>{formatMoney(EXAMPLE_PRICE + fee)}</strong>.
      </li>
      <li>
        Donación de {formatMoney(EXAMPLE_DONATION)}: la plataforma retiene <strong>{formatMoney(don)}</strong> y el
        peleador recibe <strong>{formatMoney(EXAMPLE_DONATION - don)}</strong>.
      </li>
    </ul>
  )
}

function CurrentCard({ current }) {
  return (
    <section className="card" aria-labelledby="vigente-title">
      <h2 id="vigente-title" className="card-title">
        Cargos vigentes <span className="muted small">desde {formatDateTime(current.validFrom)}</span>
      </h2>
      <div className="stats">
        <div className="stat">
          <span className="stat-value">{formatPercent(current.ticketFeePercent)}</span>
          <span className="stat-label">por boleto (sobre el precio)</span>
        </div>
        <div className="stat">
          <span className="stat-value">{formatMoney(current.ticketFeeFixed)}</span>
          <span className="stat-label">fijo por boleto</span>
        </div>
        <div className="stat">
          <span className="stat-value">{formatPercent(current.donationFeePercent)}</span>
          <span className="stat-label">de cada donación</span>
        </div>
      </div>
      <Example config={current} />
    </section>
  )
}

function NewConfigForm({ current, onSaved }) {
  const toast = useToast()
  const [formError, setFormError] = useState('')
  const {
    register,
    handleSubmit,
    control,
    setError,
    reset,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(schema),
    mode: 'onTouched',
    defaultValues: {
      ticketFeePercent: String(current.ticketFeePercent),
      ticketFeeFixed: String(current.ticketFeeFixed),
      donationFeePercent: String(current.donationFeePercent),
      when: 'now',
      validFrom: '',
      note: '',
    },
  })
  const values = useWatch({ control })
  const previewOk = !schema.safeParse(values).error?.issues.some((i) => i.path[0] !== 'validFrom')

  const onSubmit = async (v) => {
    setFormError('')
    try {
      const saved = await feesApi.create({
        ticketFeePercent: v.ticketFeePercent,
        ticketFeeFixed: v.ticketFeeFixed,
        donationFeePercent: v.donationFeePercent,
        validFrom: v.when === 'date' ? v.validFrom : null,
        note: v.note || null,
      })
      toast.success(
        saved.status === 'SCHEDULED'
          ? `Cargos programados. Empiezan el ${formatDateTime(saved.validFrom)}`
          : 'Los nuevos cargos ya están vigentes.',
      )
      reset({ ...v, when: 'now', validFrom: '', note: '' })
      onSaved()
    } catch (e) {
      const fields = fieldErrors(e)
      Object.entries(fields).forEach(([name, message]) => setError(name, { message }))
      if (!Object.keys(fields).length) setFormError(errorMessage(e))
    }
  }

  return (
    <section className="card" aria-labelledby="nuevos-title">
      <h2 id="nuevos-title" className="card-title">
        Cambiar cargos
      </h2>
      <p className="muted">
        Los cargos no se editan: se crea una configuración nueva. Las compras y donaciones anteriores conservan los
        cargos con que se cobraron.
      </p>
      <form onSubmit={handleSubmit(onSubmit)} noValidate>
        <FormAlert>{formError}</FormAlert>
        <div className="form-grid form-grid-3">
          <Field
            label="% por boleto"
            inputMode="decimal"
            hint="0 a 30"
            error={errors.ticketFeePercent?.message}
            {...register('ticketFeePercent')}
          />
          <Field
            label="Fijo por boleto ($)"
            inputMode="decimal"
            hint="0 a 200"
            error={errors.ticketFeeFixed?.message}
            {...register('ticketFeeFixed')}
          />
          <Field
            label="% de donaciones"
            inputMode="decimal"
            hint="0 a 20"
            error={errors.donationFeePercent?.message}
            {...register('donationFeePercent')}
          />
        </div>

        <fieldset className="radio-group">
          <legend>¿Desde cuándo?</legend>
          <label>
            <input type="radio" value="now" {...register('when')} /> Desde ahora
          </label>
          <label>
            <input type="radio" value="date" {...register('when')} /> A partir de una fecha
          </label>
        </fieldset>
        {values.when === 'date' && (
          <Field
            label="Fecha y hora de inicio"
            type="datetime-local"
            error={errors.validFrom?.message}
            {...register('validFrom')}
          />
        )}
        <Field label="Nota (opcional)" hint="Por ejemplo: promoción de fin de año" error={errors.note?.message} {...register('note')} />

        <div className="preview" aria-live="polite">
          <strong>Vista previa</strong>
          {previewOk ? <Example config={values} /> : <p className="muted">Corrige los valores para ver el ejemplo.</p>}
        </div>

        <button type="submit" className="btn btn-primary" disabled={isSubmitting}>
          {isSubmitting ? 'Guardando…' : values.when === 'date' ? 'Programar cargos' : 'Aplicar desde ahora'}
        </button>
      </form>
    </section>
  )
}

function History({ history, onDeleted }) {
  const toast = useToast()
  const [deleting, setDeleting] = useState(null)
  const [busy, setBusy] = useState(false)

  const confirm = async () => {
    setBusy(true)
    try {
      await feesApi.remove(deleting.id)
      toast.success('Configuración programada eliminada.')
      setDeleting(null)
      onDeleted()
    } catch (e) {
      toast.error(errorMessage(e))
      setDeleting(null)
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="card" aria-labelledby="historial-title">
      <h2 id="historial-title" className="card-title">
        Historial
      </h2>
      <div className="table-wrap">
        <table className="table">
          <thead>
            <tr>
              <th scope="col">Desde</th>
              <th scope="col" className="num">% boleto</th>
              <th scope="col" className="num">Fijo</th>
              <th scope="col" className="num">% donación</th>
              <th scope="col" className="hide-md">Nota</th>
              <th scope="col" className="hide-md">Creó</th>
              <th scope="col">Estado</th>
              <th scope="col" className="actions-col">
                <span className="sr-only">Acciones</span>
              </th>
            </tr>
          </thead>
          <tbody>
            {history.map((f) => (
              <tr key={f.id}>
                <td data-label="Desde">{formatDateTime(f.validFrom)}</td>
                <td data-label="% boleto" className="num">{formatPercent(f.ticketFeePercent)}</td>
                <td data-label="Fijo" className="num">{formatMoney(f.ticketFeeFixed)}</td>
                <td data-label="% donación" className="num">{formatPercent(f.donationFeePercent)}</td>
                <td data-label="Nota" className="hide-md">{f.note ?? '—'}</td>
                <td data-label="Creó" className="hide-md">{f.createdBy}</td>
                <td data-label="Estado">
                  <span className={`badge ${STATUS[f.status].className}`}>{STATUS[f.status].label}</span>
                </td>
                <td className="actions-col">
                  {f.status === 'SCHEDULED' && (
                    <button
                      type="button"
                      className="btn-link danger"
                      aria-label={`Eliminar la configuración del ${formatDateTime(f.validFrom)}`}
                      onClick={() => setDeleting(f)}
                    >
                      Eliminar
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <ConfirmDialog
        open={!!deleting}
        title="Eliminar configuración programada"
        busy={busy}
        onCancel={() => setDeleting(null)}
        onConfirm={confirm}
      >
        Se cancelarán los cargos que empezarían el {deleting && formatDateTime(deleting.validFrom)}
        <br />
        Los cargos vigentes no cambian.
      </ConfirmDialog>
    </section>
  )
}

export default function Fees() {
  const { data, loading, error, reload } = useAsync(() => feesApi.overview())
  return (
    <>
      <header className="page-header">
        <h1>Cargos y comisiones</h1>
        <p>Cargo por servicio de los boletos y comisión de la plataforma sobre las donaciones.</p>
      </header>
      {loading && !data && <Spinner />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && (
        <div className="stack">
          <CurrentCard current={data.current} />
          <NewConfigForm key={data.current.id} current={data.current} onSaved={reload} />
          <History history={data.history} onDeleted={reload} />
        </div>
      )}
    </>
  )
}
