import { zodResolver } from '@hookform/resolvers/zod'
import { useMemo, useState } from 'react'
import { useForm } from 'react-hook-form'
import { errorMessage, fieldErrors } from '../api/client.js'
import useAsync from '../hooks/useAsync.js'
import useDebounce from '../hooks/useDebounce.js'
import ConfirmDialog from './ConfirmDialog.jsx'
import EmptyState from './EmptyState.jsx'
import ErrorState from './ErrorState.jsx'
import Field from './Field.jsx'
import FormAlert from './FormAlert.jsx'
import Modal from './Modal.jsx'
import Pagination from './Pagination.jsx'
import Spinner from './Spinner.jsx'
import Switch from './Switch.jsx'
import { useToast } from './toastContext.js'

const PAGE_SIZE = 10

/**
 * Administración genérica de un catálogo: búsqueda, filtro por estado, tabla paginada,
 * alta/edición en modal, activar/desactivar y eliminar con confirmación.
 *
 * config: { api, singular, articulo ('el'|'la'), columns, fields, schema, toForm, toRequest, rowLabel }
 */
export default function CatalogManager({ config }) {
  const { api, singular, columns, rowLabel } = config
  const toast = useToast()
  const [q, setQ] = useState('')
  const [estado, setEstado] = useState('all')
  const [page, setPage] = useState(0)
  const [editing, setEditing] = useState(null) // null | 'new' | registro
  const [deleting, setDeleting] = useState(null)
  const [busyDelete, setBusyDelete] = useState(false)
  const [togglingId, setTogglingId] = useState(null)
  const query = useDebounce(q.trim())

  const params = useMemo(
    () => ({ q: query || undefined, active: estado === 'all' ? undefined : estado === 'active', page, size: PAGE_SIZE }),
    [query, estado, page],
  )
  const { data, loading, error, reload } = useAsync(() => api.list(params), JSON.stringify(params))

  const onSearch = (value) => {
    setQ(value)
    setPage(0)
  }

  const toggle = async (row) => {
    setTogglingId(row.id)
    try {
      await api.setActive(row.id, !row.active)
      toast.success(`${rowLabel(row)} ${row.active ? 'desactivado' : 'activado'}.`)
      reload()
    } catch (e) {
      toast.error(errorMessage(e))
    } finally {
      setTogglingId(null)
    }
  }

  const confirmDelete = async () => {
    setBusyDelete(true)
    try {
      await api.remove(deleting.id)
      toast.success(`${rowLabel(deleting)} eliminado.`)
      setDeleting(null)
      if (data.content.length === 1 && page > 0) setPage(page - 1)
      else reload()
    } catch (e) {
      toast.error(errorMessage(e))
      setDeleting(null)
    } finally {
      setBusyDelete(false)
    }
  }

  return (
    <div className="catalog" aria-busy={loading}>
      <div className="toolbar">
        <div className="field toolbar-search">
          <label htmlFor={`buscar-${config.key}`} className="sr-only">
            Buscar
          </label>
          <input
            id={`buscar-${config.key}`}
            type="search"
            placeholder="Buscar…"
            value={q}
            onChange={(e) => onSearch(e.target.value)}
          />
        </div>
        <div className="field toolbar-filter">
          <label htmlFor={`estado-${config.key}`} className="sr-only">
            Estado
          </label>
          <select
            id={`estado-${config.key}`}
            value={estado}
            onChange={(e) => {
              setEstado(e.target.value)
              setPage(0)
            }}
          >
            <option value="all">Todos</option>
            <option value="active">Activos</option>
            <option value="inactive">Inactivos</option>
          </select>
        </div>
        <button type="button" className="btn btn-accent" onClick={() => setEditing('new')}>
          + Nuevo {singular}
        </button>
      </div>

      {loading && !data && <Spinner />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && data.content.length === 0 && (
        <EmptyState icon="🔎" title={query || estado !== 'all' ? 'Sin resultados' : `Aún no hay ${config.plural}`}>
          {query || estado !== 'all' ? 'Prueba con otra búsqueda o filtro.' : `Agrega el primero con “Nuevo ${singular}”.`}
        </EmptyState>
      )}
      {data && data.content.length > 0 && (
        <>
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  {columns.map((c) => (
                    <th key={c.key} scope="col" className={c.className}>
                      {c.label}
                    </th>
                  ))}
                  <th scope="col">Activo</th>
                  <th scope="col" className="actions-col">
                    <span className="sr-only">Acciones</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {data.content.map((row) => (
                  <tr key={row.id} className={row.active ? undefined : 'inactive'}>
                    {columns.map((c) => (
                      <td key={c.key} data-label={c.label} className={c.className}>
                        {c.render ? c.render(row) : row[c.key]}
                      </td>
                    ))}
                    <td data-label="Activo">
                      <Switch
                        checked={row.active}
                        disabled={togglingId === row.id}
                        label={`${row.active ? 'Desactivar' : 'Activar'} ${rowLabel(row)}`}
                        onChange={() => toggle(row)}
                      />
                    </td>
                    <td className="actions-col">
                      <button
                        type="button"
                        className="btn-link"
                        aria-label={`Editar ${rowLabel(row)}`}
                        onClick={() => setEditing(row)}
                      >
                        Editar
                      </button>
                      <button
                        type="button"
                        className="btn-link danger"
                        aria-label={`Eliminar ${rowLabel(row)}`}
                        onClick={() => setDeleting(row)}
                      >
                        Eliminar
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            totalElements={data.totalElements}
            onChange={setPage}
          />
        </>
      )}

      {editing && (
        <CatalogForm
          config={config}
          record={editing === 'new' ? null : editing}
          onClose={() => setEditing(null)}
          onSaved={(saved, isNew) => {
            toast.success(`${rowLabel(saved)} ${isNew ? 'creado' : 'actualizado'}.`)
            setEditing(null)
            reload()
          }}
        />
      )}

      <ConfirmDialog
        open={!!deleting}
        title={`Eliminar ${singular}`}
        busy={busyDelete}
        onCancel={() => setDeleting(null)}
        onConfirm={confirmDelete}
      >
        ¿Seguro que quieres eliminar <strong>{deleting && rowLabel(deleting)}</strong>? Esta acción no se puede deshacer.
        Si ya está en uso, mejor desactívalo.
      </ConfirmDialog>
    </div>
  )
}

function CatalogForm({ config, record, onClose, onSaved }) {
  const isNew = !record
  const [formError, setFormError] = useState('')
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(config.schema),
    mode: 'onTouched',
    defaultValues: config.toForm(record),
  })

  const onSubmit = async (values) => {
    setFormError('')
    try {
      const body = config.toRequest(values)
      const saved = isNew ? await config.api.create(body) : await config.api.update(record.id, body)
      onSaved(saved, isNew)
    } catch (e) {
      const fields = fieldErrors(e)
      Object.entries(fields).forEach(([name, message]) => setError(name, { message }))
      if (!Object.keys(fields).length) setFormError(errorMessage(e))
    }
  }

  const formId = `form-${config.key}`
  return (
    <Modal
      open
      title={isNew ? `Nuevo ${config.singular}` : `Editar ${config.singular}`}
      onClose={onClose}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose}>
            Cancelar
          </button>
          <button type="submit" form={formId} className="btn btn-primary" disabled={isSubmitting}>
            {isSubmitting ? 'Guardando…' : 'Guardar'}
          </button>
        </>
      }
    >
      <form id={formId} onSubmit={handleSubmit(onSubmit)} noValidate>
        <FormAlert>{formError}</FormAlert>
        <div className="form-grid">
          {config.fields.map((f) => (
            <div key={f.name} className={f.wide ? 'span-2' : undefined}>
              <Field
                label={f.label}
                hint={f.hint}
                as={f.as}
                type={f.type}
                inputMode={f.inputMode}
                rows={f.rows}
                autoFocus={f.autoFocus}
                readOnly={f.readOnlyOnEdit && !isNew}
                disabled={f.readOnlyOnEdit && !isNew}
                error={errors[f.name]?.message}
                {...register(f.name)}
              />
            </div>
          ))}
        </div>
      </form>
    </Modal>
  )
}
