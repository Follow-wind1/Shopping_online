<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { login } from '../store'
import { toast } from '../api'

const route = useRoute()
const router = useRouter()
const form = reactive({ username: '', password: '' })
const busy = ref(false)

const demo = [
  { u: 'buyer01', t: '买家' },
  { u: 'seller01', t: '卖家' },
  { u: 'kefu', t: '客服' },
  { u: 'admin', t: '管理员' }
]

function fill(u) {
  form.username = u
  form.password = '123456'
}

async function submit() {
  if (!form.username || !form.password) {
    toast('请输入用户名与密码')
    return
  }
  busy.value = true
  try {
    await login(form.username.trim(), form.password)
    const to = route.query.redirect || '/me'
    router.replace(to)
  } catch (e) {
    toast(e.message)
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <div class="shell no-tab" style="background:#fff;min-height:100vh">
    <div class="topbar">
      <span class="back" @click="$router.back()">‹</span>
      <span class="title">登录</span>
    </div>

    <div class="page">
      <h2 style="margin:18px 0 4px;font-size:24px">欢迎回来</h2>
      <p style="color:#8d949f;margin:0 0 22px">登录后可购买、出售与聊天</p>

      <div class="field">
        <label>用户名</label>
        <input v-model="form.username" placeholder="请输入用户名" autocomplete="username" />
      </div>
      <div class="field">
        <label>密码</label>
        <input v-model="form.password" type="password" placeholder="请输入密码" autocomplete="current-password" @keyup.enter="submit" />
      </div>

      <button class="btn primary block" :disabled="busy" style="height:46px;margin-top:8px" @click="submit">
        {{ busy ? '登录中…' : '登录' }}
      </button>

      <p style="text-align:center;margin-top:16px;color:#8d949f">
        还没有账号？<router-link to="/register" style="color:#ff5a2d">立即注册</router-link>
      </p>

      <p style="text-align:center;margin-top:12px;font-size:12px">
        <router-link to="/server" style="color:#8d949f">打不开、连不上？点这里设置服务器地址</router-link>
      </p>

      <div style="margin-top:26px">
        <div style="color:#8d949f;font-size:12px;margin-bottom:8px">演示账号（密码均为 123456）</div>
        <div style="display:flex;flex-wrap:wrap;gap:8px">
          <button v-for="d in demo" :key="d.u" class="chip" @click="fill(d.u)">{{ d.t }} {{ d.u }}</button>
        </div>
      </div>
    </div>
  </div>
</template>
