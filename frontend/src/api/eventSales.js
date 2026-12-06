import api from './client.js'

export const eventSalesApi = {
  upcoming: (params) => api.get('/admin/ringmatch-events', { params }).then((r) => r.data),
  enable: (data) => api.post('/admin/event-sales', data).then((r) => r.data),
  reassign: (id, data) => api.put(`/admin/event-sales/${id}`, data).then((r) => r.data),
  mine: () => api.get('/organizer/events').then((r) => r.data),
  // Opciones para los selectores
  organizers: () =>
    api.get('/admin/users', { params: { role: 'ORGANIZER', active: true, size: 100 } }).then((r) => r.data.content),
  venues: () => api.get('/admin/venues', { params: { active: true, size: 100 } }).then((r) => r.data.content),
}

/** Configuración de la venta de un evento por su organizador. */
export const salesConfigApi = {
  get: (eventId) => api.get(`/organizer/events/${eventId}/sales`).then((r) => r.data),
  zoneTypes: () => api.get('/organizer/zone-types').then((r) => r.data),
  saveZones: (eventId, zones) => api.put(`/organizer/events/${eventId}/zones`, { zones }).then((r) => r.data),
  saveSettings: (eventId, data) => api.put(`/organizer/events/${eventId}/settings`, data).then((r) => r.data),
  action: (eventId, action) => api.patch(`/organizer/events/${eventId}/status`, { action }).then((r) => r.data),
  saveStaff: (eventId, staffIds) => api.put(`/organizer/events/${eventId}/staff`, { staffIds }).then((r) => r.data),
}
