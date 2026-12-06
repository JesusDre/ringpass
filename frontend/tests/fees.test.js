// Pruebas del frontend con el corredor integrado de Node (sin dependencias extra): npm test
import assert from 'node:assert/strict'
import { test } from 'node:test'
import { donationFee, ticketFee } from '../src/utils/fees.js'

// Mismos casos que FeeCalculatorTest.java: la vista previa debe coincidir con el backend.
test('cargo de boletos igual que el backend', () => {
  const casos = [
    ['350.00', 2, '8', '10', 76.0],
    ['250.00', 1, '0', '0', 0],
    ['199.99', 3, '7.5', '0', 45.0],
    ['100.00', 1, '0.5', '0', 0.5],
    ['333.33', 1, '10', '0', 33.33],
    ['0.10', 1, '5', '0', 0.01],
    ['500.00', 10, '30', '200', 3500.0],
  ]
  for (const [precio, cantidad, pct, fijo, esperado] of casos) {
    assert.equal(ticketFee(precio, cantidad, pct, fijo), esperado, `${cantidad} × ${precio}`)
  }
})

test('comisión de donaciones igual que el backend', () => {
  assert.equal(donationFee('100.00', '0'), 0)
  assert.equal(donationFee('100.00', '5'), 5)
  assert.equal(donationFee('55.55', '3'), 1.67)
  assert.equal(donationFee('20.00', '2.5'), 0.5)
})
