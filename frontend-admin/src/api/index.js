import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
  withCredentials: true
})

api.interceptors.response.use(
  (res) => res,
  (err) => {
    if (err.response && err.response.status === 401) {
      window.location.href = '/login'
    }
    return Promise.reject(err)
  }
)

export default {
  login: (data) => api.post('/user/login', data),
  getUserInfo: () => api.get('/user/info'),
  logout: () => api.post('/user/logout'),

  getCouponList: () => api.get('/coupon/list'),
  getCouponDetail: (id) => api.get(`/coupon/detail/${id}`),
  createCoupon: (data) => api.post('/coupon/create', data),
  updateCoupon: (data) => api.put('/coupon/update', data),
  deleteCoupon: (id) => api.delete(`/coupon/delete/${id}`),
  toggleCouponStatus: (id) => api.put(`/coupon/toggle-status/${id}`),
  distributeCoupon: (data) => api.post('/coupon/distribute', data)
}
