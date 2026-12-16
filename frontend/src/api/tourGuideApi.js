import { api } from './client'

export const tourGuideApi = {
  getAll: () => api.get('/tour-guides/all'),
  getById: (id) => api.get(`/tour-guides/${id}`),
  byLanguage: (name) => api.get('/tour-guides/by-language', { name }),
  create: (data) => api.post('/tour-guides/save', data),
  update: (id, data) => api.put(`/tour-guides/update/${id}`, data),
  addLanguage: (guideId, languageId) => api.put(`/tour-guides/${guideId}/languages/${languageId}`),
  changeVehicle: (guideId, fleetNumber) => api.patch(`/tour-guides/${guideId}/vehicle`, { fleetNumber }),
  remove: (id) => api.del(`/tour-guides/delete/${id}`),
}
