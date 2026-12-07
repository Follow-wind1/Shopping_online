<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { get, mediaUrl, post, put, toast } from '../api'
import { state } from '../store'

const route = useRoute()
const router = useRouter()
const id = route.params.id

const p = ref(null)
const reviews = ref([])
const ratingAvg = ref(0)
const reviewCount = ref(0)
const loading = ref(true)
const faved = ref(false)
const buying = ref(false)
const addr = ref(null)
const showBuy = ref(false)
const qty = ref(1)

const images = computed(() => {
  if (!p.value) return []
  const arr = p.value.images && p.value.images.length ? p.value.images : (p.value.coverUrl ? [p.value.coverUrl] : [])
  return arr.map(mediaUrl)
})

const isMine = computed(() => state.user && p.value && state.user.id === p.value.sellerId)

const conditionText = computed(() => (p.value ? p.value.conditionName : ''))

async function load() {
  loading.value = true
  try {
    const r = await get('/api/product/detail/' + id)
    p.value = r.product
    reviews.value = r.reviews || []
    ratingAvg.value = Number(r.ratingAvg || 0)
    reviewCount.value = r.reviewCount || 0
    if (state.user) {
      const ids = await get('/api/user/favorites');
      faved.value = (ids || []).some(x => Number(x) === Number(id))
    }
  } catch (e) {
    toast(e.message)
  } finally {
    loading.value = false
  }
}

async function toggleFav() {
  if (!state.user) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  try {
    if (faved.value) {
      const { del } = await import('../api')
      await del('/api/user/favorites/' + id)
      faved.value = false
      toast('已取消收藏')
    } else {
      await post('/api/user/favorites/' + id)
      faved.value = true
      toast('已加入喜欢')
    }
  } catch (e) {
    toast(e.message)
  }
}

async function openChat() {
  if (!state.user) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (isMine.value) {
    toast('这是你自己发布的商品')
    return
  }
  try {
    const r = await post('/api/chat/sessions', { productId: Number(id), otherUserId: p.value.sellerId })
    router.push('/chat/' + r.id)
  } catch (e) {
    toast(e.message)
  }
}

async function openBuy() {
  if (!state.user) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  try {
    const list = await get('/api/user/addresses')
    if (!list || !list.length) {
      toast('请先在「个人信息设置」里添加收货地址')
      router.push('/profile')
      return
    }
    addr.value = list.find(a => a.isDefault) || list[0]
    showBuy.value = true
  } catch (e) {
    toast(e.message)
  }
}

async function submitOrder() {
  buying.value = true
  try {
    const o = await post('/api/order', {
      productId: Number(id),
      quantity: qty.value,
      receiver: addr.value.receiver,
      phone: addr.value.phone,
      region: addr.value.region,
      detail: addr.value.detail
    })
    toast('下单成功，请尽快支付')
    router.replace('/order/' + o.id)
  } catch (e) {
    toast(e.message)
  } finally {
    buying.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="topbar">
    <span class="back" @click="router.back()">‹</span>
    <span class="title">{{ isMine ? '我的商品' : '商品详情' }}</span>
    <span class="spacer"></span>
    <span v-if="isMine" class="act" @click="router.push('/publish/' + id)">编辑</span>
  </div>

  <div v-if="loading" class="empty">加载中…</div>

  <template v-else-if="p">
    <div class="gallery" :class="{ single: images.length <= 1 }">
      <div v-for="(u, i) in images" :key="i" class="item">
        <img :src="u" :alt="p.title" />
      </div>
      <div v-if="!images.length" class="item" style="display:flex;align-items:center;justify-content:center;color:#aab2bf">
        {{ p.category }}
      </div>
    </div>

    <div class="card">
      <div style="display:flex;align-items:baseline;gap:6px">
        <span style="color:#ff5a2d;font-size:24px;font-weight:800">¥{{ Number(p.price).toFixed(2) }}</span>
        <span class="tag">{{ conditionText }}</span>
        <span v-if="p.type === 1" class="tag brand">企业商品</span>
        <span v-if="p.traceable" class="tag trace">已溯源</span>
      </div>
      <h2 style="margin:10px 0 6px;font-size:17px;line-height:1.4">{{ p.title }}</h2>
      <div style="display:flex;gap:6px;flex-wrap:wrap;margin:6px 0">
        <span v-for="t in (p.tags || [])" :key="t" class="tag">#{{ t }}</span>
      </div>
      <div style="color:#8d949f;font-size:12px">
        {{ p.category }} · 库存 {{ p.stock }} · 已售 {{ p.soldCount || 0 }}
        <span v-if="reviewCount"> · 评分 {{ ratingAvg.toFixed(1) }}（{{ reviewCount }} 条）</span>
      </div>
      <p style="margin:12px 0 0;white-space:pre-wrap;line-height:1.7">{{ p.description }}</p>
    </div>

    <div v-if="p.traceable" class="card" style="background:#f3fbf6">
      <h3 style="color:#1a9c53">溯源信息</h3>
      <div style="font-size:13px;color:#3d434c">
        卖家关联了自己购买企业商品的历史订单，可作为商品来源的凭证。
        <span v-if="p.sourceOrderId">源订单：{{ p.sourceOrderNo || ('#' + p.sourceOrderId) }}</span>
      </div>
    </div>

    <div v-if="p.videoUrl" class="card">
      <h3>商品视频</h3>
      <video :src="mediaUrl(p.videoUrl)" controls style="width:100%;border-radius:10px"></video>
    </div>

    <div class="card" style="display:flex;align-items:center;gap:10px">
      <div style="width:40px;height:40px;border-radius:20px;background:#eef1f6;display:flex;align-items:center;justify-content:center">👤</div>
      <div class="grow" style="flex:1">
        <div style="font-weight:600">{{ p.sellerName || ('卖家 #' + p.sellerId) }}</div>
        <div style="color:#8d949f;font-size:12px">共 {{ p.sellerProductCount || 0 }} 件在售商品</div>
      </div>
    </div>

    <div class="card">
      <h3>商品评价 <span v-if="reviewCount" class="right" style="font-size:12px;color:#8d949f">平均 {{ ratingAvg.toFixed(1) }} 分</span></h3>
      <div v-if="!reviews.length" class="empty" style="padding:18px 0">暂无评价</div>
      <div v-for="(r, i) in reviews" :key="r.id || i" style="padding:8px 0;border-top:1px solid #eef0f3">
        <div style="display:flex;justify-content:space-between">
          <strong style="font-size:13px">{{ r.reviewerName || ('用户 #' + r.reviewerId) }}</strong>
          <span style="color:#ffb020">{{ '★'.repeat(r.rating || 0) }}</span>
        </div>
        <div style="font-size:13px;color:#4a5058;margin-top:2px">{{ r.content }}</div>
      </div>
    </div>

    <div class="actionbar">
      <button class="btn ghost" style="flex:0 0 84px" @click="toggleFav">{{ faved ? '已喜欢' : '喜欢' }}</button>
      <button class="btn ghost" style="flex:0 0 84px" @click="openChat">聊一聊</button>
      <button v-if="!isMine" class="btn primary" :disabled="p.status !== 1" @click="openBuy">
        {{ p.status === 1 ? '立即购买' : '暂时不可购买' }}
      </button>
      <button v-else class="btn primary" @click="router.push('/publish/' + id)">编辑商品</button>
    </div>

    <div v-if="showBuy" style="position:fixed;inset:0;background:rgba(0,0,0,.45);z-index:60;display:flex;align-items:flex-end" @click.self="showBuy = false">
      <div style="width:100%;max-width:520px;margin:0 auto;background:#fff;border-radius:16px 16px 0 0;padding:16px 16px 24px">
        <h3 style="margin:0 0 10px">确认订单</h3>
        <div style="display:flex;gap:10px;margin-bottom:10px">
          <img v-if="images.length" :src="images[0]" style="width:64px;height:64px;border-radius:8px;object-fit:cover" />
          <div style="flex:1">
            <div style="font-size:14px">{{ p.title }}</div>
            <div style="color:#ff5a2d;font-weight:700;margin-top:4px">¥{{ Number(p.price).toFixed(2) }}</div>
          </div>
        </div>
        <div style="background:#f7f8fa;border-radius:10px;padding:10px;font-size:13px;color:#4a5058">
          <div>收货人：{{ addr && addr.receiver }} {{ addr && addr.phone }}</div>
          <div style="margin-top:2px">{{ addr && addr.region }} {{ addr && addr.detail }}</div>
        </div>
        <div style="display:flex;align-items:center;gap:10px;margin:12px 0">
          <span style="color:#8d949f;font-size:13px">数量</span>
          <button class="btn sm ghost" @click="qty = Math.max(1, qty - 1)">－</button>
          <span>{{ qty }}</span>
          <button class="btn sm ghost" @click="qty = Math.min(p.stock || 1, qty + 1)">＋</button>
        </div>
        <button class="btn primary block" :disabled="buying" @click="submitOrder">
          {{ buying ? '提交中…' : '提交订单' }}
        </button>
      </div>
    </div>
  </template>
</template>
