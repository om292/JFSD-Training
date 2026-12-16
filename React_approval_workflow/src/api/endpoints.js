import api from './client.js';

/** Every backend call in one place. Pages never build URLs themselves. */
export const auth = {
  csrf: () => api.get('/auth/csrf'),                 // writes the XSRF-TOKEN cookie
  login: (email, password) => api.post('/auth/login', { email, password }),
  logout: () => api.post('/auth/logout'),
  me: () => api.get('/users/me'),
};

export const requests = {
  // params: { q, status, priority, category, page, size, sort } -> ?q=..&status=PENDING,ESCALATED
  search: (params) => api.get('/requests', { params, paramsSerializer: { indexes: null } }),
  summary: () => api.get('/requests/summary'),
  get: (id) => api.get(`/requests/${id}`),
  create: (body) => api.post('/requests', body),
  submit: (id) => api.post(`/requests/${id}/submit`),
  approve: (id, reason) => api.post(`/requests/${id}/approve`, reason ? { reason } : {}),
  reject: (id, reason) => api.post(`/requests/${id}/reject`, { reason }),
  close: (id) => api.post(`/requests/${id}/close`),
  archive: (id) => api.post(`/requests/${id}/archive`),
  remove: (id) => api.delete(`/requests/${id}`),
};
