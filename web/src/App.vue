<template>
  <div>
    <header class="topbar">
      <div class="wrap between" style="padding: 10px 16px">
        <div class="row">
          <router-link to="/" class="brand">二手交易平台</router-link>
          <span class="muted sub-title" style="font-size: 12px">支持订单溯源的二手交易</span>
        </div>
        <nav class="row nav" style="gap: 14px">
          <router-link to="/">首页</router-link>
          <router-link v-if="state.user" to="/orders">我的订单</router-link>
          <router-link v-if="state.user" to="/seller">卖家中心</router-link>
          <router-link v-if="state.user" to="/messages">消息</router-link>
          <router-link v-if="isStaff" to="/aftersale">售后工作台</router-link>
          <router-link v-if="isAdmin" to="/admin">管理台</router-link>
          <template v-if="state.user">
            <router-link to="/profile" class="row" style="gap: 6px">
              <span class="tag">{{ roleName(state.user.role) }}</span>
              <span>{{ state.user.nickname || state.user.username }}</span>
            </router-link>
            <button class="ghost" @click="logout">退出</button>
          </template>
          <template v-else>
            <router-link to="/login"><button class="ghost">登录</button></router-link>
            <router-link to="/register"><button class="primary">注册</button></router-link>
          </template>
        </nav>
      </div>
    </header>

    <main class="wrap">
      <router-view v-if="state.ready" />
      <div v-else class="empty">加载中…</div>
    </main>

    <footer class="wrap muted" style="padding: 28px 16px; font-size: 12px">
      二手交易平台 · 微服务演示环境（用户 / 商品 / 订单 / 支付 / 物流 / 售后 / 聊天）
    </footer>

    <div v-if="toast" class="toast">{{ toast }}</div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { state, logout, roleName } from './store'

const toast = ref('')
const isStaff = computed(() => state.user && (state.user.role === 2 || state.user.role === 3))
const isAdmin = computed(() => state.user && state.user.role === 3)

onMounted(() => {
  window.addEventListener('app-toast', (e) => {
    toast.value = e.detail
    setTimeout(() => { toast.value = '' }, 2200)
  })
})
</script>

<style scoped>
.topbar { background: #fff; border-bottom: 1px solid var(--line); position: sticky; top: 0; z-index: 10; }
.brand { font-weight: 700; font-size: 16px; color: var(--brand); }
nav a { color: var(--muted); }
nav a.router-link-active { color: var(--text); font-weight: 600; }
</style>
