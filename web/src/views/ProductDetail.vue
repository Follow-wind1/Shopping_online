<template>
  <div v-if="p">
    <div class="card">
      <div class="detail">
        <div class="thumb big">{{ p.title }}</div>
        <div class="grow">
          <h2 style="margin: 0 0 8px">{{ p.title }}</h2>
          <div class="row" style="gap: 8px; flex-wrap: wrap; margin-bottom: 10px">
            <span class="price" style="font-size: 22px">{{ p.price }}</span>
            <span class="tag gray">{{ p.type === 1 ? '企业商品' : '个人商品' }}</span>
            <span v-if="p.traceable && p.sourceOrderId" class="tag trace">已溯源 · 源订单 #{{ p.sourceOrderId }}</span>
            <span v-else-if="p.traceable" class="tag trace">已溯源</span>
            <span v-else class="tag warn">未溯源</span>
            <span class="tag">{{ statusText }}</span>
          </div>
          <p class="muted" style="margin: 0 0 8px">{{ p.description }}</p>
          <div class="muted" style="font-size: 13px">
            成色 {{ conditionText }} · 库存 {{ p.stock }} · 卖家 #{{ p.sellerId }}
            <span v-if="reviewCount"> · 评价 {{ reviewCount }} 条，均分 {{ ratingAvg }}</span>
          </div>
          <div class="row" style="margin-top: 16px">
            <button v-if="canBuy" class="primary" @click="showOrder = true">立即购买</button>
            <button v-if="state.user && !isOwner" @click="contactSeller">联系卖家</button>
            <button v-if="isSellerOfMine" class="danger" @click="delist">下架商品</button>
            <span v-if="!state.user" class="muted">登录后可购买</span>
          </div>
        </div>
      </div>
    </div>

    <div v-if="showOrder" class="card" style="margin-top: 14px">
      <h3 style="margin-top: 0">确认订单</h3>
      <div class="form2">
        <label class="field"><span>收货人</span><input v-model="order.receiver" /></label>
        <label class="field"><span>手机号</span><input v-model="order.phone" /></label>
        <label class="field"><span>所在地区</span><input v-model="order.region" placeholder="如 上海市浦东新区" /></label>
        <label class="field"><span>详细地址</span><input v-model="order.detail" /></label>
        <label class="field"><span>购买数量</span><input v-model.number="order.quantity" type="number" min="1" /></label>
        <label class="field"><span>备注</span><input v-model="order.remark" placeholder="选填" /></label>
      </div>
      <div class="row" style="justify-content: flex-end">
        <button @click="showOrder = false">取消</button>
        <button class="primary" :disabled="busy" @click="submitOrder">提交订单</button>
      </div>
    </div>

    <div class="card" style="margin-top: 14px">
      <h3 style="margin-top: 0">商品评价</h3>
      <div v-if="!reviews.length" class="empty">暂无评价</div>
      <div v-for="r in reviews" :key="r.id" class="review">
        <div class="between">
          <strong>用户 #{{ r.reviewerId }}</strong>
          <span class="muted">{{ (r.createdAt || '').replace('T', ' ').slice(0, 16) }}</span>
        </div>
        <div style="color: #f0a020; margin: 4px 0">{{ '★'.repeat(r.rating) }}<span class="muted">{{ '☆'.repeat(5 - r.rating) }}</span></div>
        <div>{{ r.content }}</div>
      </div>
    </div>
  </div>
  <div v-else class="empty">加载中…</div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api'
import { state } from '../store'

const route = useRoute()
const router = useRouter()
const p = ref(null)
const reviews = ref([])
const showOrder = ref(false)
const busy = ref(false)
const order = reactive({ receiver: '', phone: '', region: '', detail: '', quantity: 1, remark: '' })

const conditions = ['', '全新', '几乎全新', '轻微使用', '明显使用']
const statuses = ['待审核', '已上架', '已下架', '审核驳回', '已售出']
const conditionText = computed(() => (p.value ? conditions[p.value.itemCondition] || '—' : '—'))
const statusText = computed(() => (p.value ? statuses[p.value.status] || '—' : '—'))
const isOwner = computed(() => state.user && p.value && p.value.sellerId === state.user.id)
const isSellerOfMine = computed(() => isOwner.value && p.value.status === 1)
const canBuy = computed(() => state.user && p.value && p.value.status === 1 && !isOwner.value)

const ratingAvg = ref(0)
const reviewCount = ref(0)

async function load() {
  const r = await api.get('/api/product/detail/' + route.params.id)
  p.value = r.product
  reviews.value = r.reviews || []
  ratingAvg.value = r.ratingAvg || 0
  reviewCount.value = r.reviewCount || 0
}

async function submitOrder() {
  busy.value = true
  try {
    const o = await api.post('/api/order', {
      productId: p.value.id,
      quantity: order.quantity,
      receiver: order.receiver,
      phone: order.phone,
      region: order.region,
      detail: order.detail,
      remark: order.remark
    })
    router.push('/order/' + o.id)
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  } finally {
    busy.value = false
  }
}

async function contactSeller() {
  try {
    const s = await api.post('/api/chat/sessions', { productId: p.value.id, sellerId: p.value.sellerId })
    router.push('/messages/' + s.id)
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  }
}

async function delist() {
  try {
    await api.post('/api/product/' + p.value.id + '/offshelf')
    window.dispatchEvent(new CustomEvent('app-toast', { detail: '已下架' }))
    load()
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  }
}

onMounted(load)
watch(() => route.params.id, load)
</script>

<style scoped>
.detail { display: grid; grid-template-columns: 320px 1fr; gap: 20px; }
.thumb.big { height: 240px; }
.form2 { display: grid; grid-template-columns: 1fr 1fr; gap: 0 16px; }
.review { padding: 12px 0; border-bottom: 1px solid var(--line); }
@media (max-width: 760px) { .detail { grid-template-columns: 1fr; } .form2 { grid-template-columns: 1fr; } }
</style>
