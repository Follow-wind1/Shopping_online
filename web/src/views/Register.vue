<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { register } from '../store'
import { toast } from '../api'

const router = useRouter()
const form = reactive({ username: '', password: '', confirm: '', nickname: '', phone: '' })
const busy = ref(false)

async function submit() {
  if (!/^[a-zA-Z0-9_]{4,20}$/.test(form.username)) {
    toast('用户名需 4~20 位字母、数字或下划线')
    return
  }
  if (form.password.length < 6) {
    toast('密码至少 6 位')
    return
  }
  if (form.password !== form.confirm) {
    toast('两次输入的密码不一致')
    return
  }
  busy.value = true
  try {
    await register({
      username: form.username.trim(),
      password: form.password,
      nickname: form.nickname.trim() || undefined,
      phone: form.phone.trim() || undefined
    })
    toast('注册成功')
    router.replace('/me')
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
      <span class="title">注册</span>
    </div>

    <div class="page">
      <h2 style="margin:18px 0 4px;font-size:24px">创建账号</h2>
      <p style="color:#8d949f;margin:0 0 22px">注册后即可买卖二手商品</p>

      <div class="field">
        <label>用户名</label>
        <input v-model="form.username" placeholder="4~20 位字母、数字或下划线" autocomplete="username" />
      </div>
      <div class="field">
        <label>密码</label>
        <input v-model="form.password" type="password" placeholder="至少 6 位" autocomplete="new-password" />
      </div>
      <div class="field">
        <label>确认密码</label>
        <input v-model="form.confirm" type="password" placeholder="再输入一次密码" autocomplete="new-password" />
      </div>
      <div class="field">
        <label>昵称（选填）</label>
        <input v-model="form.nickname" placeholder="展示给其他用户的名字" />
      </div>
      <div class="field">
        <label>手机号（选填）</label>
        <input v-model="form.phone" placeholder="用于卖家联系你" />
      </div>

      <button class="btn primary block" :disabled="busy" style="height:46px;margin-top:8px" @click="submit">
        {{ busy ? '提交中…' : '注册并登录' }}
      </button>
    </div>
  </div>
</template>
