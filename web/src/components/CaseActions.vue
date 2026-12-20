<script setup>
import { computed, ref } from 'vue'
import { post, toast } from '../api'
import { isStaff, state } from '../store'

const props = defineProps({ ticket: Object, role: String })
const emit = defineEmits(['updated'])
const busy = ref(false)
const decision = ref('')
const remark = ref('')
const tracking = ref('')
const labels = { refund: '仅退款', return: '退货退款', reject: '驳回' }
const canJudge = computed(() => isStaff() && props.role === 'staff' && props.ticket.status === 0)

async function send(action, body, message) {
  if (busy.value) return
  busy.value = true
  try {
    const result = await post('/api/aftersale/' + props.ticket.id + '/' + action, body)
    decision.value = ''
    toast(message)
    emit('updated', result)
  } catch (e) {
    toast(e.message)
  } finally {
    busy.value = false
  }
}

function choose(key) {
  decision.value = key
  remark.value = ''
}

function judge() {
  if (!canJudge.value || !decision.value) return
  send('judge', { decision: decision.value, remark: remark.value.trim() }, '已提交判定')
}

function ship() {
  const no = tracking.value.trim()
  if (!/^[A-Za-z0-9][A-Za-z0-9-]{0,63}$/.test(no)) return toast('单号限字母、数字和连字符')
  if (confirm('请核对退货快递单号 ' + no + '，提交后无法修改。')) {
    send('return-shipment', { trackingNo: no }, '单号已提交，等待商家签收')
  }
}

function receive() {
  if (confirm('已收到单号 ' + props.ticket.returnTrackingNo + ' 的退货？确认后将退款 ¥' + props.ticket.amount + ' 给买家。')) {
    send('confirm-return', {}, '退货已签收，退款成功')
  }
}
</script>

<template>
  <template v-if="canJudge">
    <div class="choices">
      <button v-for="(label, key) in labels" :key="key" class="btn sm"
        :class="decision === key ? 'primary' : key === 'reject' ? 'danger' : 'ghost'"
        :disabled="busy" @click="choose(key)">{{ label }}</button>
    </div>
    <form v-if="decision" class="panel" @submit.prevent="judge">
      <strong>{{ labels[decision] }}</strong>
      <p v-if="decision === 'refund'">确认后将立即退款 ¥{{ ticket.amount }}，买家无需寄回商品。</p>
      <p v-if="decision === 'return'">买家需填写退货单号，商家收到退货并确认后再退款。</p>
      <p v-if="decision === 'reject'">驳回后，订单将恢复到申请售后前的状态。</p>
      <textarea v-model="remark" aria-label="处理说明" maxlength="300" rows="2" placeholder="填写处理说明（选填）"></textarea>
      <div class="choices">
        <button type="button" class="btn ghost sm" :disabled="busy" @click="choose('')">取消</button>
        <button class="btn primary sm" :disabled="busy">确认{{ labels[decision] }}</button>
      </div>
    </form>
  </template>
  <form v-else-if="ticket.status === 2 && !ticket.returnTrackingNo && role === 'mine' && ticket.applicantId === state.user?.id"
    class="panel" @submit.prevent="ship">
    <strong>请寄回商品</strong>
    <p>请先与商家核对退货地址，寄出后填写快递单号。商家签收后将退款。</p>
    <input v-model="tracking" maxlength="64" required aria-label="退货快递单号" placeholder="填写退货快递单号" autocomplete="off">
    <button class="btn primary block" :disabled="busy || !tracking.trim()">提交退货单号</button>
  </form>
  <div v-else-if="ticket.status === 2 && ticket.returnTrackingNo && role === 'seller' && ticket.sellerId === state.user?.id" class="panel">
    <p>收到退货并核对无误后再确认，确认后将退款给买家。</p>
    <button class="btn primary block" :disabled="busy" @click="receive">确认收到退货并退款</button>
  </div>
</template>

<style scoped>
.choices { display:flex; gap:8px; flex-wrap:wrap; margin-top:12px; }
.panel { margin-top:14px; background:#fff7f2; border-radius:12px; padding:14px; }
.panel p { margin:4px 0 12px; color:#725144; font-size:13px; }
input, textarea { display:block; background:white; width:100%; border:1px solid #eed8cd; border-radius:8px; padding:10px; }
input { margin-bottom:12px; }
</style>
