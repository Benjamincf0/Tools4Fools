export const API_BASE = '/api'

// Calls a backend endpoint, e.g. apiFetch('/tools'), sending the session cookie.
export function apiFetch(path, options = {}) {
  return fetch(`${API_BASE}${path}`, { credentials: 'same-origin', ...options })
}
