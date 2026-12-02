import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import './style.css'
import { bootstrap } from './store'

bootstrap().finally(() => {
  createApp(App).use(router).mount('#app')
})
