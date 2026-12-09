const money = new Intl.NumberFormat('es-MX', { style: 'currency', currency: 'MXN' })
const number = new Intl.NumberFormat('es-MX', { maximumFractionDigits: 2 })
const dateTime = new Intl.DateTimeFormat('es-MX', { dateStyle: 'medium', timeStyle: 'short' })
const longDate = new Intl.DateTimeFormat('es-MX', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })
const time = new Intl.DateTimeFormat('es-MX', { hour: 'numeric', minute: '2-digit' })

export const formatMoney = (v) => money.format(Number(v ?? 0))
export const formatPercent = (v) => `${number.format(Number(v ?? 0))} %`
/** Fechas del backend (LocalDateTime sin zona, hora de Ciudad de México). */
export const formatDateTime = (v) => (v ? dateTime.format(new Date(v)) : '—')
export const formatLongDate = (v) => (v ? longDate.format(new Date(v)) : '—')
export const formatTime = (v) => (v ? time.format(new Date(v)) : '')
/** Día y mes abreviados para la "fecha calendario" de las tarjetas. */
export const dateParts = (v) => {
  const d = new Date(v)
  return {
    day: d.getDate(),
    month: d.toLocaleDateString('es-MX', { month: 'short' }).replace('.', ''),
  }
}
