// 统一的后端访问封装：解包 {code,message,data}，401 自动回登录页
// 服务器地址优先级：本机设置（localStorage）> 打包时的 VITE_API_BASE > 同源
const BUILD_BASE = import.meta.env.VITE_API_BASE || ''
const BASE_KEY = 'apiBase'
const TOKEN_KEY = 'token'

export function getApiBase() {
  return (localStorage.getItem(BASE_KEY) || BUILD_BASE).replace(/\/+$/, '')
}

export function setApiBase(url) {
  const v = (url || '').trim().replace(/\/+$/, '')
  if (v) localStorage.setItem(BASE_KEY, v)
  else localStorage.removeItem(BASE_KEY)
}

/** 探测某个地址是否是可用的后端（/api/product/list 能返回 code=0） */
export async function pingApi(base) {
  const url = (base || '').replace(/\/+$/, '') + '/api/product/list?page=1&size=1'
  const ctrl = new AbortController()
  const timer = setTimeout(() => ctrl.abort(), 4000)
  try {
    const resp = await fetch(url, { signal: ctrl.signal })
    const body = await resp.json()
    return body && body.code === 0
  } catch (e) {
    return false
  } finally {
    clearTimeout(timer)
  }
}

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
  return getApiBase() + u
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
  return handle(await fetch(getApiBase() + path, { headers: headers(false) }))
}

export async function post(path, body) {
  return handle(await fetch(getApiBase() + path, {
    method: 'POST',
    headers: headers(),
    body: body === undefined ? '{}' : JSON.stringify(body)
  }))
}

export async function put(path, body) {
  return handle(await fetch(getApiBase() + path, {
    method: 'PUT',
    headers: headers(),
    body: body === undefined ? '{}' : JSON.stringify(body)
  }))
}

export async function del(path) {
  return handle(await fetch(getApiBase() + path, { method: 'DELETE', headers: headers(false) }))
}

/** 上传图片或视频，返回可直接访问的地址 */
export async function upload(file) {
  const fd = new FormData()
  fd.append('file', file)
  const resp = await fetch(getApiBase() + '/api/product/upload', {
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
