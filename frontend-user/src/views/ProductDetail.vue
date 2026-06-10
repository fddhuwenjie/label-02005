<template>
  <div v-if="product" class="detail-page">
    <div class="detail-card card">
      <div class="detail-layout">
        <img :src="product.image" :alt="product.name" class="detail-img"
             @error="e => e.target.src='https://placehold.co/420x420/f0f0f0/999?text='+encodeURIComponent(product.name.slice(0,4))" />
        <div class="detail-info">
          <h1>{{ product.name }}</h1>
          <div class="price-row">
            <span class="price">¥{{ product.price }}</span>
            <span v-if="product.originalPrice" class="original">¥{{ product.originalPrice }}</span>
          </div>
          <p class="desc">{{ product.description }}</p>
          <div class="meta">
            <span>库存: {{ product.stock }}</span>
            <span>已售: {{ product.sales }}件</span>
          </div>
          <div v-if="claimableCoupons.length" class="coupon-section">
            <div class="coupon-section-title">优惠券</div>
            <div class="coupon-list-inline">
              <div v-for="c in claimableCoupons" :key="c.id" class="coupon-tag">
                <span class="coupon-tag-value">{{ c.type === 1 ? '¥'+c.value : c.value+'折' }}</span>
                <span class="coupon-tag-condition">满{{ c.minAmount }}可用</span>
                <button class="coupon-claim-btn" @click="handleClaim(c.id)" :disabled="claimingId === c.id">
                  {{ claimingId === c.id ? '领取中' : '领取' }}
                </button>
              </div>
            </div>
          </div>
          <div class="actions">
            <button class="btn btn-primary" @click="addToCart" :disabled="addingCart">
              {{ addingCart ? '添加中...' : '加入购物车' }}
            </button>
          </div>
        </div>
      </div>
    </div>

    <div class="comments-section card">
      <h3>商品评价 ({{ comments.length }})</h3>
      <div class="comment-list">
        <div v-for="c in comments" :key="c.id" class="comment-item">
          <div class="comment-header">
            <span class="comment-user">{{ c.nickname || '匿名用户' }}</span>
            <span class="comment-stars" style="display:inline-flex;gap:2px;">
              <span v-for="i in 5" :key="i" :style="{ color: i <= c.rating ? '#ff9900' : '#ddd' }">★</span>
            </span>
            <span class="comment-time">{{ formatTime(c.createdAt) }}</span>
          </div>
          <p class="comment-content">{{ c.content }}</p>
          <button v-if="currentUserId && currentUserId === c.userId"
                  class="btn-delete-comment" @click="deleteComment(c.id)">删除</button>
        </div>
        <p v-if="!comments.length" class="empty">暂无评价</p>
      </div>
    </div>
  </div>
  <p v-else class="loading-text">加载中...</p>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import api from '../api'
import toast from '../utils/toast'

const route = useRoute()
const product = ref(null)
const comments = ref([])
const currentUserId = ref(null)
const addingCart = ref(false)
const claimableCoupons = ref([])
const claimingId = ref(null)

const loadComments = async () => {
  try {
    const res = await api.getComments(route.params.id)
    comments.value = res.data.data || []
  } catch (e) {
    toast.error('加载评论失败')
  }
}

const loadClaimableCoupons = async () => {
  try {
    const res = await api.getClaimableCoupons()
    claimableCoupons.value = res.data.code === 200 ? (res.data.data || []) : []
  } catch (e) { /* ignore */ }
}

const checkLogin = async () => {
  try {
    const res = await api.getUserInfo()
    if (res.data.code === 200) {
      currentUserId.value = res.data.data.id
    }
  } catch (e) { /* 未登录 */ }
}

onMounted(async () => {
  try {
    const res = await api.getProductDetail(route.params.id)
    if (res.data.code === 200) {
      product.value = res.data.data
    } else {
      toast.error(res.data.msg || '商品不存在')
    }
  } catch (e) {
    toast.error('加载商品详情失败')
  }
  await loadComments()
  await checkLogin()
  await loadClaimableCoupons()
})

const addToCart = async () => {
  addingCart.value = true
  try {
    const res = await api.addToCart({ productId: product.value.id, quantity: 1 })
    if (res.data.code === 200) {
      toast.success('已加入购物车')
    } else {
      toast.error(res.data.msg || '添加失败')
    }
  } catch (e) {
    toast.error('添加失败，请重试')
  } finally {
    addingCart.value = false
  }
}

const handleClaim = async (couponId) => {
  claimingId.value = couponId
  try {
    const res = await api.claimCoupon(couponId)
    if (res.data.code === 200) {
      toast.success('领取成功')
      claimableCoupons.value = claimableCoupons.value.filter(c => c.id !== couponId)
    } else {
      toast.error(res.data.msg || '领取失败')
    }
  } catch (e) {
    toast.error('领取失败，请重试')
  } finally {
    claimingId.value = null
  }
}

const formatTime = (t) => t ? new Date(t).toLocaleDateString('zh-CN', { timeZone: 'Asia/Shanghai' }) : ''

const deleteComment = async (id) => {
  try {
    const res = await api.deleteComment(id)
    if (res.data.code === 200) {
      toast.success('评论已删除')
      await loadComments()
    } else {
      toast.error(res.data.msg || '删除失败')
    }
  } catch (e) {
    toast.error('删除失败，请重试')
  }
}
</script>

<style scoped>
.detail-card { padding: 28px; margin-bottom: 24px; }
.detail-layout { display: flex; gap: 36px; }
.detail-img { width: 420px; height: 420px; object-fit: cover; border-radius: 12px; background: #f8f8f8; }
.detail-info { flex: 1; }
.detail-info h1 { font-size: 22px; line-height: 1.5; margin-bottom: 20px; color: #222; }
.price-row { margin-bottom: 20px; padding: 16px 20px; background: linear-gradient(135deg, #fff5f0, #fff0e8); border-radius: 8px; }
.price-row .price { color: #ff5000; font-size: 32px; font-weight: bold; }
.price-row .original { color: #bbb; font-size: 16px; text-decoration: line-through; margin-left: 12px; }
.desc { color: #666; line-height: 1.8; margin-bottom: 20px; font-size: 15px; }
.meta { color: #999; font-size: 14px; display: flex; gap: 24px; margin-bottom: 20px; }
.coupon-section { margin-bottom: 20px; padding: 16px; background: #fffbf0; border-radius: 8px; border: 1px dashed #ffd591; }
.coupon-section-title { font-size: 14px; font-weight: 600; color: #ff5000; margin-bottom: 10px; }
.coupon-list-inline { display: flex; flex-wrap: wrap; gap: 8px; }
.coupon-tag { display: inline-flex; align-items: center; gap: 6px; padding: 6px 10px; background: #fff; border: 1px solid #ffd591; border-radius: 6px; font-size: 13px; }
.coupon-tag-value { color: #ff5000; font-weight: 600; }
.coupon-tag-condition { color: #999; font-size: 12px; }
.coupon-claim-btn { padding: 2px 12px; background: linear-gradient(135deg, #ff5000, #ff7700); color: #fff; border: none; border-radius: 12px; font-size: 12px; cursor: pointer; transition: all 0.2s; }
.coupon-claim-btn:hover:not(:disabled) { transform: scale(1.05); }
.coupon-claim-btn:disabled { opacity: 0.6; cursor: not-allowed; }
.comments-section { padding: 28px; }
.comments-section h3 { margin-bottom: 20px; font-size: 18px; color: #222; }
.comment-item { padding: 18px 0; border-bottom: 1px solid #f5f5f5; }
.comment-header { display: flex; align-items: center; gap: 12px; margin-bottom: 10px; }
.comment-user { font-weight: 600; font-size: 14px; color: #333; }
.comment-stars { font-size: 16px; }
.comment-time { color: #bbb; font-size: 12px; margin-left: auto; }
.comment-content { font-size: 14px; line-height: 1.7; color: #555; }
.btn-delete-comment { background: none; border: none; color: #e74c3c; font-size: 12px; cursor: pointer; padding: 4px 0; margin-top: 6px; }
.btn-delete-comment:hover { text-decoration: underline; }
.empty { text-align: center; color: #999; padding: 32px; }
.loading-text { text-align: center; color: #999; padding: 80px; font-size: 15px; }
</style>
