<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { get } from '../api'
import { isStaff } from '../store'
import CaseActions from '../components/CaseActions.vue'

const route = useRoute()
const router = useRouter()
const role = computed(() => ['mine', 'seller'].includes(route.query.role) ? route.query.role : isStaff() ? 'staff' : 'mine')
const status = computed(() => Number(route.query.status || 0))
const entries = ref([])
const loading = ref(false)
const error = ref('')
let request = 0

async function load() {
  const current = ++request
  loading.value = true
  error.value = ''
  const orderId = route.query.orderId
  try {
    const path = role.value === 'staff' ? 'list?status=' + status.value : role.value
    const data = await get('/api/aftersale/' + path)
    if (current === request) entries.value = orderId ? data.filter(a => String(a.orderId) === orderId) : data
  } catch (e) {
    if (current === request) error.value = e.message
  } finally {
    if (current === request) loading.value = false
  }
}

function switchRole(next, filter = 0) {
  router.replace({ path: '/aftersale', query: { role: next, status: next === 'staff' ? filter : undefined } })
}

watch(() => route.fullPath, () => {
  if (route.path === '/aftersale') load()
}, { immediate: true })
</script>

<template>
  <div class="topbar">
    <button class="back" aria-label="返回" @click="$router.back()">‹</button>
    <span class="title">售后与纠纷</span>
    <span class="spacer"></span>
    <button class="act" @click="load">刷新</button>
  </div>
  <div class="chips">
    <button v-if="isStaff()" class="chip" :class="{ on: role === 'staff' }" @click="switchRole('staff')">工作台</button>
    <button class="chip" :class="{ on: role === 'mine' }" @click="switchRole('mine')">我的申请</button>
    <button class="chip" :class="{ on: role === 'seller' }" @click="switchRole('seller')">卖家售后</button>
  </div>
  <div class="filters" v-if="role === 'staff'">
    <select :value="status" aria-label="工单筛选" @change="switchRole('staff', $event.target.value)">
      <option value="0">待处理</option>
      <option value="2">退货退款中</option>
      <option value="1">已退款</option>
      <option value="3">已驳回</option>
      <option value="4">已关闭</option>
    </select>
  </div>
  <div v-if="route.query.orderId" class="filters">
    订单 #{{ route.query.orderId }}
    <button @click="switchRole(role)">查看全部</button>
  </div>
  <div v-if="loading" class="empty">加载中…</div>
  <div v-else-if="error" class="empty">{{ error }} <button @click="load">重试</button></div>
  <div v-else-if="!entries.length" class="empty">暂无售后申请</div>
  <template v-else>
    <article v-for="a in entries" :key="a.id" class="card">
      <header>
        <strong>订单 #{{ a.orderId }} · {{ a.typeName }}</strong>
        <span class="tag" :class="{ warn: [0, 2].includes(a.status), trace: a.status === 1 }">{{ a.statusName }}</span>
      </header>
      <p>{{ a.reason }}</p>
      <div class="meta">工单 #{{ a.id }} · ¥{{ a.amount }} · {{ a.imageCount }} 张凭证</div>
      <div class="meta" v-if="a.remark">客服说明　{{ a.remark }}</div>
      <div v-if="a.returnTrackingNo" class="tracking">退货单号　<strong>{{ a.returnTrackingNo }}</strong></div>
      <router-link class="btn sm ghost detail" :to="{ path: '/aftersale/' + a.id, query: { role } }">详情信息 ›</router-link>
      <CaseActions :ticket="a" :role="role" @updated="load" />
    </article>
  </template>
</template>

<style scoped>
article { overflow-wrap:anywhere; }
header { display:flex; align-items:center; justify-content:space-between; flex-wrap:wrap; gap:6px; }
p { margin:10px 0 6px; white-space:pre-wrap; }
.meta { color:#68707d; font-size:12px; margin-top:5px; }
.tracking { margin-top:10px; }
.detail { margin-top:12px; color:#bd4217; background:#fff4ec; border:none; }
</style>
