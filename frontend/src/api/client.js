const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api';

export function getStoredToken() {
  return localStorage.getItem('debugdna_token');
}

export function setStoredToken(token) {
  if (token) {
    localStorage.setItem('debugdna_token', token);
  } else {
    localStorage.removeItem('debugdna_token');
  }
}

async function request(path, options = {}) {
  const token = getStoredToken();
  const headers = {
    'Content-Type': 'application/json',
    ...(options.headers || {})
  };
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const res = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers
  });

  if (res.status === 204) {
    return null;
  }

  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    const message = data.message || data.error || `Request failed (${res.status})`;
    const err = new Error(message);
    err.status = res.status;
    err.fieldErrors = data.fieldErrors;
    throw err;
  }
  return data;
}

export const api = {
  register: (body) => request('/auth/register', { method: 'POST', body: JSON.stringify(body) }),
  login: (body) => request('/auth/login', { method: 'POST', body: JSON.stringify(body) }),
  me: () => request('/auth/me'),
  updateProfile: (body) => request('/auth/profile', { method: 'PUT', body: JSON.stringify(body) }),
  analyzeCode: (body) => request('/submissions/analyze', { method: 'POST', body: JSON.stringify(body) }),
  getSubmissions: (category) =>
    request(`/submissions${category && category !== 'ALL' ? `?category=${encodeURIComponent(category)}` : ''}`),
  getSubmission: (id) => request(`/submissions/${id}`),
  deleteSubmission: (id) => request(`/submissions/${id}`, { method: 'DELETE' }),
  getAnalytics: () => request('/analytics/summary')
};
