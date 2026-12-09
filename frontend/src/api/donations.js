import api from './client.js'

export const donationApi = {
  forEvent: (eventId) => api.get(`/events/${eventId}/donations`).then((r) => r.data),
  donate: (data) => api.post('/donations', data).then((r) => r.data),
  mine: () => api.get('/donations/mine').then((r) => r.data),
  balances: () => api.get('/admin/fighters/balances').then((r) => r.data),
  payouts: () => api.get('/admin/payouts').then((r) => r.data),
  registerPayout: (data) => api.post('/admin/payouts', data).then((r) => r.data),
}
