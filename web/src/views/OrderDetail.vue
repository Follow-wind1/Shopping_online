<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { get, mediaUrl, post, toast } from '../api'
import { state } from '../store'

const route = useRoute()
const router = useRouter()
const id = route.params.id
const o = ref(null)
const logistics = ref(null)
const loading = ref(true)

const statusText = { 0: '待付款', 1: '待发货', 2: '待收货', 3: '已完成', 4: '已撤销', 5: '售后中', 6: '已退款' }

const me = computed(() => (state.user ? state.user.id : 0))
const isBuyer = computed(() => o.value && o.value.buyerId === me.value)
const isSeller = computed(() => o.value && o.value.sellerId === me.value)

const showShip = ref(false)
const ship = reactive({ company: '顺丰速运', trackingNo: '' })
const showReview = ref(false)
const review = reactive({ rating: 5, content: '' })
const showAfter = ref(false)
const after = reactive({ type: 0, reason: '' })
const showLogistics = ref(false)

async function load() {
  loading.value = true
  try {
    o.value = await get('/api/order/' + id)
    if (o.value.trackingNo) await loadLogistics()
  } catch (e) {
    toast(e.message)
  } finally {
    loading.value = false
  }
}

async function loadLogistics() {
  try {
    logistics.value = await get('/api/logistics/' + id)
  } catch (e) {
    logistics.value = null
  }
}

async function act(path, body, okText) {
  try {
    await post(`/api/order/${id}/${path}`, body)
    toast(okText)
    await load()
  } catch (e) {
    toast(e.message)
  }
}

async function pay() {
  await act('pay', {}, '支付成功，等待卖家发货')
}

async function cancel() {
  if (!confirm('确定撤销该订单吗？')) return
  await act('cancel', {}, '订单已撤销')
}

async function confirmReceive() {
  await act('confirm', {}, '已确认收货')
}

async function submitShip() {
  if (!ship.trackingNo.trim()) return toast('请填写快递单号')
  await act('ship', { company: ship.company, trackingNo: ship.trackingNo.trim() }, '已发货')
  showShip.value = false
}

async function submitReview() {
  try {
    await post('/api/product/reviews', {
      orderId: Number(id),
      productId: o.value.items[0].productId,
      rating: review.rating,
      content: review.content.trim() || '默认好评'
    })
    toast('评价成功')
    showReview.value = false
  } catch (e) {
    toast(e.message)
  }
}

async function submitAfter() {
  if (!after.reason.trim()) return toast('请填写申请原因')
  try {
    await post('/api/aftersale', {
      orderId: Number(id),
      type: after.type,
      reason: after.reason.trim()
    })
    toast('已提交，等待客服处理')
    showAfter.value = false
    await load()
  } catch (e) {
    toast(e.message)
  }
}

onMounted(load)
</script>

<template>
  <div class="topbar">
    <span class="back" @click="router.back()">‹</span>
    <span class="title">订单详情</span>
    <span class="spacer"></span>
    <span class="act" @click="load">刷新</span>
  </div>

  <div v-if="loading" class="empty">加载中…</div>

  <template v-else-if="o">
    <div class="card">
      <div style="display:flex;justify-content:space-between;align-items:center">
        <div>
          <div style="font-size:13px;color:#8d949f">{{ o.orderNo }}</div>
          <div style="font-size:18px;font-weight:700;margin-top:4px">{{ statusText[o.status] }}</div>
        </div>
        <span class="tag">{{ o.status === 3 ? '交易完成' : '进行中' }}</span>
      </div>
      <div v-if="o.trackingNo" style="margin-top:8px;font-size:12px;color:#8d949f">
        {{ o.company }} {{ o.trackingNo }} · {{ o.currentLocation || '运输中' }}
      </div>
    </div>

    <div class="card">
      <div v-for="it in (o.items || [])" :key="it.id" style="display:flex;gap:10px;align-items:center">
        <div style="width:64px;height:64px;border-radius:8px;background:#eef1f6;overflow:hidden;flex:0 0 64px">
          <img v-if="it.coverUrl" :src="it.coverUrl" style="width:100%;height:100%;object-fit:cover" />
        </div>
        <div style="flex:1;min-width:0">
          <div style="font-size:14px;line-height:1.35">{{ it.productName }}</div>
          <div style="color:#8d949f;font-size:12px;margin-top:2px">¥{{ it.price }} × {{ it.quantity }}</div>
        </div>
      </div>
      <div style="border-top:1px solid #eef0f3;margin-top:10px;padding-top:8px;display:flex;justify-content:space-between">
        <span style="color:#8d949f;font-size:13px">合计</span>
        <strong style="color:#ff5a2d;font-size:18px">¥{{ o.totalAmount }}</strong>
      </div>
      <div style="margin-top:8px;font-size:12px;color:#8d949f">收货信息：{{ o.addressSnapshot }}</div>
    </div>

    <div v-if="logistics" class="card">
      <div style="display:flex;justify-content:space-between">
        <h3 style="margin:0">物流轨迹</h3>
        <span class="act" style="font-size:12px;color:#ff5a2d" @click="showLogistics = !showLogistics">{{ showLogistics ? '收起' : '展开' }}</span>
      </div>
      <div style="font-size:12px;color:#8d949f;margin-top:6px">{{ logistics.company }} · {{ logistics.trackingNo }}</div>
      <div v-if="showLogistics" style="margin-top:8px">
        <div v-for="(t, i) in (logistics.traces || [])" :key="i" style="display:flex;gap:8px;padding:6px 0">
          <span style="color:#ff5a2d">•</span>
          <div>
            <div style="font-size:13px">{{ t.description || t.location }}</div>
            <div style="font-size:11px;color:#8d949f">{{ String(t.tracedAt || '').replace('T', ' ').slice(5, 16) }}</div>
          </div>
        </div>
      </div>
    </div>

    <div class="card" style="display:flex;gap:8px;flex-wrap:wrap">
      <template v-if="isBuyer">
        <button v-if="o.status === 0" class="btn primary sm" @click="pay">立即支付</button>
        <button v-if="o.status === 0 || o.status === 1" class="btn ghost sm" @click="cancel">撤销订单</button>
        <button v-if="o.status === 2" class="btn primary sm" @click="confirmReceive">确认收货</button>
        <button v-if="o.status === 3" class="btn ghost sm" @click="showReview = true">评价</button>
        <button v-if="o.status === 1 || o.status === 2 || o.status === 3" class="btn ghost sm" @click="showAfter = true">申请售后</button>
      </template>
      <template v-if="isSeller">
        <button v-if="o.status === 1" class="btn primary sm" @click="showShip = true">填写快递单号发货</button>
      </template>
      <button v-if="o.trackingNo" class="btn ghost sm" @click="loadLogistics(); showLogistics = true">查看物流</button>
    </div>
  </template>

  <div v-if="showShip" style="position:fixed;inset:0;background:rgba(0,0,0,.45);z-index:60;display:flex;align-items:flex-end" @click.self="showShip = false">
    <div style="width:100%;max-width:520px;margin:0 auto;background:#fff;border-radius:16px 16px 0 0;padding:16px">
      <h3 style="margin:0 0 10px">填写发货信息</h3>
      <div class="field">
        <label>快递公司</label>
        <input v-model="ship.company" />
      </div>
      <div class="field">
        <label>快递单号</label>
        <input v-model="ship.trackingNo" placeholder="例如 SF1234567890123" />
      </div>
      <button class="btn primary block" @click="submitShip">确认发货</button>
    </div>
  </div>

  <div v-if="showReview" style="position:fixed;inset:0;background:rgba(0,0,0,.45);z-index:60;display:flex;align-items:flex-end" @click.self="showReview = false">
    <div style="width:100%;max-width:520px;margin:0 auto;background:#fff;border-radius:16px 16px 0 0;padding:16px">
      <h3 style="margin:0 0 10px">评价商品</h3>
      <div class="field">
        <label>评分</label>
        <div style="display:flex;gap:6px;font-size:24px">
          <span v-for="n in 5" :key="n" @click="review.rating = n" :style="{ color: n <= review.rating ? '#ffb020' : '#dcdfe5' }">★</span>
        </div>
      </div>
      <div class="field">
        <label>评价内容</label>
        <textarea v-model="review.content" placeholder="说说成色、发货速度与沟通体验"></textarea>
      </div>
      <button class="btn primary block" @click="submitReview">提交评价</button>
    </div>
  </div>

  <div v-if="showAfter" style="position:fixed;inset:0;background:rgba(0,0,0,.45);z-index:60;display:flex;align-items:flex-end" @click.self="showAfter = false">
    <div style="width:100%;max-width:520px;margin:0 auto;background:#fff;border-radius:16px 16px 0 0;padding:16px">
      <h3 style="margin:0 0 10px">申请售后</h3>
      <div class="field">
        <label>类型</label>
        <select v-model.number="after.type">
          <option :value="0">退款</option>
          <option :value="1">投诉</option>
        </select>
      </div>
      <div class="field">
        <label>原因</label>
        <textarea v-model="after.reason" placeholder="描述问题，便于客服判定"></textarea>
      </div>
      <button class="btn primary block" @click="submitAfter">提交申请</button>
    </div>
  </div>
</template>
