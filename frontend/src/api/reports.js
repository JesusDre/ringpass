import api from './client.js'

/** Descarga un archivo protegido (con el token) y lo guarda con su nombre. */
async function download(url, filename) {
  const r = await api.get(url, { responseType: 'blob' })
  const href = URL.createObjectURL(r.data)
  const a = document.createElement('a')
  a.href = href
  a.download = filename
  document.body.appendChild(a)
  a.click()
  a.remove()
  URL.revokeObjectURL(href)
}

export const reportApi = {
  event: (eventId) => api.get(`/organizer/events/${eventId}/report`).then((r) => r.data),
  eventCsv: (eventId) => download(`/organizer/events/${eventId}/report.csv`, `reporte-evento-${eventId}.csv`),
  dashboard: () => api.get('/admin/dashboard').then((r) => r.data),
  dashboardCsv: () => download('/admin/dashboard/events.csv', 'ventas-por-evento.csv'),
}
