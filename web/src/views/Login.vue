<template>
  <div style="max-width: 420px; margin: 40px auto">
    <div class="card">
      <h3 style="margin-top: 0">登录</h3>
      <label class="field"><span>用户名</span><input v-model="username" placeholder="请输入用户名" /></label>
      <label class="field"><span>密码</span><input v-model="password" type="password" placeholder="请输入密码" @keyup.enter="submit" /></label>
      <button class="primary" style="width: 100%" :disabled="busy" @click="submit">{{ busy ? '登录中…' : '登录' }}</button>
      <p class="muted" style="margin: 12px 0 0; font-size: 12px">
        没有账号？<router-link to="/register" style="color: var(--brand)">立即注册</router-link>
      </p>
      <p class="muted" style="margin: 8px 0 0; font-size: 12px">演示账号：buyer01 / seller01 / kefu / admin，密码 123456</p>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { login } from '../store'

const username = ref('')
const password = ref('')
const busy = ref(false)
const router = useRouter()
const route = useRoute()

async function submit() {
  if (!username.value || !password.value) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: '请输入用户名与密码' }))
    return
  }
  busy.value = true
  try {
    await login(username.value, password.value)
    router.replace(route.query.redirect || '/')
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  } finally {
    busy.value = false
  }
}
</script>
