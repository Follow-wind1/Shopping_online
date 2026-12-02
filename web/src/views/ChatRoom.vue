<template>
  <div style="max-width: 760px; margin: 0 auto">
    <div class="card chatcard">
      <div class="between" style="border-bottom: 1px solid var(--line); padding-bottom: 10px">
        <div>
          <strong>商品 #{{ session.productId || '—' }}</strong>
          <div class="muted" style="font-size: 12px">与用户 #{{ session.peerId }} 的沟通</div>
          <router-link v-if="session.productId" :to="'/product/' + session.productId" style="color: var(--brand); font-size: 12px">查看商品</router-link>
        </div>
        <button class="ghost" @click="$router.push('/messages')">返回列表</button>
      </div>

      <div class="messages">
        <div v-if="!messages.length" class="empty">还没有消息，发送第一条吧</div>
        <div v-for="m in messages" :key="m.id" class="msg" :class="{ mine: m.mine }">
          <div class="bubble">{{ m.content }}</div>
          <div class="muted time">{{ fmt(m.sentAt) }}</div>
        </div>
      </div>

      <div class="row sendbar">
        <input v-model="draft" placeholder="输入消息，回车发送" @keyup.enter="send" />
        <button class="primary" @click="send">发送</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '../api'

const route = useRoute()
const messages = ref([])
const session = ref({})
const draft = ref('')
const fmt = (s) => (s ? String(s).replace('T', ' ').slice(5, 16) : '')

async function load() {
  const rows = await api.get('/api/chat/sessions')
  session.value = (rows || []).find((s) => String(s.id) === String(route.params.id)) || {}
  messages.value = await api.get('/api/chat/sessions/' + route.params.id + '/messages')
}

async function send() {
  if (!draft.value.trim()) return
  try {
    await api.post('/api/chat/sessions/' + route.params.id + '/messages', { content: draft.value.trim() })
    draft.value = ''
    messages.value = await api.get('/api/chat/sessions/' + route.params.id + '/messages')
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  }
}

onMounted(load)
</script>

<style scoped>
.chatcard { display: flex; flex-direction: column; min-height: 520px; }
.messages { flex: 1; overflow-y: auto; padding: 14px 2px; max-height: 420px; }
.msg { display: flex; flex-direction: column; align-items: flex-start; margin-bottom: 12px; }
.msg.mine { align-items: flex-end; }
.bubble { background: #f1f3f8; padding: 9px 12px; border-radius: 10px; max-width: 72%; line-height: 1.5; }
.msg.mine .bubble { background: #e6efff; }
.time { font-size: 11px; margin-top: 3px; }
.sendbar { gap: 10px; border-top: 1px solid var(--line); padding-top: 12px; }
</style>
