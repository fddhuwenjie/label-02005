import axios from 'axios'
import toast from '../utils/toast'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
  withCredentials: true
})

/** 需要登录才能访问的接口路径，401 时自动提示并跳转登录 */
const authPaths = ['/cart/', '/order/', '/comment/add', '/comment/delete', '/user/update']

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response) {
      const status = error.response.status
      const url = error.config?.url || ''
      if (status === 401 && authPaths.some(p => url.includes(p))) {
        toast.warning('请先登录')
        setTimeout(() => { window.location.href = '/login' }, 800)
      } else if (status >= 500) {
        console.error('服务器错误:', error.response.data)
      }
    } else if (error.code === 'ECONNABORTED') {
      console.error('请求超时')
    }
    return Promise.reject(error)
  }
)

export default {
  login: (data) => api.post('/user/login', data),
  register: (data) => api.post('/user/register', data),
  getUserInfo: () => api.get('/user/info'),
  updateProfile: (data) => api.put('/user/update', data),
  logout: () => api.post('/user/logout'),
  getCategories: () => api.get('/category/list'),
  getProducts: (categoryId) => api.get('/product/list', { params: { categoryId } }),
  getProductDetail: (id) => api.get(`/product/detail/${id}`),
  searchProducts: (keyword) => api.get('/product/search', { params: { keyword } }),
  getCart: () => api.get('/cart/list'),
  addToCart: (data) => api.post('/cart/add', data),
  updateCart: (id, quantity) => api.put(`/cart/update/${id}`, { quantity }),
  deleteCart: (id) => api.delete(`/cart/delete/${id}`),
  clearCart: () => api.delete('/cart/clear'),
  getComments: (productId) => api.get(`/comment/list/${productId}`),
  addComment: (data) => api.post('/comment/add', data),
  deleteComment: (id) => api.delete(`/comment/delete/${id}`),
  checkout: (data) => api.post('/order/checkout', data || {}),
  payOrder: (id) => api.post(`/order/pay/${id}`),
  cancelOrder: (id) => api.post(`/order/cancel/${id}`),
  getOrders: () => api.get('/order/list'),
  getOrderDetail: (id) => api.get(`/order/detail/${id}`),
  hasPurchased: (productId) => api.get(`/order/hasPurchased/${productId}`),
  getAvailableCoupons: () => api.get('/coupon/available'),
  receiveCoupon: (id) => api.post(`/coupon/receive/${id}`),
  getMyCoupons: (status) => api.get('/user/coupon/list', { params: { status } }),
  getCouponsForOrder: (amount, userCouponId) => api.post('/user/coupon/availableForOrder', { amount, userCouponId })
}
