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
