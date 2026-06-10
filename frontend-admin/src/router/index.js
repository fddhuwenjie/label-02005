import { createRouter, createWebHistory } from 'vue-router'
import api from '../api'

const routes = [
  { path: '/', redirect: '/coupon' },
  { path: '/coupon', component: () => import('../views/CouponManage.vue') },
  { path: '/login', component: () => import('../views/Login.vue') }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach(async (to, from, next) => {
  if (to.path === '/login') return next()
  try {
    const res = await api.getUserInfo()
    if (res.data.code === 200) return next()
    return next('/login')
  } catch {
    return next('/login')
  }
})

export default router
