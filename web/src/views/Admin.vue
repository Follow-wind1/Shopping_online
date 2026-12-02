<template>
  <div>
    <h2 style="margin: 0 0 12px">管理台</h2>

    <div class="card">
      <div class="tabs">
        <button :class="{ active: tab === 'product' }" @click="tab = 'product'; loadProducts()">商品审核</button>
        <button :class="{ active: tab === 'seller' }" @click="tab = 'seller'; loadSellers()">企业卖家申请</button>
        <button :class="{ active: tab === 'user' }" @click="tab = 'user'; loadUsers()">用户管理</button>
      </div>

      <div v-if="tab === 'product'">
        <div v-if="!products.length" class="empty">没有待审核商品</div>
        <table v-else>
          <thead><tr><th>商品</th><th>卖家</th><th>类型</th><th>价格</th><th>溯源</th><th></th></tr></thead>
          <tbody>
            <tr v-for="p in products" :key="p.id">
              <td><router-link :to="'/product/' + p.id" style="color: var(--brand)">{{ p.title }}</router-link></td>
              <td class="muted">#{{ p.sellerId }}</td>
              <td><span class="tag gray">{{ p.typeName }}</span></td>
              <td class="price">{{ p.price }}</td>
              <td><span v-if="p.traceable" class="tag trace">已溯源</span><span v-else class="muted">—</span></td>
              <td style="text-align: right">
                <button class="ghost" @click="audit(p, true)">通过</button>
                <button class="ghost danger" @click="audit(p, false)">驳回</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-else-if="tab === 'seller'">
        <div v-if="!sellers.length" class="empty">没有待审核申请</div>
        <table v-else>
          <thead><tr><th>企业</th><th>申请人</th><th>执照号</th><th>联系电话</th><th></th></tr></thead>
          <tbody>
            <tr v-for="a in sellers" :key="a.id">
              <td>{{ a.companyName }}</td>
              <td class="muted">{{ a.username || ('#' + a.userId) }}</td>
              <td class="muted">{{ a.licenseNo }}</td>
              <td class="muted">{{ a.contactPhone }}</td>
              <td style="text-align: right">
                <button class="ghost" @click="reviewSeller(a, true)">通过</button>
                <button class="ghost danger" @click="reviewSeller(a, false)">驳回</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-else>
        <table>
          <thead><tr><th>ID</th><th>用户名</th><th>昵称</th><th>角色</th><th>状态</th><th></th></tr></thead>
          <tbody>
            <tr v-for="u in users" :key="u.id">
              <td>{{ u.id }}</td>
              <td>{{ u.username }}</td>
              <td class="muted">{{ u.nickname }}</td>
              <td><span class="tag">{{ u.roleName }}</span></td>
              <td><span class="tag" :class="u.status === 1 ? 'trace' : 'gray'">{{ u.status === 1 ? '正常' : '已封禁' }}</span></td>
              <td style="text-align: right">
                <button v-if="u.role !== 3" class="ghost" @click="toggleUser(u)">{{ u.status === 1 ? '封禁' : '解封' }}</button>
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

const tab = ref('product')
const products = ref([])
const sellers = ref([])
const users = ref([])
const toast = (m) => window.dispatchEvent(new CustomEvent('app-toast', { detail: m }))

async function loadProducts() {
  try {
    products.value = await api.get('/api/admin/product/pending')
  } catch (e) {
    toast(e.message)
  }
}

async function loadSellers() {
  try {
    sellers.value = await api.get('/api/admin/seller/applications?status=0')
  } catch (e) {
    toast(e.message)
  }
}

async function loadUsers() {
  try {
    users.value = await api.get('/api/admin/users')
  } catch (e) {
    toast(e.message)
  }
}

async function audit(p, approve) {
  const reason = approve ? '' : prompt('驳回原因', '图片与描述不符')
  if (!approve && !reason) return
  try {
    await api.post('/api/admin/product/' + p.id + '/audit', { approve, reason: reason || '' })
    toast(approve ? '已通过' : '已驳回')
    await loadProducts()
  } catch (e) {
    toast(e.message)
  }
}

async function reviewSeller(a, approve) {
  const reason = approve ? '' : prompt('驳回原因', '营业执照信息不清晰')
  if (!approve && !reason) return
  try {
    await api.post('/api/admin/seller/applications/' + a.id + '/review', { approve, reason: reason || '' })
    toast(approve ? '已通过' : '已驳回')
    await loadSellers()
  } catch (e) {
    toast(e.message)
  }
}

async function toggleUser(u) {
  try {
    await api.post('/api/admin/users/' + u.id + '/status?status=' + (u.status === 1 ? 0 : 1))
    toast('已更新')
    await loadUsers()
  } catch (e) {
    toast(e.message)
  }
}

onMounted(loadProducts)
</script>
