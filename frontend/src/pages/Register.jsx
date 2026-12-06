import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { errorMessage, fieldErrors } from '../api/client.js'
import { useAuth } from '../auth/authContext.js'
import AuthShell from '../components/AuthShell.jsx'
import Field from '../components/Field.jsx'
import FormAlert from '../components/FormAlert.jsx'
import PasswordChecklist from '../components/PasswordChecklist.jsx'
import PasswordField from '../components/PasswordField.jsx'
import { useToast } from '../components/toastContext.js'
import { registerSchema } from '../utils/schemas.js'

export default function Register() {
  const { register: signUp, status } = useAuth()
  const toast = useToast()
  const navigate = useNavigate()
  const [formError, setFormError] = useState('')
  const {
    register,
    handleSubmit,
    control,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(registerSchema), mode: 'onTouched' })
  const password = useWatch({ control, name: 'password', defaultValue: '' })

  // Ya con sesión (o justo al terminar el registro) se va a Eventos.
  if (status === 'authenticated') return <Navigate to="/eventos" replace />

  const onSubmit = async ({ confirm: _confirm, ...data }) => {
    setFormError('')
    try {
      const user = await signUp(data)
      toast.success(`¡Bienvenido a RingPass, ${user.firstName}!`)
      navigate('/eventos', { replace: true })
    } catch (e) {
      const fields = fieldErrors(e)
      Object.entries(fields).forEach(([name, message]) => setError(name, { message }))
      if (!Object.keys(fields).length) setFormError(errorMessage(e))
    }
  }

  return (
    <AuthShell
      title="Crea tu cuenta"
      subtitle="Solo te pedimos lo necesario para enviarte tus boletos."
      footer={
        <>
          ¿Ya tienes cuenta? <Link to="/login">Inicia sesión</Link>
        </>
      }
    >
      <form onSubmit={handleSubmit(onSubmit)} noValidate>
        <FormAlert>{formError}</FormAlert>
        <div className="form-row">
          <Field label="Nombre" autoComplete="given-name" error={errors.firstName?.message} {...register('firstName')} />
          <Field label="Apellidos" autoComplete="family-name" error={errors.lastName?.message} {...register('lastName')} />
        </div>
        <Field
          label="Correo"
          type="email"
          autoComplete="email"
          inputMode="email"
          error={errors.email?.message}
          {...register('email')}
        />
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
        <PasswordField
          label="Contraseña"
          autoComplete="new-password"
          describedBy="reglas-contrasena"
          error={errors.password?.message}
          {...register('password')}
        />
        <PasswordChecklist id="reglas-contrasena" value={password} />
        <PasswordField
          label="Confirma tu contraseña"
          autoComplete="new-password"
          error={errors.confirm?.message}
          {...register('confirm')}
        />
        <button type="submit" className="btn btn-primary btn-block" disabled={isSubmitting}>
          {isSubmitting ? 'Creando cuenta…' : 'Crear cuenta'}
        </button>
      </form>
    </AuthShell>
  )
}
