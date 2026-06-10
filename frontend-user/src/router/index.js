import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/', component: () => import('../views/Home.vue') },
  { path: '/login', component: () => import('../views/Login.vue') },
  { path: '/category', component: () => import('../views/Category.vue') },
  { path: '/product/:id', component: () => import('../views/ProductDetail.vue') },
  { path: '/cart', component: () => import('../views/Cart.vue') },
  { path: '/search', component: () => import('../views/Search.vue') },
  { path: '/profile', component: () => import('../views/Profile.vue') },
  { path: '/orders', component: () => import('../views/Orders.vue') },
  { path: '/coupons', component: () => import('../views/Coupons.vue') },
  { path: '/admin/coupon', component: () => import('../views/AdminCoupon.vue') }
]

export default createRouter({
  history: createWebHistory(),
  routes
})
