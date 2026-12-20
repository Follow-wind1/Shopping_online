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

async function fetchWithTimeout(url, options = {}, timeoutMs = 15000) {
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), timeoutMs)
  try {
    return await fetch(url, { ...options, signal: controller.signal })
  } catch (e) {
    if (e?.name === 'AbortError') {
      throw new Error('连接超时，请检查网络和服务器地址')
    }
    throw e
  } finally {
    clearTimeout(timer)
  }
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

export async function get(path, options = {}) {
  return handle(await fetchWithTimeout(getApiBase() + path, { headers: headers(false) }, options.timeoutMs))
}

export async function post(path, body, options = {}) {
  return handle(await fetchWithTimeout(getApiBase() + path, {
    method: 'POST',
    headers: { ...headers(), ...(options.headers || {}) },
    body: body === undefined ? '{}' : JSON.stringify(body)
  }, options.timeoutMs))
}

export async function put(path, body) {
  return handle(await fetchWithTimeout(getApiBase() + path, {
    method: 'PUT',
    headers: headers(),
    body: body === undefined ? '{}' : JSON.stringify(body)
  }))
}

export async function del(path) {
  return handle(await fetchWithTimeout(getApiBase() + path, { method: 'DELETE', headers: headers(false) }))
}

/**
 * 上传前把图片压到最长边 1600px、JPEG 0.82。
 * 手机相册动辄 3~8MB，压缩后一般 150~400KB，热点上传也快。
 * 非图片、已经是小图、浏览器不支持 canvas 时原样返回。
 */
export async function compressImage(file, maxSide = 1600, quality = 0.82) {
  try {
    if (!file.type || !file.type.startsWith('image/')) return file
    if (file.type === 'image/gif') return file
    if (file.size <= 600 * 1024) return file
    const bmp = await new Promise((resolve, reject) => {
      const img = new Image()
      const url = URL.createObjectURL(file)
      img.onload = () => { URL.revokeObjectURL(url); resolve(img) }
      img.onerror = () => { URL.revokeObjectURL(url); reject(new Error('图片读取失败')) }
      img.src = url
    })
    const scale = Math.min(1, maxSide / Math.max(bmp.width, bmp.height))
    const w = Math.round(bmp.width * scale)
    const h = Math.round(bmp.height * scale)
    const canvas = document.createElement('canvas')
    canvas.width = w
    canvas.height = h
    const ctx = canvas.getContext('2d')
    ctx.drawImage(bmp, 0, 0, w, h)
    const blob = await new Promise(r => canvas.toBlob(r, 'image/jpeg', quality))
    if (!blob || blob.size >= file.size) return file
    const name = (file.name || 'image').replace(/\.[^.]+$/, '') + '.jpg'
    return new File([blob], name, { type: 'image/jpeg' })
  } catch (e) {
    return file
  }
}

export async function submitEvidence(orderId, type, reason, images) {
  const data = new FormData()
  data.append('orderId', orderId)
  data.append('type', type)
  data.append('reason', reason)
  for (const file of images) data.append('images', file)
  return handle(await fetchWithTimeout(getApiBase() + '/api/aftersale', {
    method: 'POST', headers: headers(false), body: data
  }, 90000))
}

// 凭证需要登录。用本地对象地址预览，令牌不出现在图片 URL 中。
export async function evidenceBlob(id, position) {
  const resp = await fetchWithTimeout(getApiBase() + '/api/aftersale/' + id + '/images/' + position, {
    headers: headers(false), cache: 'no-store'
  }, 30000)
  if (!resp.ok || !/^image\/(png|jpeg)/i.test(resp.headers.get('Content-Type') || '')) {
    await handle(resp)
    throw new Error('无法读取图片')
  }
  return resp.blob()
}

/** 上传商品图片或视频，返回可直接访问的地址。 */
export async function upload(file) {
  const fd = new FormData()
  fd.append('file', file)
  const resp = await fetchWithTimeout(getApiBase() + '/api/product/upload', {
    method: 'POST',
    headers: headers(false),
    body: fd
  }, 90000)
  const data = await handle(resp)
  return data.url
}

export function toast(msg) {
  window.dispatchEvent(new CustomEvent('app-toast', { detail: msg }))
}
