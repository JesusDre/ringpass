import { z } from 'zod'

// Mismas reglas que los DTO del backend (AuthDtos.java).
const NAME = /^[\p{L}][\p{L} .'-]*$/u

export const PASSWORD_RULES = [
  { id: 'len', label: 'De 8 a 72 caracteres', test: (v) => v.length >= 8 && v.length <= 72 },
  { id: 'upper', label: 'Una mayúscula', test: (v) => /[A-ZÁÉÍÓÚÑ]/.test(v) },
  { id: 'lower', label: 'Una minúscula', test: (v) => /[a-záéíóúñ]/.test(v) },
  { id: 'digit', label: 'Un número', test: (v) => /\d/.test(v) },
  { id: 'symbol', label: 'Un símbolo (ej. ! # $ .)', test: (v) => /[^\p{L}\d\s]/u.test(v) },
]

const password = z
  .string()
  .refine((v) => PASSWORD_RULES.every((r) => r.test(v)), 'La contraseña no cumple los requisitos')

export const loginSchema = z.object({
  email: z.string().trim().min(1, 'Escribe tu correo').email('Escribe un correo válido'),
  password: z.string().min(1, 'Escribe tu contraseña'),
})

export const registerSchema = z
  .object({
    firstName: z
      .string()
      .trim()
      .min(2, 'El nombre debe tener al menos 2 letras')
      .max(80, 'El nombre es demasiado largo')
      .regex(NAME, 'El nombre solo puede llevar letras'),
    lastName: z
      .string()
      .trim()
      .min(2, 'Los apellidos deben tener al menos 2 letras')
      .max(100, 'Los apellidos son demasiado largos')
      .regex(NAME, 'Los apellidos solo pueden llevar letras'),
    email: z.string().trim().min(1, 'Escribe tu correo').email('Escribe un correo válido').max(120),
    phone: z.string().trim().regex(/^\d{10}$/, 'El teléfono debe tener 10 dígitos'),
    password,
    confirm: z.string().min(1, 'Confirma tu contraseña'),
  })
  .refine((d) => d.password === d.confirm, { path: ['confirm'], message: 'Las contraseñas no coinciden' })

const firstName = z
  .string()
  .trim()
  .min(2, 'El nombre debe tener al menos 2 letras')
  .max(80, 'El nombre es demasiado largo')
  .regex(NAME, 'El nombre solo puede llevar letras')
const lastName = z
  .string()
  .trim()
  .min(2, 'Los apellidos deben tener al menos 2 letras')
  .max(100, 'Los apellidos son demasiado largos')
  .regex(NAME, 'Los apellidos solo pueden llevar letras')
const phone = z.string().trim().regex(/^\d{10}$/, 'El teléfono debe tener 10 dígitos')

export const profileSchema = z.object({ firstName, lastName, phone })

export const passwordChangeSchema = z
  .object({
    currentPassword: z.string().min(1, 'Escribe tu contraseña actual'),
    newPassword: password,
    confirm: z.string().min(1, 'Confirma la nueva contraseña'),
  })
  .refine((d) => d.newPassword === d.confirm, { path: ['confirm'], message: 'Las contraseñas no coinciden' })
  .refine((d) => d.newPassword !== d.currentPassword, {
    path: ['newPassword'],
    message: 'La nueva contraseña debe ser distinta a la actual',
  })

/** Alta de organizador o taquillero (la contraseña la genera el sistema). */
export const accountSchema = z.object({
  firstName,
  lastName,
  email: z.string().trim().min(1, 'Escribe el correo').email('Escribe un correo válido').max(120),
  phone,
})
