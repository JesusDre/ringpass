import api from './client.js'

/** Compra: apartados, pago y órdenes del aficionado. */
export const purchaseApi = {
  hold: (zoneId, quantity) => api.post('/holds', { zoneId, quantity }).then((r) => r.data),
  getHold: (id) => api.get(`/holds/${id}`).then((r) => r.data),
  releaseHold: (id) => api.delete(`/holds/${id}`),
}

export const orderApi = {
  methods: () => api.get('/payment-methods').then((r) => r.data),
  pay: (holdId, data) => api.post(`/holds/${holdId}/checkout`, data).then((r) => r.data),
  mine: () => api.get('/orders/mine').then((r) => r.data),
}

export const ticketApi = {
  mine: () => api.get('/tickets/mine').then((r) => r.data),
}
