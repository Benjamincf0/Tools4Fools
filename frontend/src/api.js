export const API_BASE = '/api'

// Calls a backend endpoint, e.g. apiFetch('/tools'), sending the session cookie.
export function apiFetch(path, options = {}) {
  return fetch(`${API_BASE}${path}`, { credentials: 'same-origin', ...options })
}

// An error with the messages the backend sent back, ready to show to the user.
export class ApiError extends Error {
  constructor(status, messages) {
    super(messages.join(' '))
    this.status = status
    this.messages = messages
  }
}

const STATUS_MESSAGES = {
  401: 'Your session has expired. Please log in again.',
  403: 'You do not have permission to do this.',
}

async function readJson(response) {
  if (response.ok) {
    return response.status === 204 ? null : response.json()
  }
  // The backend sends {errors: [...]}; fall back to a generic message when it doesn't.
  const body = await response.json().catch(() => null)
  const messages = body?.errors?.length
    ? body.errors
    : [STATUS_MESSAGES[response.status] ?? `Request failed (${response.status}).`]
  throw new ApiError(response.status, messages)
}

async function send(path, options) {
  let response
  try {
    response = await apiFetch(path, options)
  } catch {
    throw new ApiError(0, ['Unable to reach the server. Please try again.'])
  }
  return readJson(response)
}

// GET a backend endpoint and return its JSON body.
export function apiGet(path) {
  return send(path)
}

// POST JSON to a backend endpoint. Spring Security rejects POSTs without a CSRF token,
// so a fresh one is fetched first (login rotates it, so it can't be cached).
export async function apiPost(path, body) {
  const csrf = await apiGet('/auth/csrf')
  return send(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', [csrf.headerName]: csrf.token },
    body: JSON.stringify(body),
  })
}
