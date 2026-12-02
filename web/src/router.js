import { createRouter, createWebHashHistory } from 'vue-router'
import { state } from './store'

const routes = [
  { path: '/', name: 'home', component: () => import('./views/Home.vue') },
  { path: '/login', name: 'login', component: () => import('./views/Login.vue') },
  { path: '/register', name: 'register', component: () => import('./views/Register.vue') },
  { path: '/product/:id', name: 'product', component: () => import('./views/ProductDetail.vue') },
  { path: '/orders', name: 'orders', component: () => import('./views/Orders.vue'), meta: { auth: true } },
  { path: '/order/:id', name: 'order', component: () => import('./views/OrderDetail.vue'), meta: { auth: true } },
  { path: '/publish', name: 'publish', component: () => import('./views/Publish.vue'), meta: { auth: true } },
  { path: '/seller', name: 'seller', component: () => import('./views/Seller.vue'), meta: { auth: true } },
  { path: '/profile', name: 'profile', component: () => import('./views/Profile.vue'), meta: { auth: true } },
  { path: '/messages', name: 'messages', component: () => import('./views/Messages.vue'), meta: { auth: true } },
  { path: '/messages/:id', name: 'chat', component: () => import('./views/ChatRoom.vue'), meta: { auth: true } },
  { path: '/aftersale', name: 'aftersale', component: () => import('./views/AfterSale.vue'), meta: { auth: true } },
  { path: '/admin', name: 'admin', component: () => import('./views/Admin.vue'), meta: { auth: true } }
]

const router = createRouter({ history: createWebHashHistory(), routes, scrollBehavior: () => ({ top: 0 }) })

router.beforeEach((to) => {
  if (to.meta.auth && !state.user) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  return true
})

export default router
