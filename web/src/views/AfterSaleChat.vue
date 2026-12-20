<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { get } from '../api'
import { isStaff } from '../store'

const route = useRoute()
const id = computed(() => route.params.id)
let version = 0
const ticket = ref(null)
const messages = ref([])
const error = ref('')
const loading = ref(false)

async function load() {
  const current = ++version
  if (!isStaff()) {
    error.value = '仅客服或管理员可以通过工单查看聊天记录'
    return
  }
  loading.value = true
  error.value = ''
  try {
    const caseId = id.value
    const a = await get('/api/aftersale/' + caseId)
    const log = await get('/api/chat/aftersale/' + caseId + '/messages')
    if (current === version) {
      ticket.value = a
      messages.value = log
    }
  } catch (e) {
    if (current === version) error.value = e.message
  } finally {
    if (current === version) loading.value = false
  }
}
watch(id, next => { if (next) load() }, { immediate: true })
</script>

<template>
  <div class="topbar">
    <button class="back" aria-label="返回" @click="$router.back()">‹</button>
    <span class="title">聊天记录</span>
    <span class="spacer"></span>
    <button class="act" :disabled="loading" @click="load">刷新</button>
  </div>
  <div v-if="loading" class="empty">加载中…</div>
  <div v-else-if="error" class="empty">{{ error }}</div>
  <template v-else-if="ticket">
    <div class="card">
      <strong>工单 #{{ id }} · 订单 #{{ ticket.orderId }}</strong>
      <p>仅供售后核实。包含买卖双方在本订单及对应商品下的咨询，按发送时间排列。</p>
    </div>
    <div v-if="!messages.length" class="empty">该交易暂无相关聊天记录</div>
    <article v-for="m in messages" :key="m.id" :class="{ seller: m.senderId === ticket.sellerId }">
      <small>{{ m.senderId === ticket.applicantId ? '买家' : '商家' }} #{{ m.senderId }} · {{ m.sentAt.replace('T', ' ').slice(0, 19) }}</small>
      <div>{{ m.content }}</div>
    </article>
  </template>
</template>

<style scoped>
p, small { color:#626a76; font-size:12px; }
p { margin:4px 0 0; }
article { display:flex; flex-direction:column; align-items:flex-start; margin:16px; }
article div { background:#fff; border-radius:4px 14px 14px; margin-top:4px; padding:10px 14px; max-width:90%;
  white-space:pre-wrap; overflow-wrap:anywhere; }
.seller { align-items:flex-end; }
.seller div { background:#ffeadc; border-radius:14px 4px 14px 14px; }
</style>
