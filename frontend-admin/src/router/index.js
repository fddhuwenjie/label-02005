import { createRouter, createWebHistory } from 'vue-router'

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
  if (to.path === '/login') {
    next()
    return
  }
  try {
    const api = (await import('../api')).default
    const res = await api.getUserInfo()
    if (res.data.code === 200) {
      next()
    } else {
      next('/login')
    }
  } catch (e) {
    next('/login')
  }
})

export default router
