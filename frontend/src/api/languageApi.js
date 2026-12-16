import { api } from './client'

export const languageApi = {
  getAll: () => api.get('/languages/all'),
  getUnused: () => api.get('/languages/unused'),
  getById: (id) => api.get(`/languages/${id}`),
  create: (data) => api.post('/languages/save', data),
  update: (id, data) => api.put(`/languages/update/${id}`, data),
  remove: (id) => api.del(`/languages/delete/${id}`),
}
