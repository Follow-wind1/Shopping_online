<template>
  <div v-if="o">
    <div class="card">
      <div class="between">
        <h2 style="margin: 0">订单 {{ o.orderNo }}</h2>
        <span class="tag" :class="o.status === 3 ? 'trace' : o.status === 0 ? 'warn' : ''">{{ statusText }}</span>
      </div>
      <div class="muted" style="margin: 8px 0 14px">
        下单 {{ fmt(o.createdAt) }} <span v-if="o.paidAt"> · 支付 {{ fmt(o.paidAt) }}</span>
        <span v-if="o.trackingNo"> · 物流 {{ o.company }} {{ o.trackingNo }}</span>
      </div>
      <table>
        <tbody>
          <tr v-for="it in o.items" :key="it.id">
            <td>
              <router-link :to="'/product/' + it.productId" style="color: var(--brand)">{{ it.productName }}</router-link>
              <span class="tag gray" style="margin-left: 6px">{{ it.productType === 1 ? '企业商品' : '个人商品' }}</span>
            </td>
            <td class="muted">¥{{ it.price }} × {{ it.quantity }}</td>
            <td class="price" style="text-align: right">{{ (it.price * it.quantity).toFixed(2) }}</td>
          </tr>
          <tr>
            <td colspan="2" style="text-align: right" class="muted">合计</td>
            <td class="price" style="text-align: right">{{ o.totalAmount }}</td>
          </tr>
        </tbody>
      </table>
      <div class="muted" style="margin-top: 12px; font-size: 13px">收货信息：{{ o.addressSnapshot }}</div>

      <div class="row" style="margin-top: 16px; flex-wrap: wrap">
        <button v-if="o.status === 0" class="primary" :disabled="busy" @click="act('pay')">立即支付</button>
        <button v-if="o.status === 0 || o.status === 1" class="danger" :disabled="busy" @click="act('cancel')">撤销订单</button>
        <button v-if="o.status === 1 && isSeller" class="primary" :disabled="busy" @click="showShip = true">发货</button>
        <button v-if="o.status === 2 && !isSeller" class="primary" :disabled="busy" @click="act('confirm')">确认收货</button>
        <button v-if="o.status === 3 && !isSeller" :disabled="busy" @click="showReview = true">评价</button>
        <button v-if="(o.status === 1 || o.status === 2 || o.status === 3) && !isSeller" :disabled="busy" @click="showRefund = true">申请售后</button>
        <button @click="load">刷新</button>
      </div>
    </div>

    <div v-if="showShip" class="card" style="margin-top: 14px">
      <h3 style="margin-top: 0">填写发货信息</h3>
      <div class="form2">
        <label class="field"><span>快递公司</span><input v-model="ship.company" placeholder="如 顺丰速运" /></label>
        <label class="field"><span>快递单号</span><input v-model="ship.trackingNo" /></label>
      </div>
      <div class="row" style="justify-content: flex-end">
        <button @click="showShip = false">取消</button>
        <button class="primary" @click="act('ship')">确认发货</button>
      </div>
    </div>

    <div v-if="showReview" class="card" style="margin-top: 14px">
      <h3 style="margin-top: 0">评价本单</h3>
      <label class="field"><span>评分</span>
        <select v-model.number="review.rating">
          <option v-for="n in [5, 4, 3, 2, 1]" :key="n" :value="n">{{ n }} 分</option>
        </select>
      </label>
      <label class="field"><span>评价内容</span><textarea v-model="review.content" rows="3"></textarea></label>
      <div class="row" style="justify-content: flex-end">
        <button @click="showReview = false">取消</button>
        <button class="primary" @click="submitReview">提交评价</button>
      </div>
    </div>

    <div v-if="showRefund" class="card" style="margin-top: 14px">
      <h3 style="margin-top: 0">申请售后</h3>
      <label class="field"><span>类型</span>
        <select v-model.number="refund.type">
          <option :value="0">退款</option>
          <option :value="1">投诉</option>
        </select>
      </label>
      <label class="field"><span>原因</span><textarea v-model="refund.reason" rows="3"></textarea></label>
      <div class="row" style="justify-content: flex-end">
        <button @click="showRefund = false">取消</button>
        <button class="primary" @click="submitRefund">提交申请</button>
      </div>
    </div>

    <div v-if="logistics" class="card" style="margin-top: 14px">
      <h3 style="margin-top: 0">物流轨迹</h3>
      <div class="muted" style="margin-bottom: 10px">{{ logistics.company }} · {{ logistics.trackingNo }} · {{ logistics.currentLocation }}</div>
      <div v-for="(t, i) in logistics.traces || []" :key="i" class="traceitem">
        <span class="dot"></span>
        <div>
          <div>{{ t.description }}</div>
          <div class="muted" style="font-size: 12px">{{ t.location }} · {{ fmt(t.tracedAt) }}</div>
        </div>
      </div>
    </div>
  </div>
  <div v-else class="empty">加载中…</div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '../api'
import { state } from '../store'

const route = useRoute()
const o = ref(null)
const logistics = ref(null)
const busy = ref(false)
const showShip = ref(false)
const showReview = ref(false)
const showRefund = ref(false)
const ship = reactive({ company: '顺丰速运', trackingNo: '' })
const review = reactive({ rating: 5, content: '' })
const refund = reactive({ type: 0, reason: '' })

const statusTexts = ['待付款', '待发货', '待收货', '已完成', '已撤销', '售后中', '已退款']
const statusText = computed(() => (o.value ? statusTexts[o.value.status] : ''))
const isSeller = computed(() => state.user && o.value && o.value.sellerId === state.user.id)
const fmt = (s) => (s ? String(s).replace('T', ' ').slice(0, 16) : '')

async function load() {
  o.value = await api.get('/api/order/' + route.params.id)
  logistics.value = await api.get('/api/logistics/' + route.params.id).catch(() => null)
}

async function act(kind) {
  busy.value = true
  try {
    if (kind === 'pay') await api.post('/api/order/' + o.value.id + '/pay')
    if (kind === 'cancel') await api.post('/api/order/' + o.value.id + '/cancel', { reason: '用户撤销' })
    if (kind === 'confirm') await api.post('/api/order/' + o.value.id + '/confirm')
    if (kind === 'ship') {
      if (!ship.trackingNo) throw new Error('请填写快递单号')
      await api.post('/api/order/' + o.value.id + '/ship', ship)
      showShip.value = false
    }
    window.dispatchEvent(new CustomEvent('app-toast', { detail: '操作成功' }))
    await load()
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  } finally {
    busy.value = false
  }
}

async function submitReview() {
  try {
    await api.post('/api/product/reviews', {
      orderId: o.value.id,
      productId: o.value.items[0].productId,
      rating: review.rating,
      content: review.content
    })
    showReview.value = false
    window.dispatchEvent(new CustomEvent('app-toast', { detail: '评价成功' }))
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  }
}

async function submitRefund() {
  try {
    await api.post('/api/aftersale', {
      orderId: o.value.id,
      type: refund.type,
      reason: refund.reason,
      evidenceUrl: ''
    })
    showRefund.value = false
    window.dispatchEvent(new CustomEvent('app-toast', { detail: '已提交售后申请' }))
    await load()
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  }
}

onMounted(load)
</script>

<style scoped>
.form2 { display: grid; grid-template-columns: 1fr 1fr; gap: 0 16px; }
.traceitem { display: flex; gap: 10px; padding: 8px 0; }
.dot { width: 8px; height: 8px; border-radius: 50%; background: var(--brand); margin-top: 6px; flex: none; }
@media (max-width: 760px) { .form2 { grid-template-columns: 1fr; } }
</style>
