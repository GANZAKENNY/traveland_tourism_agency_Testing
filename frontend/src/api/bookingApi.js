import { api } from './client'

export const BOOKING_STATUSES = ['BOOKED', 'PAID', 'CONDUCTED', 'CANCELLED']

// mirrors the allowed transitions enforced by TourBookingService
export const NEXT_STATUSES = {
  BOOKED: ['PAID', 'CANCELLED'],
  PAID: ['CONDUCTED', 'CANCELLED'],
  CONDUCTED: [],
  CANCELLED: [],
}

export const bookingApi = {
  getAll: () => api.get('/tour-bookings/all'),
  getById: (id) => api.get(`/tour-bookings/${id}`),
  page: ({ page, size, sort }) => api.get('/tour-bookings/page', { page, size, sort }),
  byStatus: (status) => api.get('/tour-bookings/by-status', { status }),
  between: (start, end) => api.get('/tour-bookings/between', { start, end }),
  statsByStatus: () => api.get('/tour-bookings/stats/by-status'),
  create: (data) => api.post('/tour-bookings/save', data),
  update: (id, data) => api.put(`/tour-bookings/update/${id}`, data),
  changeStatus: (id, status) => api.patch(`/tour-bookings/${id}/status`, { status }),
  cancelDay: (tourGuideId, date) => api.patch('/tour-bookings/cancel-day', { tourGuideId, date }),
  remove: (id) => api.del(`/tour-bookings/delete/${id}`),
}
