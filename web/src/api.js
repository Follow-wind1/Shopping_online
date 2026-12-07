// 统一的后端访问封装：解包 {code,message,data}，401 自动回登录页
const BASE = import.meta.env.VITE_API_BASE || ''
const TOKEN_KEY = 'token'

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || ''
}

export function setToken(t) {
  if (t) localStorage.setItem(TOKEN_KEY, t)
  else localStorage.removeItem(TOKEN_KEY)
}

/** 把后端返回的相对地址补全：/uploads/** 走后端，/demo/** 是内置示例图 */
export function mediaUrl(u) {
  if (!u) return ''
  if (u.startsWith('http')) return u
  if (u.startsWith('/demo/')) return u
  return BASE + u
}

async function handle(resp) {
  const text = await resp.text()
  let body
  try {
    body = text ? JSON.parse(text) : {}
  } catch (e) {
    throw new Error('服务返回异常：' + text.slice(0, 80))
  }
  if (body.code === 401) {
    setToken('')
    if (!location.hash.startsWith('#/login')) location.hash = '#/login'
    throw new Error(body.message || '请先登录')
  }
  if (body.code !== 0) throw new Error(body.message || '请求失败')
  return body.data
}

function headers(json = true) {
  const h = {}
  if (json) h['Content-Type'] = 'application/json'
  const t = getToken()
  if (t) h.Authorization = 'Bearer ' + t
  return h
}

export async function get(path) {
  return handle(await fetch(BASE + path, { headers: headers(false) }))
}

export async function post(path, body) {
  return handle(await fetch(BASE + path, {
    method: 'POST',
    headers: headers(),
    body: body === undefined ? '{}' : JSON.stringify(body)
  }))
}

export async function put(path, body) {
  return handle(await fetch(BASE + path, {
    method: 'PUT',
    headers: headers(),
    body: body === undefined ? '{}' : JSON.stringify(body)
  }))
}

export async function del(path) {
  return handle(await fetch(BASE + path, { method: 'DELETE', headers: headers(false) }))
}

/** 上传图片或视频，返回可直接访问的地址 */
export async function upload(file) {
  const fd = new FormData()
  fd.append('file', file)
  const resp = await fetch(BASE + '/api/product/upload', {
    method: 'POST',
    headers: headers(false),
    body: fd
  })
  const data = await handle(resp)
  return data.url
}

export function toast(msg) {
  window.dispatchEvent(new CustomEvent('app-toast', { detail: msg }))
}
