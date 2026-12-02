<template>
  <div style="max-width: 720px; margin: 0 auto">
    <div class="card">
      <h2 style="margin-top: 0">发布商品</h2>
      <p class="muted" style="margin-top: 0">企业商品需要先成为企业卖家；个人商品可关联自己已完成的企业商品订单作为溯源凭证。</p>

      <label class="field"><span>标题</span><input v-model="form.title" maxlength="60" placeholder="如 索尼 WH-1000XM4 头戴降噪耳机" /></label>
      <label class="field"><span>描述</span><textarea v-model="form.description" rows="3" placeholder="使用时长、附件、瑕疵等"></textarea></label>

      <div class="form2">
        <label class="field"><span>分类</span>
          <select v-model="form.category">
            <option value="">未分类</option>
            <option v-for="c in categories" :key="c" :value="c">{{ c }}</option>
          </select>
        </label>
        <label class="field"><span>价格（元）</span><input v-model.number="form.price" type="number" min="0.01" step="0.01" /></label>
        <label class="field"><span>成色</span>
          <select v-model.number="form.itemCondition">
            <option :value="1">全新</option>
            <option :value="2">几乎全新</option>
            <option :value="3">轻微使用</option>
            <option :value="4">明显使用</option>
          </select>
        </label>
        <label class="field"><span>库存</span><input v-model.number="form.stock" type="number" min="1" /></label>
        <label class="field"><span>商品类型</span>
          <select v-model.number="form.type">
            <option :value="0">个人商品</option>
            <option :value="1">企业商品（需企业卖家资格）</option>
          </select>
        </label>
        <label class="field"><span>封面图链接（选填）</span><input v-model="form.coverUrl" placeholder="https://..." /></label>
      </div>

      <div v-if="form.type === 0" class="tracebox">
        <div class="between">
          <strong>关联历史订单（溯源）</strong>
          <button class="ghost" @click="loadCandidates">{{ candidates.length ? '刷新' : '查询可关联订单' }}</button>
        </div>
        <p class="muted" style="margin: 6px 0 10px; font-size: 13px">
          只列出「我买的、已完成、企业商品」的订单；选中后商品会标记为「已溯源」。
        </p>
        <div v-if="candidateLoaded && !candidates.length" class="empty" style="padding: 16px 0">没有符合条件的订单</div>
        <div v-for="c in candidates" :key="c.id" class="cand" :class="{ active: form.traceableOrderId === c.id }" @click="pick(c)">
          <div class="between">
            <span>{{ c.firstItemName || ('订单 ' + c.orderNo) }}</span>
            <span class="muted">¥{{ c.totalAmount }}</span>
          </div>
          <div class="muted" style="font-size: 12px">{{ c.orderNo }} · {{ (c.createdAt || '').slice(0, 10) }}</div>
        </div>
        <button v-if="form.traceableOrderId" class="ghost" @click="form.traceableOrderId = null">取消关联</button>
      </div>

      <div class="row" style="justify-content: flex-end; margin-top: 8px">
        <button @click="$router.back()">取消</button>
        <button class="primary" :disabled="busy" @click="submit">{{ busy ? '提交中…' : '提交审核' }}</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../api'

const router = useRouter()
const busy = ref(false)
const categories = ref(['数码', '家电', '图书', '服饰', '家居'])
const candidates = ref([])
const candidateLoaded = ref(false)
const form = reactive({
  title: '', description: '', category: '', price: null, itemCondition: 2,
  type: 0, stock: 1, coverUrl: '', traceableOrderId: null
})

async function loadCandidates() {
  try {
    const rows = await api.get('/api/order/buyer')
    candidates.value = (rows || []).filter((o) => o.status === 3 && (o.items || []).some((i) => i.productType === 1))
    candidateLoaded.value = true
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  }
}

function pick(c) {
  form.traceableOrderId = c.id
}

async function submit() {
  busy.value = true
  try {
    const body = { ...form }
    if (!body.traceableOrderId) delete body.traceableOrderId
    const p = await api.post('/api/product', body)
    window.dispatchEvent(new CustomEvent('app-toast', { detail: '已提交，等待管理员审核' }))
    router.push('/product/' + p.id)
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  } finally {
    busy.value = false
  }
}

onMounted(() => {
  api.get('/api/product/categories').then((r) => { if (r && r.length) categories.value = r }).catch(() => {})
})
</script>

<style scoped>
.form2 { display: grid; grid-template-columns: 1fr 1fr; gap: 0 16px; }
.tracebox { border: 1px dashed var(--line); border-radius: 10px; padding: 12px; margin: 4px 0 12px; }
.cand { border: 1px solid var(--line); border-radius: 8px; padding: 10px; margin-bottom: 8px; cursor: pointer; }
.cand.active { border-color: var(--brand); background: #f5f8ff; }
@media (max-width: 760px) { .form2 { grid-template-columns: 1fr; } }
</style>
