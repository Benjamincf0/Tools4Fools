export const API_BASE = '/api'

// Calls a backend endpoint, e.g. apiFetch('/tools'), sending the session cookie.
export function apiFetch(path, options = {}) {
  return fetch(`${API_BASE}${path}`, { credentials: 'same-origin', ...options })
}

// Sends a POST/PUT/PATCH/DELETE request with the CSRF token and an optional JSON body.
export async function apiSend(path, method, body) {
  const csrfResponse = await apiFetch('/auth/csrf')

  if (!csrfResponse.ok) {
    throw new Error('Could not get a CSRF token')
  }

  const csrf = await csrfResponse.json()
  const headers = { [csrf.headerName]: csrf.token }

  if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
  }

  return apiFetch(path, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  })
}

// Returns the response's JSON body, or throws an Error with the backend's error messages.
export async function readJson(response) {
  if (response.ok) {
    return response.status === 204 ? null : response.json()
  }

  let message = `Request failed (${response.status})`

  try {
    const body = await response.json()
    if (body.errors?.length) {
      message = body.errors.join(' ')
    }
  } catch {
    // Body was empty or not JSON, so keep the generic message.
  }

  throw new Error(message)
}
