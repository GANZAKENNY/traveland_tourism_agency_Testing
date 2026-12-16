import { api, request } from './client'

export const authApi = {
  register: (data) => request('/auth/register', { method: 'POST', body: data, auth: false }),
  login: (data) => request('/auth/login', { method: 'POST', body: data, auth: false }),
  me: () => api.get('/auth/me'),
  logout: () => api.post('/auth/logout'),
}
