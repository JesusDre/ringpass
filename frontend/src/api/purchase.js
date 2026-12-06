import api from './client.js'

/** Compra: apartados, pago y órdenes del aficionado. */
export const purchaseApi = {
  hold: (zoneId, quantity) => api.post('/holds', { zoneId, quantity }).then((r) => r.data),
  getHold: (id) => api.get(`/holds/${id}`).then((r) => r.data),
  releaseHold: (id) => api.delete(`/holds/${id}`),
}
