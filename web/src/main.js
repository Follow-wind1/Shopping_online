import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import './style.css'
import { bootstrap, state } from './store'

// Render the recovery UI immediately. A stale server address must not prevent
// the user from opening the server settings page. Protected routes still wait
// for the short login-state check in the router guard.
createApp(App).use(router).mount('#app')
bootstrap().catch(() => {
  state.ready = true
})
