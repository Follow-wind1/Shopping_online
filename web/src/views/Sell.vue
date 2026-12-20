<script setup>
import { computed, onMounted, ref } from 'vue'
import { get, post, toast } from '../api'
import ProductCard from '../components/ProductCard.vue'

const list = ref([])
const loading = ref(false)
const tab = ref('on')

const onSale = computed(() => list.value.filter(p => p.status === 1))
const others = computed(() => list.value.filter(p => p.status !== 1))
const shown = computed(() => (tab.value === 'on' ? onSale.value : others.value))

const statusText = { 0: '待审核', 1: '在售', 2: '已下架', 3: '审核驳回', 4: '已售出' }

async function load() {
  loading.value = true
  try {
    list.value = await get('/api/product/mine')
  } catch (e) {
    toast(e.message)
  } finally {
    loading.value = false
  }
}

async function offshelf(p) {
  if (!confirm(`确定下架「${p.title}」吗？`)) return
  try {
    await post(`/api/product/${p.id}/offshelf`)
    toast('已下架')
    load()
  } catch (e) {
    toast(e.message)
  }
}

onMounted(load)
</script>

<template>
  <div class="topbar">
    <span class="title">卖</span>
    <span class="spacer"></span>
    <router-link class="act" to="/aftersale?role=seller">卖家售后</router-link>
    <router-link class="act" to="/publish">＋ 上架商品</router-link>
  </div>

  <div class="filters">
    <button class="chip" :class="{ on: tab === 'on' }" @click="tab = 'on'">在售 {{ onSale.length }}</button>
    <button class="chip" :class="{ on: tab === 'off' }" @click="tab = 'off'">其他 {{ others.length }}</button>
  </div>

  <div v-if="!loading && !shown.length" class="empty">
    {{ tab === 'on' ? '还没有在售商品，点右上角上架一个吧' : '暂无待审核或已下架商品' }}
  </div>

  <div class="grid2">
    <div v-for="p in shown" :key="p.id">
      <ProductCard :p="p" />
      <div style="display:flex;gap:6px;margin:6px 0 10px;align-items:center">
        <span class="tag">{{ statusText[p.status] || '未知' }}</span>
        <span v-if="p.soldCount" class="tag">已售 {{ p.soldCount }}</span>
        <span class="spacer" style="flex:1"></span>
        <button v-if="p.status === 1" class="btn sm ghost" @click="offshelf(p)">下架</button>
        <router-link v-if="p.status !== 1" class="btn sm ghost" :to="'/publish/' + p.id">编辑</router-link>
      </div>
    </div>
  </div>
</template>
