import api from './client.js'

export const feesApi = {
  overview: () => api.get('/admin/fees').then((r) => r.data),
  create: (data) => api.post('/admin/fees', data).then((r) => r.data),
  remove: (id) => api.delete(`/admin/fees/${id}`),
}
