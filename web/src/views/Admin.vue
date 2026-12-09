<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { get, post, toast, mediaUrl } from '../api'
import { isAdmin } from '../store'

const route = useRoute()
// 支持 #/admin?tab=manage 直接打开某个页签
const tab = ref(['product', 'manage', 'seller', 'user'].includes(route.query.tab) ? route.query.tab : 'product')
const pending = ref([])
const manageList = ref([])
// 支持 #/admin?tab=manage&status=2 直达某个状态
const initStatus = route.query.status
const mStatus = ref(initStatus === undefined || initStatus === ''
  ? 1
  : (Number(initStatus) || ''))      // 1 在售 / 2 已下架 / 4 已售出 / 0 待审核 / '' 全部
const mKeyword = ref('')
const mLoading = ref(false)
const applications = ref([])
const users = ref([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    if (tab.value === 'product') pending.value = await get('/api/admin/product/pending')
    if (tab.value === 'seller') applications.value = await get('/api/admin/seller/applications?status=0')
    if (tab.value === 'user') users.value = await get('/api/admin/users')
    if (tab.value === 'manage') await loadManage()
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

const statusName = { 0: '待审核', 1: '在售', 2: '已下架', 3: '审核驳回', 4: '已售出' }

async function loadManage() {
  mLoading.value = true
  try {
    const qs = []
    if (mStatus.value !== '') qs.push('status=' + mStatus.value)
    if (mKeyword.value.trim()) qs.push('keyword=' + encodeURIComponent(mKeyword.value.trim()))
    manageList.value = await get('/api/admin/product/manage' + (qs.length ? '?' + qs.join('&') : ''))
  } catch (e) {
    toast(e.message)
  } finally {
    mLoading.value = false
  }
}

async function forceOffShelf(p) {
  const reason = prompt('请填写强制下架原因', '违规商品：与描述不符')
  if (reason === null) return
  try {
    await post(`/api/admin/product/${p.id}/offshelf?reason=${encodeURIComponent(reason || '违规商品，平台强制下架')}`)
    toast('已强制下架')
    loadManage()
  } catch (e) {
    toast(e.message)
  }
}

async function restoreProduct(p) {
  if (!confirm(`把「${p.title}」恢复上架？`)) return
  try {
    await post(`/api/admin/product/${p.id}/restore`)
    toast('已恢复上架')
    loadManage()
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
    <button class="chip" :class="{ on: tab === 'manage' }" @click="switchTab('manage')">商品管理</button>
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

    <div v-if="tab === 'manage'">
      <div class="filters" style="border-top:0">
        <select v-model="mStatus" @change="loadManage">
          <option :value="1">在售</option>
          <option :value="2">已下架</option>
          <option :value="4">已售出</option>
          <option :value="0">待审核</option>
          <option :value="''">全部</option>
        </select>
        <input v-model="mKeyword" placeholder="搜标题" style="flex:1;border:1px solid #eef0f3;border-radius:8px;padding:5px 8px;font-size:12px" @keyup.enter="loadManage" />
        <button class="btn ghost sm" @click="loadManage">查询</button>
      </div>

      <div v-if="!mLoading && !manageList.length" class="empty">没有符合条件的商品</div>

      <div v-for="p in manageList" :key="p.id" class="card">
        <div style="display:flex;gap:10px">
          <div style="width:64px;height:64px;border-radius:8px;background:#eef1f6;overflow:hidden;flex:0 0 64px">
            <img v-if="p.images && p.images.length" :src="mediaUrl(p.images[0])" style="width:100%;height:100%;object-fit:cover" />
          </div>
          <div style="flex:1;min-width:0">
            <div style="font-size:14px;font-weight:600" @click="$router.push('/p/' + p.id)">{{ p.title }}</div>
            <div style="font-size:12px;color:#8d949f;margin-top:2px">
              卖家 #{{ p.sellerId }} · {{ p.type === 1 ? '企业商品' : '个人商品' }} · ¥{{ p.price }}
            </div>
            <div style="display:flex;gap:6px;margin-top:6px;flex-wrap:wrap;align-items:center">
              <span class="tag" :class="{ warn: p.status === 2 || p.status === 3 }">{{ statusName[p.status] || p.status }}</span>
              <span v-if="p.traceable" class="tag trace">已溯源</span>
              <span v-if="p.tags && p.tags.length" class="tag">#{{ p.tags[0] }}</span>
            </div>
            <div v-if="p.rejectReason" style="font-size:11px;color:#d4380d;margin-top:4px">原因：{{ p.rejectReason }}</div>
          </div>
        </div>
        <div style="display:flex;gap:8px;margin-top:10px">
          <button v-if="p.status === 1" class="btn danger sm" style="flex:1" @click="forceOffShelf(p)">强制下架</button>
          <button v-else-if="p.status === 2" class="btn primary sm" style="flex:1" @click="restoreProduct(p)">恢复上架</button>
          <button class="btn ghost sm" style="flex:1" @click="$router.push('/p/' + p.id)">查看详情</button>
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
