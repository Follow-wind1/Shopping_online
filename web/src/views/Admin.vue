<script setup>
import { onMounted, ref } from 'vue'
import { get, post, toast, mediaUrl } from '../api'
import { isAdmin } from '../store'

const tab = ref('product')
const pending = ref([])
const applications = ref([])
const users = ref([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    if (tab.value === 'product') pending.value = await get('/api/admin/product/pending')
    if (tab.value === 'seller') applications.value = await get('/api/admin/seller/applications?status=0')
    if (tab.value === 'user') users.value = await get('/api/admin/users')
  } catch (e) {
    toast(e.message)
  } finally {
    loading.value = false
  }
}

function switchTab(t) {
  tab.value = t
  load()
}

async function auditProduct(p, approve) {
  const reason = approve ? '' : (prompt('请填写驳回原因', '图片与描述不符') || '')
  if (!approve && !reason) return
  try {
    await post(`/api/admin/product/${p.id}/audit`, { approve, reason })
    toast(approve ? '已通过' : '已驳回')
    load()
  } catch (e) {
    toast(e.message)
  }
}

async function auditSeller(a, approve) {
  const reason = approve ? '' : (prompt('请填写驳回原因', '资质信息不完整') || '')
  if (!approve && !reason) return
  try {
    await post(`/api/admin/seller/applications/${a.id}/review`, { approve, reason })
    toast(approve ? '已通过' : '已驳回')
    load()
  } catch (e) {
    toast(e.message)
  }
}

async function toggleUser(u) {
  const next = u.status === 1 ? 0 : 1
  if (!confirm(next === 1 ? `解除封禁 ${u.username}？` : `封禁 ${u.username}？`)) return
  try {
    await post(`/api/admin/users/${u.id}/status`, { status: next })
    toast('已更新')
    load()
  } catch (e) {
    toast(e.message)
  }
}

onMounted(load)
</script>

<template>
  <div class="topbar">
    <span class="back" @click="$router.back()">‹</span>
    <span class="title">管理台</span>
    <span class="spacer"></span>
    <span class="act" @click="load">刷新</span>
  </div>

  <div class="chips">
    <button class="chip" :class="{ on: tab === 'product' }" @click="switchTab('product')">商品审核</button>
    <button class="chip" :class="{ on: tab === 'seller' }" @click="switchTab('seller')">企业卖家申请</button>
    <button class="chip" :class="{ on: tab === 'user' }" @click="switchTab('user')">用户管理</button>
  </div>

  <div v-if="!isAdmin()" class="empty">仅平台管理员可访问</div>

  <template v-else>
    <div v-if="tab === 'product'">
      <div v-if="!loading && !pending.length" class="empty">没有待审核商品</div>
      <div v-for="p in pending" :key="p.id" class="card">
        <div style="display:flex;gap:10px">
          <div style="width:72px;height:72px;border-radius:8px;background:#eef1f6;overflow:hidden;flex:0 0 72px">
            <img v-if="p.images && p.images.length" :src="mediaUrl(p.images[0])" style="width:100%;height:100%;object-fit:cover" />
          </div>
          <div style="flex:1;min-width:0">
            <div style="font-size:14px;font-weight:600">{{ p.title }}</div>
            <div style="font-size:12px;color:#8d949f;margin-top:2px">
              {{ p.type === 1 ? '企业商品' : '个人商品' }} · ¥{{ p.price }} · 卖家 #{{ p.sellerId }}
            </div>
            <div style="display:flex;gap:6px;margin-top:6px;flex-wrap:wrap">
              <span v-for="t in (p.tags || [])" :key="t" class="tag">#{{ t }}</span>
              <span v-if="p.traceable" class="tag trace">已溯源</span>
            </div>
          </div>
        </div>
        <div style="display:flex;gap:8px;margin-top:10px">
          <button class="btn primary sm" style="flex:1" @click="auditProduct(p, true)">通过</button>
          <button class="btn danger sm" style="flex:1" @click="auditProduct(p, false)">驳回</button>
        </div>
      </div>
    </div>

    <div v-if="tab === 'seller'">
      <div v-if="!loading && !applications.length" class="empty">没有待审核的企业卖家申请</div>
      <div v-for="a in applications" :key="a.id" class="card">
        <div style="font-size:14px;font-weight:600">{{ a.companyName }}</div>
        <div style="font-size:12px;color:#8d949f;margin-top:2px">执照：{{ a.licenseNo }} · 电话：{{ a.contactPhone }}</div>
        <div style="display:flex;gap:8px;margin-top:10px">
          <button class="btn primary sm" style="flex:1" @click="auditSeller(a, true)">通过</button>
          <button class="btn danger sm" style="flex:1" @click="auditSeller(a, false)">驳回</button>
        </div>
      </div>
    </div>

    <div v-if="tab === 'user'">
      <div v-for="u in users" :key="u.id" class="row">
        <div class="grow">
          <div style="font-size:14px">{{ u.nickname || u.username }} <span class="tag" style="margin-left:4px">{{ ['普通用户','企业卖家','客服','管理员'][u.role] || u.role }}</span></div>
          <div style="font-size:12px;color:#8d949f">{{ u.username }} · {{ u.phone || '未填手机号' }}</div>
        </div>
        <button v-if="u.role !== 3" class="btn sm" :class="u.status === 1 ? 'danger' : 'ghost'" @click="toggleUser(u)">
          {{ u.status === 1 ? '封禁' : '解封' }}
        </button>
      </div>
    </div>
  </template>
</template>
