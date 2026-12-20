import { createRouter, createWebHashHistory } from 'vue-router'
import { bootstrap, state } from './store'

const routes = [
  { path: '/', redirect: '/buy' },
  { path: '/buy', component: () => import('./views/Buy.vue'), meta: { tab: 'buy' } },
  { path: '/sell', component: () => import('./views/Sell.vue'), meta: { tab: 'sell', auth: true } },
  { path: '/chat', component: () => import('./views/ChatList.vue'), meta: { tab: 'chat', auth: true } },
  { path: '/me', component: () => import('./views/Me.vue'), meta: { tab: 'me' } },

  { path: '/login', component: () => import('./views/Login.vue') },
  { path: '/register', component: () => import('./views/Register.vue') },

  { path: '/p/:id', component: () => import('./views/ProductDetail.vue') },
  { path: '/publish', component: () => import('./views/Publish.vue'), meta: { auth: true } },
  { path: '/publish/:id', component: () => import('./views/Publish.vue'), meta: { auth: true } },

  { path: '/orders', component: () => import('./views/Orders.vue'), meta: { auth: true } },
  { path: '/order/:id', component: () => import('./views/OrderDetail.vue'), meta: { auth: true } },
  { path: '/favorites', component: () => import('./views/Favorites.vue'), meta: { auth: true } },

  { path: '/chat/:id', component: () => import('./views/ChatRoom.vue'), meta: { auth: true } },

  { path: '/profile', component: () => import('./views/Profile.vue'), meta: { auth: true } },
  { path: '/seller-apply', component: () => import('./views/SellerApply.vue'), meta: { auth: true } },
  { path: '/aftersale', component: () => import('./views/AfterSale.vue'), meta: { auth: true } },
  { path: '/aftersale/:id', component: () => import('./views/AfterSaleDetail.vue'), meta: { auth: true } },
  { path: '/aftersale/:id/chat', component: () => import('./views/AfterSaleChat.vue'), meta: { auth: true } },
  { path: '/admin', component: () => import('./views/Admin.vue'), meta: { auth: true } },
  { path: '/software', component: () => import('./views/Software.vue') },
  { path: '/server', component: () => import('./views/Server.vue') }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach(async (to) => {
  if (to.meta.auth && !state.ready) {
    await bootstrap()
  }
  if (to.meta.auth && !state.user) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  return true
})

export default router
