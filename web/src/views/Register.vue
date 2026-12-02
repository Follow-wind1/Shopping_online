<template>
  <div style="max-width: 460px; margin: 40px auto">
    <div class="card">
      <h3 style="margin-top: 0">注册</h3>
      <label class="field"><span>用户名（4-20 位字母、数字或下划线）</span><input v-model="form.username" /></label>
      <label class="field"><span>昵称</span><input v-model="form.nickname" /></label>
      <label class="field"><span>手机号</span><input v-model="form.phone" /></label>
      <label class="field"><span>密码</span><input v-model="form.password" type="password" /></label>
      <button class="primary" style="width: 100%" :disabled="busy" @click="submit">{{ busy ? '提交中…' : '注册并登录' }}</button>
      <p class="muted" style="margin: 12px 0 0; font-size: 12px">
        已有账号？<router-link to="/login" style="color: var(--brand)">去登录</router-link>
      </p>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../api'
import { login } from '../store'

const form = reactive({ username: '', nickname: '', phone: '', password: '' })
const busy = ref(false)
const router = useRouter()

async function submit() {
  busy.value = true
  try {
    await api.post('/api/user/auth/register', form)
    await login(form.username, form.password)
    router.replace('/')
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  } finally {
    busy.value = false
  }
}
</script>
