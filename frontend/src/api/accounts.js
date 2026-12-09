import api from './client.js'

/** Cuentas que administra el SuperAdmin. */
export const adminAccountsApi = {
  list: (params) => api.get('/admin/users', { params }).then((r) => r.data),
  create: (data) => api.post('/admin/organizers', data).then((r) => r.data),
  setActive: (id, active) => api.patch(`/admin/users/${id}/active`, { active }).then((r) => r.data),
}

/** Taquilleros del organizador en sesión. */
export const staffApi = {
  list: (params) => api.get('/organizer/staff', { params }).then((r) => r.data),
  create: (data) => api.post('/organizer/staff', data).then((r) => r.data),
  setActive: (id, active) => api.patch(`/organizer/staff/${id}/active`, { active }).then((r) => r.data),
}
