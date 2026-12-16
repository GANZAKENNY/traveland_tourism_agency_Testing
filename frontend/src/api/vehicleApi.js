import { api } from './client'

export const vehicleApi = {
  getAll: () => api.get('/vehicles/all'),
  getFree: () => api.get('/vehicles/free'),
  getById: (id) => api.get(`/vehicles/${id}`),
  create: (data) => api.post('/vehicles/save', data),
  update: (id, data) => api.put(`/vehicles/update/${id}`, data),
  remove: (id) => api.del(`/vehicles/delete/${id}`),
}
