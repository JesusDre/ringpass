import assert from 'node:assert/strict'
import { test } from 'node:test'
import { accountSchema, PASSWORD_RULES, registerSchema } from '../src/utils/schemas.js'

const valido = { firstName: 'Ana', lastName: 'López Pérez', email: 'ana@correo.mx', phone: '7771234567', password: 'Segura123!', confirm: 'Segura123!' }

test('registro válido', () => {
  assert.equal(registerSchema.safeParse(valido).success, true)
})

test('reglas de contraseña iguales al backend', () => {
  const ok = (p) => PASSWORD_RULES.every((r) => r.test(p))
  assert.equal(ok('Segura123!'), true)
  assert.equal(ok('segura123!'), false) // sin mayúscula
  assert.equal(ok('Segura1234'), false) // sin símbolo
  assert.equal(ok('Seg1!'), false) // corta
})

test('errores en español por campo', () => {
  const r = registerSchema.safeParse({ ...valido, phone: '123', confirm: 'Otra123!' })
  const msgs = Object.fromEntries(r.error.issues.map((i) => [i.path[0], i.message]))
  assert.equal(msgs.phone, 'El teléfono debe tener 10 dígitos')
  assert.equal(msgs.confirm, 'Las contraseñas no coinciden')
})

test('alta de cuentas no pide contraseña', () => {
  assert.equal(accountSchema.safeParse({ firstName: 'Tomás', lastName: 'García', email: 't@x.mx', phone: '7770000000' }).success, true)
})
