import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { errorMessage } from '../api/client.js'
import { useAuth } from '../auth/authContext.js'
import { landingFor } from '../auth/roles.js'
import AuthShell from '../components/AuthShell.jsx'
import Field from '../components/Field.jsx'
import FormAlert from '../components/FormAlert.jsx'
import PasswordField from '../components/PasswordField.jsx'
import { useToast } from '../components/toastContext.js'
import { loginSchema } from '../utils/schemas.js'

export default function Login() {
  const { login, status, user } = useAuth()
  const toast = useToast()
  const navigate = useNavigate()
  const location = useLocation()
  const from = location.state?.from
  const [formError, setFormError] = useState('')
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({ resolver: zodResolver(loginSchema), mode: 'onTouched' })

  if (status === 'authenticated') return <Navigate to={landingFor(user, from)} replace />

  const onSubmit = async (data) => {
    setFormError('')
    try {
      const user = await login(data)
      toast.success(`¡Hola, ${user.firstName}!`)
      navigate(landingFor(user, from), { replace: true })
    } catch (e) {
      setFormError(errorMessage(e))
    }
  }

  return (
    <AuthShell
      title="Inicia sesión"
      subtitle="Compra boletos y apoya a tus peleadores."
      footer={
        <>
          ¿No tienes cuenta? <Link to="/registro">Crea una gratis</Link>
        </>
      }
    >
      <form onSubmit={handleSubmit(onSubmit)} noValidate>
        <FormAlert>{formError}</FormAlert>
        <Field
          label="Correo"
          type="email"
          autoComplete="email"
          inputMode="email"
          error={errors.email?.message}
          {...register('email')}
        />
        <PasswordField
          label="Contraseña"
          autoComplete="current-password"
          error={errors.password?.message}
          {...register('password')}
        />
        <button type="submit" className="btn btn-primary btn-block" disabled={isSubmitting}>
          {isSubmitting ? 'Entrando…' : 'Entrar'}
        </button>
      </form>
    </AuthShell>
  )
}
