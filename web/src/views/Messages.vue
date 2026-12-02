<template>
  <div style="max-width: 760px; margin: 0 auto">
    <div class="card">
      <h2 style="margin-top: 0">消息</h2>
      <div v-if="!sessions.length" class="empty">还没有会话，在商品详情页点「联系卖家」发起沟通</div>
      <div v-for="s in sessions" :key="s.id" class="session" @click="$router.push('/messages/' + s.id)">
        <div class="between">
          <strong>商品 #{{ s.productId || '—' }} <span class="muted" style="font-weight: 400">· 与用户 #{{ s.peerId }}</span></strong>
          <span class="muted" style="font-size: 12px">{{ fmt(s.lastMessageAt) }}</span>
        </div>
        <div class="muted" style="margin-top: 4px">{{ s.lastContent || '暂无消息' }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../api'

const sessions = ref([])
const fmt = (s) => (s ? String(s).replace('T', ' ').slice(5, 16) : '')

onMounted(async () => {
  try {
    sessions.value = await api.get('/api/chat/sessions')
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  }
})
</script>

<style scoped>
.session { border-bottom: 1px solid var(--line); padding: 12px 4px; cursor: pointer; }
.session:hover { background: #fafbff; }
</style>
