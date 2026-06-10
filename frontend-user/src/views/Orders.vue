<template>
  <div class="orders-page">
    <h2>我的订单</h2>
    <div v-if="orders.length" class="order-list">
      <div v-for="order in orders" :key="order.id" class="order-card card">
        <div class="order-header">
          <span class="order-no">订单号：{{ order.orderNo }}</span>
          <span class="order-status">{{ statusText(order.status) }}</span>
          <span class="order-time">{{ formatTime(order.createdAt) }}</span>
        </div>
        <div class="order-items">
          <div v-for="item in order.items" :key="item.id" class="order-item">
            <img :src="item.productImage" :alt="item.productName"
                 @click="$router.push(`/product/${item.productId}`)"
                 @error="e => e.target.style.display='none'" />
            <div class="item-info">
              <div class="item-name">{{ item.productName }}</div>
              <div class="item-detail">¥{{ item.price }} × {{ item.quantity }}</div>
            </div>
            <button v-if="order.status === 3" class="btn btn-outline btn-sm" @click="openComment(item)">评价</button>
          </div>
        </div>
        <div class="order-footer">
          <div class="footer-amounts">
            <div class="amount-line">商品金额：¥{{ Number(order.totalAmount).toFixed(2) }}</div>
            <div class="amount-line discount-line" v-if="order.couponDiscount && Number(order.couponDiscount) > 0">
              优惠券：-¥{{ Number(order.couponDiscount).toFixed(2) }}
            </div>
            <div class="amount-line pay-line">实付金额：<span class="order-total">¥{{ Number(order.payAmount || order.totalAmount).toFixed(2) }}</span></div>
          </div>
          <div class="footer-actions">
            <button v-if="order.status === 0 || order.status === 1" class="btn btn-outline btn-sm" @click="handleCancel(order.id)">取消订单</button>
            <button v-if="order.status === 0" class="btn btn-primary btn-sm" @click="handlePay(order.id)">立即支付</button>
          </div>
        </div>
      </div>
    </div>
    <div v-else-if="!loading" class="empty card">
      <p>暂无订单</p>
      <router-link to="/" class="btn btn-primary">去逛逛</router-link>
    </div>
    <p v-else class="loading-text">加载中...</p>

    <div v-if="showCommentModal" class="modal-overlay" @click.self="showCommentModal = false">
      <div class="modal-box">
        <h3>评价：{{ commentTarget.productName }}</h3>
        <div class="form-group">
          <textarea v-model="commentText" rows="3" placeholder="写下你的评价（1-500字）..."
                    maxlength="500"></textarea>
        </div>
        <div class="rating-select">
          评分：
          <span v-for="i in 5" :key="i" class="star" @click="commentRating = i"
                :style="{ color: i <= commentRating ? '#ff9900' : '#ddd' }">★</span>
        </div>
        <div class="modal-actions">
          <button class="btn btn-outline" @click="showCommentModal = false">取消</button>
          <button class="btn btn-primary" @click="submitComment" :disabled="submitting">
            {{ submitting ? '提交中...' : '提交评价' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api from '../api'
import toast from '../utils/toast'

const orders = ref([])
const loading = ref(true)

const showCommentModal = ref(false)
const commentTarget = ref(null)
const commentText = ref('')
const commentRating = ref(5)
const submitting = ref(false)

const statusMap = { 0: '待付款', 1: '已付款', 2: '已发货', 3: '已完成', 4: '已取消' }
const statusText = (s) => statusMap[s] || '未知'
const formatTime = (t) => t ? new Date(t).toLocaleString('zh-CN', { timeZone: 'Asia/Shanghai' }) : ''

const loadOrders = async () => {
  loading.value = true
  try {
    const res = await api.getOrders()
    orders.value = res.data.code === 200 ? (res.data.data || []) : []
  } catch (e) {
    toast.error('加载订单失败')
  } finally {
    loading.value = false
  }
}

onMounted(loadOrders)

const handlePay = async (id) => {
  try {
    const res = await api.payOrder(id)
    if (res.data.code === 200) {
      toast.success('支付成功')
      await loadOrders()
    } else {
      toast.error(res.data.msg || '支付失败')
    }
  } catch (e) {
    toast.error('支付失败')
  }
}

const handleCancel = async (id) => {
  try {
    const res = await api.cancelOrder(id)
    if (res.data.code === 200) {
      toast.success('订单已取消，优惠券已退回')
      await loadOrders()
    } else {
      toast.error(res.data.msg || '取消失败')
    }
  } catch (e) {
    toast.error('取消失败')
  }
}

const openComment = (item) => {
  commentTarget.value = item
  commentText.value = ''
  commentRating.value = 5
  showCommentModal.value = true
}

const submitComment = async () => {
  const text = commentText.value.trim()
  if (!text) {
    toast.warning('评论内容不能为空')
    return
  }
  submitting.value = true
  try {
    const res = await api.addComment({
      productId: commentTarget.value.productId,
      content: text,
      rating: commentRating.value
    })
    if (res.data.code === 200) {
      toast.success('评价成功')
      showCommentModal.value = false
    } else {
      toast.error(res.data.msg || '评价失败')
    }
  } catch (e) {
    toast.error('评价失败，请重试')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.orders-page h2 { margin-bottom: 24px; font-size: 20px; color: #222; }
.order-card { margin-bottom: 16px; padding: 20px; }
.order-header { display: flex; align-items: center; gap: 16px; margin-bottom: 16px; padding-bottom: 12px; border-bottom: 1px solid #f0f0f0; font-size: 13px; color: #999; }
.order-no { color: #333; font-weight: 500; }
.order-status { color: #ff5000; font-weight: 500; }
.order-time { margin-left: auto; }
.order-items { display: flex; flex-direction: column; gap: 12px; }
.order-item { display: flex; align-items: center; gap: 12px; }
.order-item img { width: 60px; height: 60px; object-fit: cover; border-radius: 6px; cursor: pointer; background: #f8f8f8; }
.item-info { flex: 1; }
.item-name { font-size: 14px; color: #333; }
.item-detail { font-size: 13px; color: #999; margin-top: 4px; }
.btn-sm { padding: 6px 16px; font-size: 12px; }
.order-footer { margin-top: 16px; padding-top: 12px; border-top: 1px solid #f0f0f0; display: flex; justify-content: space-between; align-items: flex-end; }
.footer-amounts { text-align: right; font-size: 13px; color: #999; }
.amount-line { margin-bottom: 4px; }
.discount-line { color: #ff5000; }
.pay-line { font-size: 14px; color: #333; margin-top: 6px; padding-top: 6px; border-top: 1px dashed #f0f0f0; }
.order-total { color: #ff5000; font-size: 22px; font-weight: bold; margin-left: 4px; }
.footer-actions { display: flex; gap: 10px; margin-left: 24px; }
.empty { text-align: center; padding: 80px; }
.empty p { color: #999; margin-bottom: 24px; }
.loading-text { text-align: center; color: #999; padding: 80px; }

.modal-overlay { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(0,0,0,0.4); display: flex; align-items: center; justify-content: center; z-index: 200; }
.modal-box { background: #fff; border-radius: 12px; padding: 28px; width: 480px; max-width: 90vw; }
.modal-box h3 { margin-bottom: 20px; font-size: 18px; color: #222; }
.rating-select { margin-bottom: 16px; font-size: 14px; color: #555; }
.star { font-size: 22px; cursor: pointer; transition: transform 0.15s; }
.star:hover { transform: scale(1.2); }
.modal-actions { display: flex; justify-content: flex-end; gap: 12px; }
</style>
