<script setup>
import { onMounted, ref } from 'vue'
import { get, toast } from '../api'
import ProductCard from '../components/ProductCard.vue'

const list = ref([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const ids = await get('/api/user/favorites')
    if (!ids || !ids.length) {
      list.value = []
      return
    }
    list.value = await get('/api/product/by-ids?ids=' + ids.join(','))
  } catch (e) {
    toast(e.message)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="topbar">
    <span class="back" @click="$router.back()">‹</span>
    <span class="title">我的喜欢</span>
  </div>

  <div class="grid2">
    <ProductCard v-for="p in list" :key="p.id" :p="p" />
  </div>
  <div v-if="!loading && !list.length" class="empty">还没有喜欢的商品，逛逛「买」吧</div>
</template>
