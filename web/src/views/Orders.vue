<template>
  <div>
    <div class="between" style="margin-bottom: 12px">
      <h2 style="margin: 0">我买到的</h2>
      <router-link to="/seller"><button class="ghost">卖家中心 →</button></router-link>
    </div>
    <div class="card">
      <div v-if="loading" class="empty">加载中…</div>
      <div v-else-if="!list.length" class="empty">还没有订单，去首页逛逛</div>
      <table v-else>
        <thead>
          <tr><th>订单号</th><th>商品</th><th>金额</th><th>状态</th><th>下单时间</th><th></th></tr>
        </thead>
        <tbody>
          <tr v-for="o in list" :key="o.id">
            <td>{{ o.orderNo }}</td>
            <td>{{ firstItem(o) }} <span class="muted" v-if="(o.items || []).length > 1">等 {{ o.items.length }} 件</span></td>
            <td class="price">{{ o.totalAmount }}</td>
            <td><span class="tag" :class="tagClass(o.status)">{{ statusText(o.status) }}</span></td>
            <td class="muted">{{ (o.createdAt || '').replace('T', ' ').slice(0, 16) }}</td>
            <td style="text-align: right"><router-link :to="'/order/' + o.id"><button class="ghost">查看</button></router-link></td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../api'

const list = ref([])
const loading = ref(false)
const statusTexts = ['待付款', '待发货', '待收货', '已完成', '已撤销', '售后中', '已退款']
const statusText = (s) => statusTexts[s] || '未知'
const firstItem = (o) => ((o.items && o.items.length) ? o.items[0].productName : '—')
const tagClass = (s) => (s === 3 ? 'trace' : s === 0 ? 'warn' : s === 4 || s === 6 ? 'gray' : '')

onMounted(async () => {
  loading.value = true
  try {
    list.value = await api.get('/api/order/buyer')
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  } finally {
    loading.value = false
  }
})
</script>
