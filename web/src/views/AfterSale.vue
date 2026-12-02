<template>
  <div>
    <div class="between" style="margin-bottom: 12px">
      <h2 style="margin: 0">售后工作台</h2>
      <div class="row">
        <select v-model.number="status" style="width: 160px" @change="load">
          <option :value="-1">全部</option>
          <option :value="0">待处理</option>
          <option :value="1">已退款</option>
          <option :value="2">退货退款中</option>
          <option :value="3">已驳回</option>
          <option :value="4">已关闭</option>
        </select>
        <button @click="load">刷新</button>
      </div>
    </div>

    <div class="card">
      <div v-if="!list.length" class="empty">暂无售后申请</div>
      <table v-else>
        <thead>
          <tr><th>编号</th><th>订单</th><th>类型</th><th>原因</th><th>金额</th><th>状态</th><th></th></tr>
        </thead>
        <tbody>
          <tr v-for="r in list" :key="r.id">
            <td>#{{ r.id }}</td>
            <td>{{ r.orderId }}</td>
            <td><span class="tag">{{ r.typeName }}</span></td>
            <td class="muted">{{ r.reason }}</td>
            <td class="price">{{ r.amount || 0 }}</td>
            <td><span class="tag" :class="r.status === 0 ? 'warn' : r.status === 1 ? 'trace' : 'gray'">{{ r.statusName }}</span></td>
            <td style="text-align: right">
              <template v-if="r.status === 0">
                <button class="ghost" @click="judge(r, 'refund')">仅退款</button>
                <button class="ghost" @click="judge(r, 'return')">退货退款</button>
                <button class="ghost danger" @click="judge(r, 'reject')">驳回</button>
              </template>
              <button v-else-if="r.status === 2" class="ghost" @click="confirmReturn(r)">确认收到退货</button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../api'

const list = ref([])
const status = ref(0)

async function load() {
  try {
    const q = status.value >= 0 ? '?status=' + status.value : ''
    list.value = await api.get('/api/aftersale/list' + q)
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  }
}

async function judge(r, decision) {
  const remark = prompt(decision === 'reject' ? '驳回理由' : '处理备注（可留空）', decision === 'reject' ? '商品描述不符实' : '')
  if (decision === 'reject' && !remark) return
  try {
    await api.post('/api/aftersale/' + r.id + '/judge', { decision, remark: remark || '' })
    window.dispatchEvent(new CustomEvent('app-toast', { detail: '已处理' }))
    await load()
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  }
}

async function confirmReturn(r) {
  try {
    await api.post('/api/aftersale/' + r.id + '/confirm-return')
    window.dispatchEvent(new CustomEvent('app-toast', { detail: '已确认收货并退款' }))
    await load()
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  }
}

onMounted(load)
</script>
