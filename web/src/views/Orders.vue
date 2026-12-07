<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { get, toast } from '../api'

const route = useRoute()
const router = useRouter()
const role = ref(route.query.role === 'sell' ? 'sell' : 'buy')
const status = ref(route.query.status !== undefined ? Number(route.query.status) : -1)
const list = ref([])
const loading = ref(false)

const statuses = [
  { v: -1, t: '全部' },
  { v: 0, t: '待付款' },
  { v: 1, t: '待发货' },
  { v: 2, t: '待收货' },
  { v: 3, t: '已完成' },
  { v: 5, t: '售后中' }
]

const statusText = { 0: '待付款', 1: '待发货', 2: '待收货', 3: '已完成', 4: '已撤销', 5: '售后中', 6: '已退款' }
const statusClass = { 0: 'warn', 1: 'brand', 2: 'brand', 3: 'trace', 5: 'warn' }

const query = computed(() => ({ role: role.value, status: status.value }))

async function load() {
  loading.value = true
  try {
    const q = status.value >= 0 ? '?status=' + status.value : ''
    const path = role.value === 'buy' ? '/api/order/buyer' + q : '/api/order/seller' + q
    list.value = await get(path)
  } catch (e) {
    toast(e.message)
  } finally {
    loading.value = false
  }
}

function switchRole(r) {
  role.value = r
  router.replace({ path: '/orders', query: { role: r, status: status.value } })
  load()
}

function switchStatus(s) {
  status.value = s
  router.replace({ path: '/orders', query: { role: role.value, status: s } })
  load()
}

watch(() => route.query, () => {
  if (route.query.role) role.value = route.query.role
  if (route.query.status !== undefined) status.value = Number(route.query.status)
  load()
})

onMounted(load)
</script>

<template>
  <div class="topbar">
    <span class="back" @click="router.back()">‹</span>
    <span class="title">我的订单</span>
  </div>

  <div class="filters" style="gap:6px">
    <button class="chip" :class="{ on: role === 'buy' }" @click="switchRole('buy')">买到的</button>
    <button class="chip" :class="{ on: role === 'sell' }" @click="switchRole('sell')">卖出的</button>
  </div>

  <div class="chips" style="padding-top:4px;padding-bottom:6px">
    <button v-for="s in statuses" :key="s.v" class="chip" :class="{ on: status === s.v }" @click="switchStatus(s.v)">{{ s.t }}</button>
  </div>

  <div v-if="!loading && !list.length" class="empty">暂无订单</div>

  <router-link v-for="o in list" :key="o.id" class="card" style="display:block" :to="'/order/' + o.id">
    <div style="display:flex;justify-content:space-between;align-items:center">
      <span style="font-size:12px;color:#8d949f">{{ o.orderNo }}</span>
      <span class="tag" :class="statusClass[o.status]">{{ statusText[o.status] || '未知' }}</span>
    </div>
    <div v-for="it in (o.items || []).slice(0, 2)" :key="it.id" style="display:flex;gap:10px;margin-top:10px;align-items:center">
      <div style="width:56px;height:56px;border-radius:8px;background:#eef1f6;overflow:hidden;flex:0 0 56px">
        <img v-if="it.coverUrl" :src="it.coverUrl" style="width:100%;height:100%;object-fit:cover" />
      </div>
      <div style="flex:1;min-width:0">
        <div style="font-size:13px;line-height:1.35;height:36px;overflow:hidden">{{ it.productName }}</div>
        <div style="color:#8d949f;font-size:12px">¥{{ it.price }} × {{ it.quantity }}</div>
      </div>
    </div>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-top:10px">
      <span style="color:#8d949f;font-size:12px">{{ o.createdAt ? String(o.createdAt).replace('T', ' ').slice(5, 16) : '' }}</span>
      <span style="font-size:14px">合计 <strong style="color:#ff5a2d">¥{{ o.totalAmount }}</strong></span>
    </div>
  </router-link>
</template>
