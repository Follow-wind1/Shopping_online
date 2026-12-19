import { reactive } from 'vue'
import { get, post, setToken, getToken } from './api'

export const state = reactive({
  user: null,
  ready: false
})

export const ROLE_NAMES = ['普通用户', '企业卖家', '平台客服', '平台管理员']

export function roleName(role) {
  return ROLE_NAMES[role] ?? '普通用户'
}

export async function loadMe() {
  if (!getToken()) {
    state.user = null
    state.ready = true
    return null
  }
  try {
    state.user = await get('/api/user/auth/me', { timeoutMs: 4000 })
  } catch (e) {
    // A network failure must not erase a valid session. The user can open the
    // server settings page, change the address, and retry after reconnecting.
    state.user = null
  }
  state.ready = true
  return state.user
}

export async function login(username, password) {
  const r = await post('/api/user/auth/login', { username, password })
  setToken(r.token)
  state.user = r.user
  state.ready = true
  return r.user
}

export async function register(form) {
  const r = await post('/api/user/auth/register', form)
  setToken(r.token)
  state.user = r.user
  state.ready = true
  return r.user
}

export function logout() {
  setToken('')
  state.user = null
}

/** 启动时先确定登录态，避免路由守卫误判 */
let bootstrapPromise

export function bootstrap() {
  if (!bootstrapPromise) {
    bootstrapPromise = bootstrapOnce()
  }
  return bootstrapPromise
}

async function bootstrapOnce() {
  if (import.meta.env.DEV) {
    const m = location.search.match(/[?&]demo=([^:&]+):([^&]+)/)
    if (m) {
      try {
        await login(decodeURIComponent(m[1]), decodeURIComponent(m[2]))
      } catch (e) {
        /* 演示登录失败时按未登录处理 */
      }
      history.replaceState(null, '', location.pathname + location.hash)
      state.ready = true
      return
    }
  }
  await loadMe()
}

export function isStaff() {
  return state.user && (state.user.role === 2 || state.user.role === 3)
}

export function isAdmin() {
  return state.user && state.user.role === 3
}
