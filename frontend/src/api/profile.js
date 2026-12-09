import api from './client.js'

export const profileApi = {
  update: (data) => api.put('/me', data).then((r) => r.data),
  changePassword: (data) => api.put('/me/password', data).then((r) => r.data),
}
