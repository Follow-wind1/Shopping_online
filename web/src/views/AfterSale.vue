<script setup>
import { onMounted, ref } from 'vue'
import { get, post, toast } from '../api'
import { isStaff } from '../store'

const role = ref(isStaff() ? 'staff' : 'mine')
const mine = ref([])
const workbench = ref([])
const status = ref(0)
const loading = ref(false)

const statusText = { 0: '待处理', 1: '已退款', 2: '退货退款中', 3: '已驳回', 4: '已关闭' }

async function load() {
  loading.value = true
  try {
    if (role.value === 'staff') workbench.value = await get('/api/aftersale/list?status=' + status.value)
    else mine.value = await get('/api/aftersale/mine')
  } catch (e) {
    toast(e.message)
  } finally {
    loading.value = false
  }
}

function switchRole(r) {
  role.value = r
  load()
}

async function judge(a, decision) {
  const labels = { refund: '仅退款', return: '退货退款', reject: '驳回' }
  const remark = prompt(`${labels[decision]}：请填写处理说明`, decision === 'reject' ? '商品描述与实际情况不符' : '同意买家申请')
  if (remark === null) return
  try {
    await post(`/api/aftersale/${a.id}/judge`, { decision, remark })
    toast('已处理')
    load()
  } catch (e) {
    toast(e.message)
  }
}

async function confirmReturn(a) {
  try {
    await post(`/api/aftersale/${a.id}/confirm-return`, {})
    toast('已确认收货并退款')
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
    <span class="title">售后</span>
    <span class="spacer"></span>
    <span class="act" @click="load">刷新</span>
  </div>

  <div class="chips" v-if="isStaff()">
    <button class="chip" :class="{ on: role === 'staff' }" @click="switchRole('staff')">工作台</button>
    <button class="chip" :class="{ on: role === 'mine' }" @click="switchRole('mine')">我的申请</button>
  </div>

  <template v-if="role === 'staff'">
    <div class="filters">
      <select v-model.number="status" @change="load()">
        <option :value="0">待处理</option>
        <option :value="1">已退款</option>
        <option :value="2">退货退款中</option>
        <option :value="3">已驳回</option>
      </select>
    </div>
    <div v-if="!loading && !workbench.length" class="empty">暂无售后申请</div>
    <div v-for="a in workbench" :key="a.id" class="card">
      <div style="display:flex;justify-content:space-between">
        <span style="font-size:13px;color:#8d949f">订单 #{{ a.orderId }} · {{ a.type === 0 ? '退款' : '投诉' }}</span>
        <span class="tag" :class="{ warn: a.status === 0, trace: a.status === 1 }">{{ statusText[a.status] }}</span>
      </div>
      <div style="font-size:13px;margin-top:6px">{{ a.reason }}</div>
      <div style="font-size:12px;color:#8d949f;margin-top:4px">金额 ¥{{ a.amount }} · 申请人 #{{ a.applicantId }}</div>
      <div v-if="a.status === 0" style="display:flex;gap:6px;margin-top:10px;flex-wrap:wrap">
        <button class="btn primary sm" @click="judge(a, 'refund')">仅退款</button>
        <button class="btn ghost sm" @click="judge(a, 'return')">退货退款</button>
        <button class="btn danger sm" @click="judge(a, 'reject')">驳回</button>
      </div>
      <div v-if="a.status === 2" style="margin-top:10px">
        <button class="btn primary sm" @click="confirmReturn(a)">确认收到退货并退款</button>
      </div>
    </div>
  </template>

  <template v-else>
    <div v-if="!loading && !mine.length" class="empty">还没有提交过售后申请</div>
    <div v-for="a in mine" :key="a.id" class="card">
      <div style="display:flex;justify-content:space-between">
        <span style="font-size:13px;color:#8d949f">订单 #{{ a.orderId }} · {{ a.type === 0 ? '退款' : '投诉' }}</span>
        <span class="tag">{{ statusText[a.status] }}</span>
      </div>
      <div style="font-size:13px;margin-top:6px">{{ a.reason }}</div>
      <div v-if="a.remark" style="font-size:12px;color:#8d949f;margin-top:4px">客服说明：{{ a.remark }}</div>
    </div>
  </template>
</template>
