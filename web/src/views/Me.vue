<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { state, roleName, logout, isStaff, isAdmin } from '../store'

const router = useRouter()
const user = computed(() => state.user)

const orderEntries = [
  { t: '待付款', s: 0, ico: '💰' },
  { t: '待发货', s: 1, ico: '📦' },
  { t: '待收货', s: 2, ico: '🚚' },
  { t: '待评价', s: 3, ico: '✍️' }
]

const tools = [
  { t: '我的喜欢', ico: '❤️', to: '/favorites' },
  { t: '申请成为企业卖家', ico: '🏢', to: '/seller-apply' },
  { t: '个人信息设置', ico: '⚙️', to: '/profile' },
  { t: '售后与纠纷', ico: '🛠', to: '/aftersale' }
]

function go(to) {
  if (to === '/server') {
    router.push(to)
    return
  }
  if (!user.value) {
    router.push({ path: '/login', query: { redirect: to } })
    return
  }
  router.push(to)
}

function orders(status) {
  go(`/orders?role=buy&status=${status}`)
}

function switchAccount() {
  logout()
  router.push('/login')
}
</script>

<template>
  <div class="topbar">
    <span class="title">我的</span>
  </div>

  <div class="card" style="display:flex;gap:12px;align-items:center">
    <div style="width:52px;height:52px;border-radius:26px;background:linear-gradient(135deg,#ffd9c9,#ffb59b);display:flex;align-items:center;justify-content:center;font-size:20px">
      {{ user ? (user.nickname || user.username || '我').slice(0, 1) : '👤' }}
    </div>
    <div class="grow" style="flex:1">
      <div style="font-size:16px;font-weight:700">{{ user ? (user.nickname || user.username) : '未登录' }}</div>
      <div class="right" style="font-size:12px;color:#8d949f;margin-top:2px">
        <template v-if="user">{{ roleName(user.role) }}<span v-if="user.phone"> · {{ user.phone }}</span></template>
        <template v-else>登录后可下单、出售与聊天</template>
      </div>
    </div>
    <router-link v-if="!user" class="btn primary sm" to="/login">去登录</router-link>
  </div>

  <div class="card">
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:10px">
      <h3 style="margin:0">我的订单</h3>
      <span class="right" style="font-size:12px;color:#8d949f" @click="go('/orders?role=buy')">全部订单 ›</span>
    </div>
    <div style="display:grid;grid-template-columns:repeat(4,1fr);gap:6px">
      <button v-for="e in orderEntries" :key="e.t" style="display:flex;flex-direction:column;gap:4px;align-items:center;padding:6px 0" @click="orders(e.s)">
        <span style="font-size:20px">{{ e.ico }}</span>
        <span style="font-size:12px;color:#4a5058">{{ e.t }}</span>
      </button>
    </div>
  </div>

  <div class="card" style="padding:0">
    <button v-for="t in tools" :key="t.t" class="row" style="width:100%;text-align:left" @click="go(t.to)">
      <span style="font-size:18px">{{ t.ico }}</span>
      <span class="grow">{{ t.t }}</span>
      <span class="right">›</span>
    </button>
    <button v-if="isStaff()" class="row" style="width:100%;text-align:left" @click="go('/aftersale')">
      <span style="font-size:18px">🧾</span>
      <span class="grow">售后工作台</span>
      <span class="right">›</span>
    </button>
    <button v-if="isAdmin()" class="row" style="width:100%;text-align:left" @click="go('/admin')">
      <span style="font-size:18px">🛡</span>
      <span class="grow">管理台</span>
      <span class="right">›</span>
    </button>
    <button class="row" style="width:100%;text-align:left" @click="go('/server')">
      <span style="font-size:18px">🌐</span>
      <span class="grow">服务器地址</span>
      <span class="right">›</span>
    </button>
    <button class="row" style="width:100%;text-align:left" @click="go('/software')">
      <span style="font-size:18px">📄</span>
      <span class="grow">软件说明</span>
      <span class="right">›</span>
    </button>
  </div>

  <div class="card" style="padding:0">
    <button v-if="user" class="row" style="width:100%;text-align:left" @click="switchAccount">
      <span style="font-size:18px">🔁</span>
      <span class="grow">切换账号</span>
      <span class="right">›</span>
    </button>
    <button v-else class="row" style="width:100%;text-align:left" @click="go('/login')">
      <span style="font-size:18px">🔑</span>
      <span class="grow">登录 / 注册</span>
      <span class="right">›</span>
    </button>
  </div>
</template>
