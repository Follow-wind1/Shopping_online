<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { get, post, toast } from '../api'
import { state } from '../store'

const route = useRoute()
const router = useRouter()
const id = route.params.id
const session = ref(null)
const messages = ref([])
const text = ref('')
const box = ref(null)

const myId = computed(() => state.user && state.user.id)

function timeText(s) {
  if (!s) return ''
  return String(s).replace('T', ' ').slice(5, 16)
}

async function load() {
  try {
    const list = await get('/api/chat/sessions')
    session.value = (list || []).find(s => String(s.id) === String(id)) || null
    messages.value = await get(`/api/chat/sessions/${id}/messages`) || []
    await nextTick()
    if (box.value) box.value.scrollTop = box.value.scrollHeight
  } catch (e) {
    toast(e.message)
  }
}

async function send() {
  const t = text.value.trim()
  if (!t) return
  text.value = ''
  try {
    await post(`/api/chat/sessions/${id}/messages`, { content: t })
    await load()
  } catch (e) {
    toast(e.message)
  }
}

onMounted(load)
</script>

<template>
  <div class="topbar">
    <span class="back" @click="router.back()">‹</span>
    <span class="title">{{ (session && session.productTitle) || '聊天' }}</span>
    <span class="spacer"></span>
    <router-link v-if="session && session.productId" class="act" :to="'/p/' + session.productId">看商品</router-link>
  </div>

  <div ref="box" style="height:calc(100vh - 118px);overflow-y:auto">
    <div class="chat-body">
      <div v-if="!messages.length" class="empty">还没有消息，打个招呼吧</div>
      <div
        v-for="m in messages"
        :key="m.id"
        class="bubble"
        :class="{ mine: m.mine || m.senderId === myId }"
      >
        {{ m.content }}
        <span class="time">{{ timeText(m.sentAt) }}</span>
      </div>
    </div>
  </div>

  <div class="chat-input">
    <input v-model="text" placeholder="说点什么…" @keyup.enter="send" />
    <button class="btn primary sm" @click="send">发送</button>
  </div>
</template>
