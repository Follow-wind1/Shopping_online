import { reactive } from 'vue'
import { api, setToken, token } from './api'

export const state = reactive({
  user: null,
  ready: false
})

export async function loadMe() {
  if (!token()) { state.ready = true; return }
  try {
    state.user = await api.get('/api/user/auth/me')
  } catch (e) {
    state.user = null
  } finally {
    state.ready = true
  }
}

export async function login(username, password) {
  const r = await api.post('/api/user/auth/login', { username, password })
  setToken(r.token)
  state.user = r.user
  return r
}

export async function bootstrap() {
  if (import.meta.env.DEV) {
    const m = location.search.match(/[?&]demo=([^:&]+):([^&]+)/)
    if (m) {
      try {
        await login(decodeURIComponent(m[1]), decodeURIComponent(m[2]))
      } catch (e) {
        /* 演示账号登录失败时保持未登录 */
      }
      history.replaceState(null, '', location.pathname + location.hash)
      state.ready = true
      return
    }
  }
  await loadMe()
}

export function logout() {
  setToken('')
  state.user = null
  location.hash = '#/'
}

export function roleName(role) {
  return ['普通用户', '企业卖家', '平台客服', '平台管理员'][role] || '未知'
}
