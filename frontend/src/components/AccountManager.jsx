import { zodResolver } from '@hookform/resolvers/zod'
import { useMemo, useState } from 'react'
import { useForm } from 'react-hook-form'
import { errorMessage, fieldErrors } from '../api/client.js'
import { useAuth } from '../auth/authContext.js'
import { ROLE_LABEL } from '../auth/roles.js'
import useAsync from '../hooks/useAsync.js'
import useDebounce from '../hooks/useDebounce.js'
import { formatDateTime } from '../utils/format.js'
import { accountSchema } from '../utils/schemas.js'
import EmptyState from './EmptyState.jsx'
import ErrorState from './ErrorState.jsx'
import Field from './Field.jsx'
import FormAlert from './FormAlert.jsx'
import Modal from './Modal.jsx'
import Pagination from './Pagination.jsx'
import Spinner from './Spinner.jsx'
import Switch from './Switch.jsx'
import TemporaryPasswordDialog from './TemporaryPasswordDialog.jsx'
import { useToast } from './toastContext.js'

const PAGE_SIZE = 10

/**
 * Lista y alta de cuentas (usuarios para el SuperAdmin, taquilleros para el organizador).
 * config: { key, api, newLabel, emptyTitle, emptyText, roleFilter, showRole, showOrganizer }
 */
export default function AccountManager({ config }) {
  const { user } = useAuth()
  const toast = useToast()
  const [q, setQ] = useState('')
  const [role, setRole] = useState('')
  const [estado, setEstado] = useState('all')
  const [page, setPage] = useState(0)
  const [creating, setCreating] = useState(false)
  const [created, setCreated] = useState(null)
  const [togglingId, setTogglingId] = useState(null)
  const query = useDebounce(q.trim())

  const params = useMemo(
    () => ({
      q: query || undefined,
      role: role || undefined,
      active: estado === 'all' ? undefined : estado === 'active',
      page,
      size: PAGE_SIZE,
    }),
    [query, role, estado, page],
  )
  const { data, loading, error, reload } = useAsync(() => config.api.list(params), JSON.stringify(params))
  const filtered = query || role || estado !== 'all'

  const toggle = async (row) => {
    setTogglingId(row.id)
    try {
      await config.api.setActive(row.id, !row.active)
      toast.success(`${row.fullName} ${row.active ? 'desactivado' : 'activado'}.`)
      reload()
    } catch (e) {
      toast.error(errorMessage(e))
    } finally {
      setTogglingId(null)
    }
  }

  return (
    <div aria-busy={loading}>
      <div className="toolbar">
        <div className="field toolbar-search">
          <label htmlFor={`buscar-${config.key}`} className="sr-only">
            Buscar por nombre o correo
          </label>
          <input
            id={`buscar-${config.key}`}
            type="search"
            placeholder="Buscar por nombre o correo…"
            value={q}
            onChange={(e) => {
              setQ(e.target.value)
              setPage(0)
            }}
          />
        </div>
        {config.roleFilter && (
          <div className="field toolbar-filter">
            <label htmlFor={`rol-${config.key}`} className="sr-only">
              Rol
            </label>
            <select
              id={`rol-${config.key}`}
              value={role}
              onChange={(e) => {
                setRole(e.target.value)
                setPage(0)
              }}
            >
              <option value="">Todos los roles</option>
              {Object.entries(ROLE_LABEL).map(([k, v]) => (
                <option key={k} value={k}>
                  {v}
                </option>
              ))}
            </select>
          </div>
        )}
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
        <button type="button" className="btn btn-accent" onClick={() => setCreating(true)}>
          + {config.newLabel}
        </button>
      </div>

      {loading && !data && <Spinner />}
      {error && <ErrorState message={error} onRetry={reload} />}
      {data && data.content.length === 0 && (
        <EmptyState icon="👤" title={filtered ? 'Sin resultados' : config.emptyTitle}>
          {filtered ? 'Prueba con otra búsqueda o filtro.' : config.emptyText}
        </EmptyState>
      )}
      {data && data.content.length > 0 && (
        <>
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th scope="col">Nombre</th>
                  <th scope="col">Correo</th>
                  {config.showRole && <th scope="col">Rol</th>}
                  {config.showOrganizer && (
                    <th scope="col" className="hide-md">
                      Organizador
                    </th>
                  )}
                  <th scope="col" className="hide-md">
                    Alta
                  </th>
                  <th scope="col">Activo</th>
                </tr>
              </thead>
              <tbody>
                {data.content.map((row) => {
                  const self = row.id === user.id
                  return (
                    <tr key={row.id} className={row.active ? undefined : 'inactive'}>
                      <td data-label="Nombre">
                        {row.fullName}
                        {self && <span className="badge badge-info inline-badge">Tú</span>}
                        {row.mustChangePassword && (
                          <span className="badge inline-badge" title="Aún no cambia su contraseña temporal">
                            Contraseña temporal
                          </span>
                        )}
                      </td>
                      <td data-label="Correo" className="break">
                        {row.email}
                      </td>
                      {config.showRole && <td data-label="Rol">{ROLE_LABEL[row.role]}</td>}
                      {config.showOrganizer && (
                        <td data-label="Organizador" className="hide-md">
                          {row.organizerName ?? '—'}
                        </td>
                      )}
                      <td data-label="Alta" className="hide-md">
                        {formatDateTime(row.createdAt)}
                      </td>
                      <td data-label="Activo">
                        <Switch
                          checked={row.active}
                          disabled={self || togglingId === row.id}
                          label={
                            self
                              ? 'No puedes desactivar tu propia cuenta'
                              : `${row.active ? 'Desactivar' : 'Activar'} a ${row.fullName}`
                          }
                          onChange={() => toggle(row)}
                        />
                      </td>
                    </tr>
                  )
                })}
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

      {creating && (
        <NewAccountForm
          config={config}
          onClose={() => setCreating(false)}
          onCreated={(res) => {
            setCreating(false)
            setCreated(res)
            reload()
          }}
        />
      )}
      <TemporaryPasswordDialog result={created} onClose={() => setCreated(null)} />
    </div>
  )
}

function NewAccountForm({ config, onClose, onCreated }) {
  const [formError, setFormError] = useState('')
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(accountSchema), mode: 'onTouched' })

  const onSubmit = async (data) => {
    setFormError('')
    try {
      onCreated(await config.api.create(data))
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
      title={config.newLabel}
      onClose={onClose}
      footer={
        <>
          <button type="button" className="btn btn-ghost" onClick={onClose}>
            Cancelar
          </button>
          <button type="submit" form={formId} className="btn btn-primary" disabled={isSubmitting}>
            {isSubmitting ? 'Creando…' : 'Crear cuenta'}
          </button>
        </>
      }
    >
      <form id={formId} onSubmit={handleSubmit(onSubmit)} noValidate>
        <FormAlert>{formError}</FormAlert>
        <div className="form-grid">
          <Field label="Nombre" autoComplete="off" error={errors.firstName?.message} {...register('firstName')} />
          <Field label="Apellidos" autoComplete="off" error={errors.lastName?.message} {...register('lastName')} />
          <div className="span-2">
            <Field
              label="Correo"
              type="email"
              inputMode="email"
              autoComplete="off"
              hint="Será su usuario para entrar"
              error={errors.email?.message}
              {...register('email')}
            />
          </div>
          <Field
            label="Teléfono"
            type="tel"
            inputMode="numeric"
            maxLength={10}
            error={errors.phone?.message}
            {...register('phone')}
          />
        </div>
        <p className="muted small">El sistema genera una contraseña temporal segura que se muestra una sola vez.</p>
      </form>
    </Modal>
  )
}
