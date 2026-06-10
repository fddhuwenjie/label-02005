import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
  withCredentials: true
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response) {
      const status = error.response.status
      if (status === 401) {
        ElMessage.warning('请先登录')
        localStorage.removeItem('admin_token')
        router.push('/login')
      } else if (status >= 500) {
        ElMessage.error('服务器错误')
      }
    } else if (error.code === 'ECONNABORTED') {
      ElMessage.error('请求超时')
    }
    return Promise.reject(error)
  }
)

export default {
  login: (data) => api.post('/user/login', data),
  logout: () => api.post('/user/logout'),

  getAdminCoupons: () => api.get('/admin/coupon/list'),
  getAdminCouponDetail: (id) => api.get(`/admin/coupon/detail/${id}`),
  createCoupon: (data) => api.post('/admin/coupon/create', data),
  updateCouponStatus: (id, status) => api.put(`/admin/coupon/status/${id}`, null, { params: { status } }),
  grantCoupon: (data) => api.post('/admin/coupon/grant', data)
}
