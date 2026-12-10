<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { get, mediaUrl, toast } from '../api'
import ProductCard from '../components/ProductCard.vue'

const tags = ref([])
const keyword = ref('')
const activeTag = ref('推荐')
const list = ref([])
const total = ref(0)
const page = ref(0)
const size = 20
const loading = ref(false)
const searched = ref(false)

const filters = reactive({
  sort: 'latest',
  condition: 'all'
})

const sortOptions = [
  { v: 'latest', t: '综合' },
  { v: 'priceAsc', t: '价格从低到高' },
  { v: 'priceDesc', t: '价格从高到低' },
  { v: 'sales', t: '销量优先' },
  { v: 'rating', t: '评分优先' }
]

const conditionOptions = [
  { v: 'all', t: '全部成色' },
  { v: 'new', t: '只看新品' },
  { v: 'used', t: '只看二手' }
]

async function loadTags() {
  try {
    tags.value = await get('/api/product/tags')
  } catch (e) {
    tags.value = ['手机', '电脑', '百货', '食品', '水果']
  }
}

async function load(reset = true) {
  if (loading.value) return
  loading.value = true
  if (reset) {
    page.value = 0
    list.value = []
  }
  try {
    const kw = keyword.value.trim()
    const q = new URLSearchParams({
      page: String(page.value),
      size: String(size),
      sort: filters.sort
    })
    if (kw) q.set('keyword', kw)
    if (!kw && activeTag.value !== '推荐') q.set('tag', activeTag.value)
    if (filters.condition !== 'all') q.set('condition', filters.condition)
    const r = await get('/api/product/list?' + q.toString())
    const rows = r.list || []
    list.value = reset ? rows : list.value.concat(rows)
    total.value = r.total || 0
    page.value += 1
  } catch (e) {
    toast(e.message)
  } finally {
    loading.value = false
  }
}

function pickTag(t) {
  activeTag.value = t
  keyword.value = ''
  searched.value = false
  load()
}

function doSearch() {
  searched.value = !!keyword.value.trim()
  load()
}

function clearSearch() {
  keyword.value = ''
  searched.value = false
  activeTag.value = '推荐'
  filters.sort = 'latest'
  filters.condition = 'all'
  load()
}

onMounted(() => {
  // 支持 #/buy?keyword=书&tag=图书&condition=used 直接带条件进入（便于分享/演示）
  const q = useRoute().query
  if (q.keyword) {
    keyword.value = String(q.keyword)
    searched.value = true
  }
  if (q.tag) activeTag.value = String(q.tag)
  if (q.condition) filters.condition = String(q.condition)
  if (q.sort) filters.sort = String(q.sort)
  loadTags()
  load()
})
</script>

<template>
  <div class="searchbar">
    <div class="box">
      <span>🔍</span>
      <input
        v-model="keyword"
        placeholder="搜索商品或标签"
        @keyup.enter="doSearch"
      />
      <span v-if="keyword" @click="clearSearch">✕</span>
    </div>
    <span class="go" @click="doSearch">搜索</span>
  </div>

  <div v-if="!searched" class="chips">
    <button class="chip" :class="{ on: activeTag === '推荐' }" @click="pickTag('推荐')">推荐</button>
    <button
      v-for="t in tags"
      :key="t"
      class="chip"
      :class="{ on: activeTag === t }"
      @click="pickTag(t)"
    >{{ t }}</button>
  </div>

  <div v-if="searched" class="filters">
    <select v-model="filters.sort" @change="load()">
      <option v-for="o in sortOptions" :key="o.v" :value="o.v">{{ o.t }}</option>
    </select>
    <select v-model="filters.condition" @change="load()">
      <option v-for="o in conditionOptions" :key="o.v" :value="o.v">{{ o.t }}</option>
    </select>
    <span class="tag" @click="clearSearch">返回品类</span>
  </div>

  <div class="grid2">
    <ProductCard v-for="p in list" :key="p.id" :p="p" />
  </div>

  <div v-if="!loading && !list.length" class="empty">没有找到商品，换个关键词试试</div>
  <div v-if="loading" class="empty">加载中…</div>
  <div v-if="!loading && list.length < total" class="empty" @click="load(false)">点击加载更多</div>
</template>
