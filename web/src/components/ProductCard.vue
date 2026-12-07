<script setup>
import { computed } from 'vue'
import { mediaUrl } from '../api'

const props = defineProps({
  p: { type: Object, required: true }
})

const cover = computed(() => {
  const p = props.p
  const first = p.images && p.images.length ? p.images[0] : p.coverUrl
  return first ? mediaUrl(first) : ''
})
</script>

<template>
  <router-link class="card-prod" :to="'/p/' + p.id">
    <div class="cover">
      <img v-if="cover" :src="cover" :alt="p.title" loading="lazy" />
      <div v-else class="ph">{{ p.category || '商品' }}</div>
    </div>
    <div class="body">
      <div class="t">{{ p.title }}</div>
      <div class="p">¥{{ Number(p.price).toFixed(2) }}<small> </small></div>
      <div class="meta">
        <span class="tag">{{ p.conditionName || '成色未知' }}</span>
        <span v-if="p.type === 1" class="tag brand">企业</span>
        <span v-if="p.traceable" class="tag trace">已溯源</span>
      </div>
    </div>
  </router-link>
</template>
