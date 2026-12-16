import { api } from './client'

export const expenseApi = {
  getAll: () => api.get('/tour-expenses/all'),
  byPassport: (passportNumber) => api.get(`/tour-expenses/tourist/${encodeURIComponent(passportNumber)}`),
  create: (tourBookingId, data) => api.post('/tour-expenses/save', data, { tourBookingId }),
  remove: (id) => api.del(`/tour-expenses/delete/${id}`),
}
