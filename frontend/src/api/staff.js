import api from './client.js'

export const staffAccessApi = {
  events: () => api.get('/staff/events').then((r) => r.data),
  validate: (eventId, qr) => api.post('/staff/validate', { eventId, qr }).then((r) => r.data),
}
