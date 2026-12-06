import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { errorMessage, fieldErrors } from '../api/client.js'
import { profileApi } from '../api/profile.js'
import { useAuth } from '../auth/authContext.js'
import { ROLE_LABEL } from '../auth/roles.js'
import Field from '../components/Field.jsx'
import FormAlert from '../components/FormAlert.jsx'
import PasswordChecklist from '../components/PasswordChecklist.jsx'
import PasswordField from '../components/PasswordField.jsx'
import { useToast } from '../components/toastContext.js'
import { passwordChangeSchema, profileSchema } from '../utils/schemas.js'

/** Aplica al formulario los errores por campo del backend; devuelve true si había alguno. */
function applyFieldErrors(error, setError) {
  const fields = fieldErrors(error)
  Object.entries(fields).forEach(([name, message]) => setError(name, { message }))
  return Object.keys(fields).length > 0
}

function PersonalData() {
  const { user, updateUser } = useAuth()
  const toast = useToast()
  const [formError, setFormError] = useState('')
  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting, isDirty },
  } = useForm({
    resolver: zodResolver(profileSchema),
    mode: 'onTouched',
    defaultValues: { firstName: user.firstName, lastName: user.lastName, phone: user.phone ?? '' },
  })

  const onSubmit = async (data) => {
    setFormError('')
    try {
      const updated = await profileApi.update(data)
      updateUser(updated)
      reset({ firstName: updated.firstName, lastName: updated.lastName, phone: updated.phone ?? '' })
      toast.success('Guardamos tus datos.')
    } catch (e) {
      if (!applyFieldErrors(e, setError)) setFormError(errorMessage(e))
    }
  }

  return (
    <section className="card" aria-labelledby="datos-title">
      <h2 id="datos-title">Datos personales</h2>
      <form onSubmit={handleSubmit(onSubmit)} noValidate>
        <FormAlert>{formError}</FormAlert>
        <div className="form-row">
          <Field label="Nombre" autoComplete="given-name" error={errors.firstName?.message} {...register('firstName')} />
          <Field label="Apellidos" autoComplete="family-name" error={errors.lastName?.message} {...register('lastName')} />
        </div>
        <Field
          label="Teléfono"
          type="tel"
          autoComplete="tel-national"
          inputMode="numeric"
          maxLength={10}
          hint="10 dígitos, sin espacios"
          error={errors.phone?.message}
          {...register('phone')}
        />
        <Field label="Correo" value={user.email} readOnly disabled hint="Es tu usuario de acceso; no se puede cambiar." />
        <button type="submit" className="btn btn-primary" disabled={isSubmitting || !isDirty}>
          {isSubmitting ? 'Guardando…' : 'Guardar cambios'}
        </button>
      </form>
    </section>
  )
}

function ChangePassword() {
  const { replaceSession } = useAuth()
  const toast = useToast()
  const [formError, setFormError] = useState('')
  const {
    register,
    handleSubmit,
    reset,
    control,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(passwordChangeSchema), mode: 'onTouched' })
  const newPassword = useWatch({ control, name: 'newPassword', defaultValue: '' })

  const onSubmit = async ({ currentPassword, newPassword: next }) => {
    setFormError('')
    try {
      const session = await profileApi.changePassword({ currentPassword, newPassword: next })
      replaceSession(session)
      reset({ currentPassword: '', newPassword: '', confirm: '' })
      toast.success('Cambiamos tu contraseña. Cerramos tu sesión en los demás dispositivos.')
    } catch (e) {
      if (!applyFieldErrors(e, setError)) setFormError(errorMessage(e))
    }
  }

  return (
    <section className="card" aria-labelledby="pass-title">
      <h2 id="pass-title">Cambiar contraseña</h2>
      <p className="muted">Al cambiarla se cerrará tu sesión en los demás dispositivos.</p>
      <form onSubmit={handleSubmit(onSubmit)} noValidate>
        <FormAlert>{formError}</FormAlert>
        <PasswordField
          label="Contraseña actual"
          autoComplete="current-password"
          error={errors.currentPassword?.message}
          {...register('currentPassword')}
        />
        <PasswordField
          label="Nueva contraseña"
          autoComplete="new-password"
          describedBy="reglas-nueva"
          error={errors.newPassword?.message}
          {...register('newPassword')}
        />
        <PasswordChecklist id="reglas-nueva" value={newPassword} />
        <PasswordField
          label="Confirma la nueva contraseña"
          autoComplete="new-password"
          error={errors.confirm?.message}
          {...register('confirm')}
        />
        <button type="submit" className="btn btn-primary" disabled={isSubmitting}>
          {isSubmitting ? 'Cambiando…' : 'Cambiar contraseña'}
        </button>
      </form>
    </section>
  )
}

export default function Profile() {
  const { user } = useAuth()
  const initials = `${user.firstName[0] ?? ''}${user.lastName[0] ?? ''}`.toUpperCase()
  return (
    <>
      <header className="profile-header">
        <div className="avatar" aria-hidden="true">{initials}</div>
        <div>
          <h1>{user.fullName}</h1>
          <p>
            {user.email} · <span className="badge">{ROLE_LABEL[user.role]}</span>
          </p>
        </div>
      </header>
      {user.mustChangePassword && (
        <div className="notice" role="alert">
          <strong>Cambia tu contraseña temporal.</strong> Tu cuenta se creó con una contraseña temporal; elige una
          nueva para poder usar el resto de RingPass.
        </div>
      )}
      <div className="profile-grid">
        <PersonalData />
        <ChangePassword />
      </div>
    </>
  )
}
