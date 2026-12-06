/**
 * Vista previa de cargos con la misma fórmula que FeeCalculator.java (centavos, redondeo HALF_UP).
 * El cálculo que cuenta es el del backend; esto solo es para mostrar ejemplos.
 */
const toCents = (v) => Math.round(Number(v) * 100)
// Redondeo HALF_UP de una cantidad en centavos con fracción (evita errores de coma flotante).
const roundHalfUp = (cents) => Math.floor(cents + 0.5 + 1e-9)

export function ticketFee(unitPrice, quantity, percent, fixedPerTicket) {
  const subtotal = toCents(unitPrice) * quantity
  const pct = (subtotal * Number(percent)) / 100
  return roundHalfUp(pct + toCents(fixedPerTicket) * quantity) / 100
}

export function donationFee(amount, percent) {
  return roundHalfUp((toCents(amount) * Number(percent)) / 100) / 100
}
