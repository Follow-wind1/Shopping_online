<template>
  <div>
    <section class="card hero">
      <div class="between" style="gap: 18px; flex-wrap: wrap">
        <div>
          <h2 style="margin: 0 0 6px">支持订单溯源的二手交易</h2>
          <p class="muted" style="margin: 0">个人卖家可关联自己购买企业商品的历史订单，买家据此判断商品来源。</p>
        </div>
        <router-link to="/publish"><button class="primary">发布商品</button></router-link>
      </div>
    </section>

    <section class="card" style="margin-top: 14px">
      <div class="searchbar">
        <input v-model="keyword" placeholder="搜索商品标题或描述" @keyup.enter="search(1)" />
        <select v-model="type">
          <option value="">全部类型</option>
          <option :value="0">个人商品</option>
          <option :value="1">企业商品</option>
        </select>
        <select v-model="category">
          <option value="">全部分类</option>
          <option v-for="c in categories" :key="c" :value="c">{{ c }}</option>
        </select>
        <label class="row" style="gap: 6px; white-space: nowrap">
          <input type="checkbox" v-model="traceable" style="width: 16px" />只看已溯源
        </label>
        <button class="primary" @click="search(1)">搜索</button>
      </div>
    </section>

    <div v-if="loading" class="empty">加载中…</div>
    <div v-else-if="!list.length" class="empty">没有找到商品</div>
    <div v-else class="grid" style="margin-top: 14px">
      <ProductCard v-for="p in list" :key="p.id" :p="p" />
    </div>

    <div v-if="total > size" class="row" style="justify-content: center; margin-top: 18px">
      <button :disabled="page <= 1" @click="search(page - 1)">上一页</button>
      <span class="muted">第 {{ page }} / {{ pages }} 页 · 共 {{ total }} 件</span>
      <button :disabled="page >= pages" @click="search(page + 1)">下一页</button>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { api } from '../api'
import ProductCard from '../components/ProductCard.vue'

const keyword = ref('')
const type = ref('')
const category = ref('')
const traceable = ref(false)
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(12)
const loading = ref(false)
const categories = ref(['数码', '家电', '图书', '服饰', '家居'])

const pages = computed(() => Math.max(1, Math.ceil(total.value / size.value)))

async function search(p) {
  page.value = p
  loading.value = true
  try {
    const q = new URLSearchParams()
    if (keyword.value) q.set('keyword', keyword.value)
    if (type.value !== '') q.set('type', type.value)
    if (category.value) q.set('category', category.value)
    if (traceable.value) q.set('traceable', 'true')
    q.set('page', p - 1)
    q.set('size', size.value)
    const r = await api.get('/api/product/list?' + q.toString())
    list.value = r.list || []
    total.value = r.total || 0
  } catch (e) {
    window.dispatchEvent(new CustomEvent('app-toast', { detail: e.message }))
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  search(1)
  api.get('/api/product/categories').then((r) => { if (r && r.length) categories.value = r }).catch(() => {})
})
</script>

<style scoped>
.hero { background: linear-gradient(120deg, #eef3ff, #fbf1ff); }
.searchbar { display: grid; grid-template-columns: 1.6fr .8fr .8fr auto auto; gap: 10px; align-items: center; }
@media (max-width: 760px) { .searchbar { grid-template-columns: 1fr; } }
</style>
