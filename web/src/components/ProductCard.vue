<template>
  <router-link :to="'/product/' + p.id" class="card cardlink">
    <div class="thumb">{{ p.category || '商品' }}</div>
    <div style="margin-top: 10px">
      <div class="title">{{ p.title }}</div>
      <div class="row" style="margin-top: 6px; gap: 6px; flex-wrap: wrap">
        <span class="price">{{ p.price }}</span>
        <span class="tag gray">{{ p.type === 1 ? '企业商品' : '个人商品' }}</span>
        <span v-if="p.traceable" class="tag trace">已溯源</span>
      </div>
      <div class="muted" style="margin-top: 6px; font-size: 12px">成色 {{ conditionText }} · 库存 {{ p.stock }}</div>
    </div>
  </router-link>
</template>

<script setup>
import { computed } from 'vue'
const props = defineProps({ p: { type: Object, required: true } })
const conditions = ['', '全新', '几乎全新', '轻微使用', '明显使用']
const conditionText = computed(() => conditions[props.p.itemCondition] || '—')
</script>

<style scoped>
.cardlink { display: block; transition: box-shadow .15s; }
.cardlink:hover { box-shadow: 0 6px 18px rgba(31, 36, 48, .08); }
.title { font-weight: 600; line-height: 1.4; min-height: 40px; }
</style>
