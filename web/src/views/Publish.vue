<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { get, mediaUrl, post, put, toast, upload, compressImage } from '../api'
import { state, isAdmin } from '../store'

const route = useRoute()
const router = useRouter()
const editId = route.params.id
const editing = computed(() => !!editId)

const TAGS = ref(['手机', '电脑', '数码配件', '家电', '百货', '食品', '水果', '服饰', '鞋包', '图书', '美妆', '母婴', '运动', '家居', '其他'])
const CATEGORIES = ['手机', '电脑', '数码配件', '家电', '百货', '食品', '水果', '服饰', '鞋包', '图书', '美妆', '母婴', '运动', '家居', '其他']

const form = reactive({
  title: '',
  description: '',
  category: '百货',
  price: '',
  itemCondition: 2,
  stock: 1,
  type: 0,
  tags: [],
  images: [],
  videoUrl: '',
  traceableOrderId: null
})

const traceOrders = ref([])
const showOrders = ref(false)
const uploading = ref(false)
const saving = ref(false)

const canEnterprise = computed(() => state.user && (state.user.role === 1 || state.user.role === 3))

async function loadTraceOrders() {
  try {
    traceOrders.value = await get('/api/product/traceable-orders')
    showOrders.value = true
  } catch (e) {
    toast(e.message)
  }
}

const brokenImgs = ref([])
function imgError(u) {
  if (!brokenImgs.value.includes(u)) brokenImgs.value.push(u)
  toast('这张图加载失败，请删除后重新上传')
}

function pickImages(e) {
  const files = Array.from(e.target.files || [])
  files.forEach(async (f) => {
    if (form.images.length >= 9) {
      toast('最多上传 9 张图片')
      return
    }
    uploading.value = true
    try {
      const url = await upload(await compressImage(f))
      form.images.push(url)
    } catch (err) {
      toast(err.message)
    } finally {
      uploading.value = false
    }
  })
  e.target.value = ''
}

async function pickVideo(e) {
  const f = e.target.files && e.target.files[0]
  e.target.value = ''
  if (!f) return
  uploading.value = true
  try {
    form.videoUrl = await upload(f)
  } catch (err) {
    toast(err.message)
  } finally {
    uploading.value = false
  }
}

function toggleTag(t) {
  const i = form.tags.indexOf(t)
  if (i >= 0) form.tags.splice(i, 1)
  else if (form.tags.length >= 5) toast('最多选择 5 个标签')
  else form.tags.push(t)
}

function chooseOrder(o) {
  form.traceableOrderId = o.id
  showOrders.value = false
}

const chosenOrder = computed(() => traceOrders.value.find(o => o.id === form.traceableOrderId))

async function submit() {
  if (form.title.trim().length < 4) return toast('标题至少 4 个字')
  if (!form.description.trim()) return toast('请填写商品描述')
  if (!(Number(form.price) > 0)) return toast('请填写正确的价格')
  if (form.images.length < 1) return toast('至少上传 1 张商品图片')
  if (form.images.length + (form.videoUrl ? 1 : 0) > 9) return toast('图片与视频合计不超过 9 个')
  if (!form.tags.length) return toast('请至少选择 1 个标签')

  saving.value = true
  const body = {
    title: form.title.trim(),
    description: form.description.trim(),
    category: form.category,
    price: Number(form.price),
    itemCondition: form.itemCondition,
    stock: Number(form.stock) || 1,
    type: form.type,
    tags: form.tags,
    images: form.images,
    videoUrl: form.videoUrl || null,
    traceableOrderId: form.traceableOrderId || null
  }
  try {
    if (editing.value) {
      await put('/api/product/' + editId, body)
      toast('已保存')
    } else {
      await post('/api/product', body)
      toast('已提交，等待管理员审核')
    }
    router.replace('/sell')
  } catch (e) {
    toast(e.message)
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  if (editing.value) {
    try {
      const r = await get('/api/product/detail/' + editId)
      const p = r.product
      Object.assign(form, {
        title: p.title,
        description: p.description,
        category: p.category || '百货',
        price: p.price,
        itemCondition: p.itemCondition || 2,
        stock: p.stock,
        type: p.type || 0,
        tags: p.tags || [],
        images: p.images || [],
        videoUrl: p.videoUrl || '',
        traceableOrderId: p.sourceOrderId || null
      })
    } catch (e) {
      toast(e.message)
    }
  }
})
</script>

<template>
  <div class="topbar">
    <span class="back" @click="router.back()">‹</span>
    <span class="title">{{ editing ? '编辑商品' : '上架商品' }}</span>
  </div>

  <div class="page">
    <div class="card" style="margin:0 0 12px">
      <h3>图片与视频</h3>
      <div class="uploader">
        <div v-for="(u, i) in form.images" :key="u + i" class="cell">
          <img :src="mediaUrl(u)" @error="imgError(u)" />
          <span class="del" @click="form.images.splice(i, 1)">✕</span>
        </div>
        <label v-if="form.images.length < 9" class="cell">
          ＋
          <input type="file" accept="image/*" multiple style="display:none" @change="pickImages" />
        </label>
        <div v-if="form.videoUrl" class="cell" style="background:#000">
          <video :src="mediaUrl(form.videoUrl)" style="width:100%;height:100%;object-fit:cover"></video>
          <span class="del" @click="form.videoUrl = ''">✕</span>
        </div>
        <label v-else-if="!form.videoUrl && form.images.length + 1 <= 9" class="cell" style="font-size:12px;display:flex;flex-direction:column;gap:2px">
          ▶ 视频
          <input type="file" accept="video/*" style="display:none" @change="pickVideo" />
        </label>
      </div>
      <p style="color:#8d949f;font-size:12px;margin:8px 0 0">至少 1 张图片；图片 + 视频合计不超过 9 个，视频最多 1 个。</p>
    </div>

    <div class="field">
      <label>标题</label>
      <input v-model="form.title" maxlength="40" placeholder="例如：索尼 WH-1000XM4 头戴式降噪耳机" />
    </div>

    <div class="field">
      <label>详细描述</label>
      <textarea v-model="form.description" placeholder="使用时长、成色、配件、瑕疵等，越详细越好卖"></textarea>
    </div>

    <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px">
      <div class="field">
        <label>分类</label>
        <select v-model="form.category">
          <option v-for="c in CATEGORIES" :key="c" :value="c">{{ c }}</option>
        </select>
      </div>
      <div class="field">
        <label>价格（元）</label>
        <input v-model="form.price" type="number" min="0" placeholder="0.00" />
      </div>
      <div class="field">
        <label>成色</label>
        <select v-model.number="form.itemCondition">
          <option :value="1">全新</option>
          <option :value="2">几乎全新</option>
          <option :value="3">轻微使用</option>
          <option :value="4">明显使用</option>
        </select>
      </div>
      <div class="field">
        <label>库存</label>
        <input v-model.number="form.stock" type="number" min="1" />
      </div>
    </div>

    <div class="field">
      <label>商品类型</label>
      <select v-model.number="form.type">
        <option :value="0">个人商品</option>
        <option :value="1" :disabled="!canEnterprise">企业商品（需企业卖家）</option>
      </select>
      <p v-if="!canEnterprise" style="color:#8d949f;font-size:12px;margin:6px 0 0">
        企业商品需要先申请成为企业卖家（在「我的 → 申请成为企业卖家」）。
      </p>
    </div>

    <div class="field">
      <label>标签（最多 5 个，用于买家筛选）</label>
      <div style="display:flex;flex-wrap:wrap;gap:8px">
        <button v-for="t in TAGS" :key="t" class="chip" :class="{ on: form.tags.includes(t) }" @click="toggleTag(t)">{{ t }}</button>
      </div>
    </div>

    <div class="card" style="margin:0 0 12px">
      <div style="display:flex;justify-content:space-between;align-items:center">
        <h3 style="margin:0">关联历史订单（溯源）</h3>
        <button class="btn sm ghost" @click="loadTraceOrders">选择订单</button>
      </div>
      <p style="color:#8d949f;font-size:12px;margin:8px 0 0">
        仅可关联「我买到的」中已完成、且商品全部为企业商品的订单；同一订单只能被使用一次。
      </p>
      <div v-if="chosenOrder" style="margin-top:8px;font-size:13px;color:#1a9c53">
        已选择：{{ chosenOrder.orderNo }}（{{ chosenOrder.summary }}）
        <span style="color:#8d949f;margin-left:6px" @click="form.traceableOrderId = null">取消</span>
      </div>
    </div>

    <button class="btn primary block" :disabled="saving || uploading" style="height:46px" @click="submit">
      {{ saving ? '提交中…' : (editing ? '保存修改' : '提交审核') }}
    </button>
  </div>

  <div v-if="showOrders" style="position:fixed;inset:0;background:rgba(0,0,0,.45);z-index:60;display:flex;align-items:flex-end" @click.self="showOrders = false">
    <div style="width:100%;max-width:520px;margin:0 auto;background:#fff;border-radius:16px 16px 0 0;padding:16px;max-height:70vh;overflow-y:auto">
      <h3 style="margin:0 0 8px">选择可溯源的订单</h3>
      <div v-if="!traceOrders.length" class="empty">暂无可用的已完成企业商品订单</div>
      <div v-for="o in traceOrders" :key="o.id" class="row" style="cursor:pointer" @click="!o.used && chooseOrder(o)">
        <div class="grow">
          <div style="font-size:13px;font-weight:600">{{ o.orderNo }}</div>
          <div style="font-size:12px;color:#8d949f">{{ o.summary }} · ¥{{ o.totalAmount }}</div>
        </div>
        <span class="tag" :class="{ warn: o.used }">{{ o.used ? '已被使用' : '可用' }}</span>
      </div>
    </div>
  </div>
</template>
