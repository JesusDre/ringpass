import assert from 'node:assert/strict'
import { test } from 'node:test'
import { canAccess, landingFor, ROLE_HOME } from '../src/auth/roles.js'

test('cada sección es solo de su rol', () => {
  assert.equal(canAccess('/admin', 'SUPERADMIN'), true)
  assert.equal(canAccess('/admin/catalogos', 'ORGANIZER'), false)
  assert.equal(canAccess('/organizador/eventos/3', 'ORGANIZER'), true)
  assert.equal(canAccess('/taquilla', 'FAN'), false)
  assert.equal(canAccess('/mis-boletos/5', 'FAN'), true)
  assert.equal(canAccess('/compra/9', 'STAFF'), false)
  assert.equal(canAccess('/eventos/1', 'STAFF'), true)
  assert.equal(canAccess('/administrar', 'FAN'), true) // no confunde prefijos parecidos
})

test('tras iniciar sesión cada rol llega a donde debe', () => {
  assert.equal(landingFor({ role: 'ORGANIZER' }, '/admin'), ROLE_HOME.ORGANIZER)
  assert.equal(landingFor({ role: 'FAN' }, '/eventos/3?x=1'), '/eventos/3?x=1')
  assert.equal(landingFor({ role: 'FAN' }, undefined), '/eventos')
  assert.equal(landingFor({ role: 'STAFF', mustChangePassword: true }, '/taquilla'), '/perfil')
})
