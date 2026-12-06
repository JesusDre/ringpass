const money = new Intl.NumberFormat('es-MX', { style: 'currency', currency: 'MXN' })
const number = new Intl.NumberFormat('es-MX', { maximumFractionDigits: 2 })
const dateTime = new Intl.DateTimeFormat('es-MX', { dateStyle: 'medium', timeStyle: 'short' })

export const formatMoney = (v) => money.format(Number(v ?? 0))
export const formatPercent = (v) => `${number.format(Number(v ?? 0))} %`
/** Fechas del backend (LocalDateTime sin zona, hora de Ciudad de México). */
export const formatDateTime = (v) => (v ? dateTime.format(new Date(v)) : '—')
