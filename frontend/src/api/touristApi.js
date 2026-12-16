import { api } from './client'

export const touristApi = {
  getAll: () => api.get('/tourists/all'),
  getById: (id) => api.get(`/tourists/${id}`),
  byNationality: (nationality) => api.get('/tourists/by-nationality', { nationality }),
  ofTourGuide: (tourGuideId) => api.get(`/tourists/of-tour-guide/${tourGuideId}`),
  create: (data) => api.post('/tourists/save', data),
  update: (id, data) => api.put(`/tourists/update/${id}`, data),
  remove: (id) => api.del(`/tourists/delete/${id}`),
}
