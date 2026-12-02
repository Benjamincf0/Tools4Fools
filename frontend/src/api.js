export const API_BASE = '/api'

// Calls a backend endpoint, e.g. apiFetch('/tools'), sending the session cookie.
export function apiFetch(path, options = {}) {
  return fetch(`${API_BASE}${path}`, { credentials: 'same-origin', ...options })
}

// An error with the messages the backend sent back, ready to show to the user.
// error.message joins them; error.messages keeps them separate for a list.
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

// Returns the response's JSON body, or throws an ApiError with the backend's error messages.
export async function readJson(response) {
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

// Sends a POST/PUT/PATCH/DELETE request with the CSRF token and an optional JSON body.
// Spring Security rejects these without a token, so a fresh one is fetched first
// (login rotates it, so it can't be cached).
export async function apiSend(path, method, body) {
  const headers = await csrfHeaders()

  if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
  }

  return apiFetch(path, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  })
}

// POSTs a FormData body, e.g. a file upload, with the CSRF token. No Content-Type is set:
// the browser adds multipart/form-data with the boundary it chose.
export async function apiSendForm(path, formData) {
  return apiFetch(path, { method: 'POST', headers: await csrfHeaders(), body: formData })
}

async function csrfHeaders() {
  const csrf = await readJson(await apiFetch('/auth/csrf'))
  return { [csrf.headerName]: csrf.token }
}

// Turns a network failure (backend not running) into the same kind of error as a failed request.
async function request(send) {
  let response
  try {
    response = await send()
  } catch (error) {
    if (error instanceof ApiError) throw error
    throw new ApiError(0, ['Unable to reach the server. Please try again.'])
  }
  return readJson(response)
}

// GET a backend endpoint and return its JSON body.
export function apiGet(path) {
  return request(() => apiFetch(path))
}

// POST JSON to a backend endpoint and return its JSON body.
export function apiPost(path, body) {
  return request(() => apiSend(path, 'POST', body))
}

// PUT JSON to a backend endpoint and return its JSON body.
export function apiPut(path, body) {
  return request(() => apiSend(path, 'PUT', body))
}

// DELETE a backend resource. Returns the JSON body, or null for 204 No Content.
export function apiDelete(path) {
  return request(() => apiSend(path, 'DELETE'))
}
