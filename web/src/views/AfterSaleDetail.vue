<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { evidenceBlob, get, mediaUrl } from '../api'
import { isStaff, state } from '../store'
import CaseActions from '../components/CaseActions.vue'

const route = useRoute()
const ticket = ref(null)
const order = ref(null)
const error = ref('')
const photos = ref([])
const zoom = ref('')
const loading = ref(false)
const role = computed(() => {
  if (isStaff() && route.query.role === 'staff') return 'staff'
  if (ticket.value?.sellerId === state.user?.id) return 'seller'
  if (ticket.value?.applicantId === state.user?.id) return 'mine'
  return 'staff'
})
let version = 0
function release() {
  zoom.value = ''
  for (const url of photos.value) if (url) URL.revokeObjectURL(url)
  photos.value = []
}

async function load() {
  const current = ++version
  release()
  error.value = ''
  loading.value = true
  try {
    const a = await get('/api/aftersale/' + route.params.id)
    const o = await get('/api/order/' + a.orderId)
    if (version !== current) return
    ticket.value = a
    order.value = o
    photos.value = Array(a.imageCount).fill(null)
    photos.value.forEach(async (_, index) => {
      try {
        const blob = await evidenceBlob(a.id, index)
        if (current === version) photos.value[index] = URL.createObjectURL(blob)
      } catch {
        if (current === version) photos.value[index] = ''
      }
    })
  } catch (e) {
    error.value = e.message
  } finally {
    if (version === current) loading.value = false
  }
}

function time(value) {
  return value ? String(value).replace('T', ' ').slice(0, 16) : '—'
}

watch(() => route.params.id, () => {
  if (route.params.id) load()
}, { immediate: true })
onBeforeUnmount(() => { version++; release() })
</script>

<template>
  <div class="topbar">
    <button class="back" aria-label="返回" @click="$router.back()">‹</button>
    <span class="title">售后详情</span>
    <span class="spacer"></span>
    <button class="act" @click="load">刷新</button>
  </div>
  <div v-if="loading" class="empty">加载中…</div>
  <div v-else-if="error" class="empty">{{ error }} <button @click="load">重试</button></div>
  <template v-else-if="ticket && order">
    <section class="card">
      <header><strong>{{ ticket.statusName }}</strong><span>工单 #{{ ticket.id }} · {{ ticket.typeName }}</span></header>
      <p class="meta">{{ time(ticket.createdAt) }} 提交</p>
      <p class="reason">{{ ticket.reason }}</p>
      <div v-if="photos.length" class="photos">
        <button v-for="(url, index) in photos" :key="index" :disabled="url === null" @click="url ? zoom = url : load()">
          <img v-if="url" :src="url" :alt="'查看凭证 ' + (index + 1)">
          <span v-else>{{ url === null ? '加载中…' : '点击重试' }}</span>
        </button>
      </div>
      <p v-else class="meta">历史工单未附图片</p>
      <p v-if="ticket.remark">客服说明　{{ ticket.remark }}</p>
      <dl v-if="ticket.returnTrackingNo">
        <dt>退货单号</dt><dd>{{ ticket.returnTrackingNo }}</dd>
        <dt>提交时间</dt><dd>{{ time(ticket.returnedAt) }}</dd>
        <template v-if="ticket.receivedAt"><dt>卖家签收</dt><dd>{{ time(ticket.receivedAt) }}</dd></template>
      </dl>
    </section>
    <section class="card">
      <header><h3>订单信息</h3><span>{{ order.statusName }}</span></header>
      <div v-for="item in order.items" :key="item.productId" class="item">
        <img v-if="item.coverUrl" :src="mediaUrl(item.coverUrl)" alt="">
        <div>{{ item.productName }}<div class="meta">¥{{ item.price }} × {{ item.quantity }}</div></div>
      </div>
      <dl>
        <dt>订单编号</dt><dd>{{ order.orderNo }}</dd>
        <dt>买卖双方</dt><dd>买家 #{{ ticket.applicantId }}　商家 #{{ ticket.sellerId }}</dd>
        <dt>下单时间</dt><dd>{{ time(order.createdAt) }}</dd>
        <dt>订单金额</dt><dd>¥{{ order.totalAmount }} · {{ order.payment?.statusName || order.statusName }}</dd>
        <template v-if="order.paidAt"><dt>付款时间</dt><dd>{{ time(order.paidAt) }}</dd></template>
        <template v-if="order.shippedAt"><dt>发货时间</dt><dd>{{ time(order.shippedAt) }}</dd></template>
        <template v-if="order.trackingNo"><dt>发货单号</dt><dd>{{ order.company }} {{ order.trackingNo }}</dd></template>
        <template v-if="order.finishedAt"><dt>买家收货</dt><dd>{{ time(order.finishedAt) }}</dd></template>
        <template v-if="order.remark"><dt>订单备注</dt><dd>{{ order.remark }}</dd></template>
      </dl>
      <router-link v-if="isStaff()" :to="'/aftersale/' + ticket.id + '/chat'" class="btn ghost block">查看聊天记录</router-link>
      <router-link v-else :to="'/order/' + ticket.orderId" class="btn ghost block">查看订单</router-link>
      <CaseActions :ticket="ticket" :role="role" @updated="load" />
    </section>
  </template>
  <button v-if="zoom" class="zoom" aria-label="收起大图" @click="zoom = ''">
    <img :src="zoom" alt="售后凭证大图">
    <span>点击收起</span>
  </button>
</template>

<style scoped>
section { overflow-wrap:anywhere; }
header { display:flex; justify-content:space-between; align-items:center; gap:8px; }
header strong { font-size:18px; color:#be4217; }
header span, .meta { font-size:12px; color:#626a76; }
p { margin:8px 0; }
.reason { white-space:pre-wrap; }
.photos { display:grid; grid-template-columns:repeat(4, 1fr); gap:8px; }
.photos button { padding:0; aspect-ratio:1; background:var(--bg); border-radius:8px; overflow:hidden; font-size:12px; }
.photos img { width:100%; height:100%; object-fit:cover; }
.zoom { background:#101218f2; position:fixed; inset:0; width:100%; height:100%; z-index:70; display:grid; place-items:center; }
.zoom img { max-height:85vh; object-fit:contain; }
.zoom span { color:white; position:absolute; bottom:6vh; }
.item { display:flex; gap:10px; align-items:center; padding:6px 0 12px; border-bottom:1px solid var(--line); }
.item img { width:52px; height:52px; border-radius:8px; object-fit:cover; }
dl { display:grid; grid-template-columns:70px 1fr; gap:7px; font-size:13px; }
dt { color:#626a76; }
dd { margin:0; }
</style>
