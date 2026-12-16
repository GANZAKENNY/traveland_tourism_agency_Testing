// Shared fetch wrapper: adds the JWT, parses JSON or text, and normalises errors.
const BASE_URL = import.meta.env.VITE_API_URL ?? '/api'
const TOKEN_KEY = 'tta_auth'

let unauthorizedHandler = null

export class ApiError extends Error {
  constructor(status, message, errors = {}) {
    super(message)
    this.status = status
    this.errors = errors
  }
}

export function onUnauthorized(handler) {
  unauthorizedHandler = handler
}

export function getStoredAuth() {
  try {
    return JSON.parse(localStorage.getItem(TOKEN_KEY))
  } catch {
    return null
  }
}

export function storeAuth(auth) {
  if (auth) localStorage.setItem(TOKEN_KEY, JSON.stringify(auth))
  else localStorage.removeItem(TOKEN_KEY)
}

function buildUrl(path, params) {
  const url = BASE_URL + path
  if (!params) return url
  const query = new URLSearchParams()
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') query.append(k, v)
  })
  const qs = query.toString()
  return qs ? `${url}?${qs}` : url
}

export async function request(path, { method = 'GET', body, params, auth = true } = {}) {
  const headers = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const stored = getStoredAuth()
  if (auth && stored?.token) headers.Authorization = `Bearer ${stored.token}`

  let response
  try {
    response = await fetch(buildUrl(path, params), {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw new ApiError(0, 'Cannot reach the server. Check that the backend is running.')
  }

  const text = await response.text()
  let data = text
  try {
    data = text ? JSON.parse(text) : null
  } catch {
    /* plain-text response */
  }

  if (!response.ok) {
    if (response.status === 401 && auth && unauthorizedHandler) unauthorizedHandler()
    const message =
      (typeof data === 'string' && data) || data?.message || response.statusText || 'Request failed'
    throw new ApiError(response.status, message, data?.errors ?? {})
  }
  return data
}

export const api = {
  get: (path, params) => request(path, { params }),
  post: (path, body, params) => request(path, { method: 'POST', body, params }),
  put: (path, body, params) => request(path, { method: 'PUT', body, params }),
  patch: (path, params) => request(path, { method: 'PATCH', params }),
  del: (path) => request(path, { method: 'DELETE' }),
}
