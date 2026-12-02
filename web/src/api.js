const BASE = import.meta.env.VITE_API_BASE || ''

export function token() {
  return localStorage.getItem('token') || ''
}

export function setToken(t) {
  if (t) localStorage.setItem('token', t)
  else localStorage.removeItem('token')
}

function headers(extra) {
  const h = { 'Content-Type': 'application/json' }
  const t = token()
  if (t) h.Authorization = 'Bearer ' + t
  return Object.assign(h, extra || {})
}

async function handle(res) {
  const text = await res.text()
  let data = {}
  try { data = text ? JSON.parse(text) : {} } catch (e) { data = { code: -1, message: text } }
  if (data.code === 401) {
    setToken('')
    location.hash = '#/login'
    throw new Error('登录已过期，请重新登录')
  }
  if (data.code !== 0) {
    throw new Error(data.message || '请求失败')
  }
  return data.data
}

export const api = {
  get(path) { return fetch(BASE + path, { headers: headers() }).then(handle) },
  post(path, body) {
    return fetch(BASE + path, { method: 'POST', headers: headers(), body: JSON.stringify(body || {}) }).then(handle)
  },
  put(path, body) {
    return fetch(BASE + path, { method: 'PUT', headers: headers(), body: JSON.stringify(body || {}) }).then(handle)
  },
  del(path) { return fetch(BASE + path, { method: 'DELETE', headers: headers() }).then(handle) }
}
