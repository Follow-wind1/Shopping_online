<script setup>
import { onMounted, ref } from 'vue'
import { get, toast } from '../api'

const list = ref([])
const titles = ref({})
const loading = ref(false)

function timeText(s) {
  if (!s) return ''
  return String(s).replace('T', ' ').slice(5, 16)
}

async function load() {
  loading.value = true
  try {
    const rows = await get('/api/chat/sessions')
    list.value = rows || []
    const ids = [...new Set(list.value.map(r => r.productId).filter(Boolean))]
    if (ids.length) {
      const prods = await get('/api/product/by-ids?ids=' + ids.join(','))
      const map = {}
      ;(prods || []).forEach(p => { map[p.id] = p.title })
      titles.value = map
    }
  } catch (e) {
    toast(e.message)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="topbar">
    <span class="title">聊天</span>
    <span class="spacer"></span>
    <span class="act" @click="load">刷新</span>
  </div>

  <div v-if="!loading && !list.length" class="empty">还没有会话，在商品详情页点「聊一聊」发起沟通</div>

  <router-link v-for="s in list" :key="s.id" class="row" :to="'/chat/' + s.id">
    <div style="width:44px;height:44px;border-radius:12px;background:#eef1f6;display:flex;align-items:center;justify-content:center;font-size:18px">💬</div>
    <div class="grow">
      <div style="display:flex;justify-content:space-between;gap:8px">
        <strong style="font-size:14px">{{ titles[s.productId] || ('与用户 #' + (s.peerId || '') + ' 的会话') }}</strong>
        <span class="right">{{ timeText(s.lastMessageAt) }}</span>
      </div>
      <div class="right" style="margin-top:2px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">
        {{ s.lastContent || '暂无消息' }}
      </div>
    </div>
  </router-link>
</template>
