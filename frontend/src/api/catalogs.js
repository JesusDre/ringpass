import api from './client.js'

/** Cliente CRUD para un catálogo del SuperAdmin (ej. makeCatalogApi('/admin/venues')). */
export function makeCatalogApi(path) {
  return {
    list: (params) => api.get(path, { params }).then((r) => r.data),
    create: (data) => api.post(path, data).then((r) => r.data),
    update: (id, data) => api.put(`${path}/${id}`, data).then((r) => r.data),
    setActive: (id, active) => api.patch(`${path}/${id}/active`, { active }).then((r) => r.data),
    remove: (id) => api.delete(`${path}/${id}`),
  }
}
