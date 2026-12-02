<template>
  <div>
    <div class="between" style="margin-bottom: 12px">
      <h2 style="margin: 0">卖家中心</h2>
      <router-link to="/publish"><button class="primary">发布商品</button></router-link>
    </div>

    <div class="card">
      <div class="tabs">
        <button :class="{ active: tab === 'products' }" @click="tab = 'products'">我的商品</button>
        <button :class="{ active: tab === 'sales' }" @click="tab = 'sales'; loadSales()">售出订单</button>
      </div>

      <div v-if="tab === 'products'">
        <div v-if="!products.length" class="empty">还没有商品</div>
        <table v-else>
          <thead><tr><th>商品</th><th>价格</th><th>类型</th><th>状态</th><th>溯源</th><th></th></tr></thead>
          <tbody>
            <tr v-for="p in products" :key="p.id">
              <td><router-link :to="'/product/' + p.id" style="color: var(--brand)">{{ p.title }}</router-link></td>
              <td class="price">{{ p.price }}</td>
              <td><span class="tag gray">{{ p.typeName }}</span></td>
              <td><span class="tag" :class="p.status === 1 ? 'trace' : p.status === 0 ? 'warn' : 'gray'">{{ p.statusName }}</span></td>
              <td><span v-if="p.traceable" class="tag trace">已溯源</span><span v-else class="muted">—</span></td>
              <td style="text-align: right">
                <button v-if="p.status === 1" class="ghost" @click="offshelf(p)">下架</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-else>
        <div v-if="!sales.length" class="empty">还没有售出订单</div>
        <table v-else>
          <thead><tr><th>订单号</th><th>商品</th><th>金额</th><th>状态</th><th>物流</th><th></th></tr></thead>
          <tbody>
            <tr v-for="o in sales" :key="o.id">
              <td>{{ o.orderNo }}</td>
              <td>{{ firstItem(o) }}</td>
              <td class="price">{{ o.totalAmount }}</td>
              <td><span class="tag">{{ statusText(o.status) }}</span></td>
              <td class="muted">{{ o.trackingNo || '—' }}</td>
              <td style="text-align: right">
                <router-link :to="'/order/' + o.id"><button class="ghost">{{ o.status === 1 ? '去发货' : '查看' }}</button></router-link>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../api'

const tab = ref('products')
const products = ref([])
const sales = ref([])
const statusTexts = ['待付款', '待发货', '待收货', '已完成', '已撤销', '售后中', '已退款']
const statusText = (s) => statusTexts[s] || '未知'
const firstItem = (o) => ((o.items && o.items.length) ? o.items[0].productName : '—')

async function loadProducts() {
  try {
    products.value = await api.get('/api/product/mine')
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  }
}

async function loadSales() {
  try {
    sales.value = await api.get('/api/order/seller')
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  }
}

async function offshelf(p) {
  try {
    await api.post('/api/product/' + p.id + '/offshelf')
    window.dispatchEvent(new CustomEvent('app-toast', { detail: '已下架' }))
    await loadProducts()
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  }
}

onMounted(loadProducts)
</script>
