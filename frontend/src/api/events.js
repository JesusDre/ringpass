import api from './client.js'

/** Catálogo público de eventos (no requiere sesión). */
export const eventsApi = {
  list: (params) => api.get('/events', { params }).then((r) => r.data),
  states: () => api.get('/events/states').then((r) => r.data),
  detail: (id) => api.get(`/events/${id}`).then((r) => r.data),
}
