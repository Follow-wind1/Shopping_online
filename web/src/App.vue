<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { state, logout } from './store'

const route = useRoute()
const router = useRouter()
const toastText = ref('')

const tab = computed(() => route.meta.tab || '')
const showTab = computed(() => !!route.meta.tab)

const tabs = [
  { key: 'buy', label: '买', ico: '🛍' },
  { key: 'sell', label: '卖', ico: '🏷' },
  { key: 'chat', label: '聊天', ico: '💬' },
  { key: 'me', label: '我的', ico: '👤' }
]

function go(t) {
  const target = '/' + t.key
  if (t.key !== 'buy' && t.key !== 'me' && !state.user) {
    router.push({ path: '/login', query: { redirect: target } })
    return
  }
  router.push(target)
}

onMounted(() => {
  window.addEventListener('app-toast', (e) => {
    toastText.value = e.detail
    setTimeout(() => { toastText.value = '' }, 2200)
  })
})
</script>

<template>
  <div class="shell" :class="{ 'no-tab': !showTab }">
    <router-view v-slot="{ Component }">
      <component :is="Component" />
    </router-view>

    <nav v-if="showTab" class="tabbar">
      <button v-for="t in tabs" :key="t.key" :class="{ on: tab === t.key }" @click="go(t)">
        <span class="ico">{{ t.ico }}</span>
        <span>{{ t.label }}</span>
      </button>
    </nav>

    <div v-if="toastText" class="toast">{{ toastText }}</div>
  </div>
</template>
