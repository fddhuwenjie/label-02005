<template>
  <div v-if="product" class="detail-page">
    <!-- 商品信息卡片 -->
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
          <div class="actions">
            <button class="btn btn-primary" @click="addToCart" :disabled="addingCart">
              {{ addingCart ? '添加中...' : '加入购物车' }}
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- 可领取优惠券（专属活动入口） -->
    <div v-if="claimableCoupons.length" class="coupon-section card">
      <div class="coupon-section-header">
        <h3>领券中心</h3>
        <router-link v-if="currentUserId" to="/my-coupons" class="link-more">我的优惠券 →</router-link>
      </div>
      <div class="coupon-grid">
        <div v-for="c in claimableCoupons" :key="c.id" class="claim-card"
             :class="{ 'claim-card-disabled': claimedIds.includes(c.id) }">
          <div class="claim-left">
            <div class="claim-value">
              <template v-if="c.type === 1">
                <span class="symbol">¥</span>
                <span class="num">{{ formatValue(c.value) }}</span>
              </template>
              <template v-else>
                <span class="num">{{ formatValue(c.value) }}</span>
                <span class="symbol">折</span>
              </template>
            </div>
            <div class="claim-min">满 ¥{{ formatValue(c.minAmount) }} 可用</div>
          </div>
          <div class="claim-mid">
            <div class="claim-name">{{ c.name }}</div>
            <div class="claim-time">至 {{ formatDate(c.endTime) }} 截止</div>
            <div class="claim-stock">剩余 {{ Math.max(0, (c.totalCount || 0) - (c.issuedCount || 0)) }} 张</div>
          </div>
          <button class="btn-claim"
                  :disabled="claimedIds.includes(c.id) || claiming === c.id"
                  @click="claimCoupon(c)">
            {{ claimedIds.includes(c.id) ? '已领取' : (claiming === c.id ? '领取中...' : '领取') }}
          </button>
        </div>
      </div>
    </div>

    <!-- 评论区（只读 + 删除自己的） -->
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

// 可领取优惠券与领取状态
const claimableCoupons = ref([])
const claimedIds = ref([])
const claiming = ref(null)

/** 加载可领取的优惠券列表（自动发放类型） */
const loadClaimableCoupons = async () => {
  try {
    const res = await api.getClaimableCoupons()
    claimableCoupons.value = res.data.code === 200 ? (res.data.data || []) : []
  } catch (e) {
    claimableCoupons.value = []
  }
}

/** 加载用户已领过的优惠券（用于禁用已领按钮） */
const loadClaimed = async () => {
  if (!currentUserId.value) return
  try {
    const res = await api.getMyCoupons()
    if (res.data.code === 200) {
      claimedIds.value = (res.data.data || []).map(uc => uc.couponId)
    }
  } catch (e) { /* ignore */ }
}

/** 领取优惠券（每张券每人限领一次） */
const claimCoupon = async (c) => {
  if (!currentUserId.value) {
    toast.warning('请先登录')
    return
  }
  claiming.value = c.id
  try {
    const res = await api.claimCoupon(c.id)
    if (res.data.code === 200) {
      toast.success('领取成功')
      claimedIds.value.push(c.id)
      // 库存计数本地 +1
      c.issuedCount = (c.issuedCount || 0) + 1
    } else {
      toast.error(res.data.msg || '领取失败')
    }
  } catch (e) {
    toast.error(e.response?.data?.msg || '领取失败，请重试')
  } finally {
    claiming.value = null
  }
}

/** 数值格式化：去除多余 0 */
const formatValue = (v) => {
  if (v === null || v === undefined) return '0'
  const n = Number(v)
  return Number.isInteger(n) ? n.toString() : n.toFixed(2).replace(/0+$/, '').replace(/\.$/, '')
}
/** 日期格式化 */
const formatDate = (t) => t ? new Date(t).toLocaleDateString('zh-CN', { timeZone: 'Asia/Shanghai' }) : ''

/** 加载商品评论列表 */
const loadComments = async () => {
  try {
    const res = await api.getComments(route.params.id)
    comments.value = res.data.data || []
  } catch (e) {
    toast.error('加载评论失败')
  }
}

/** 检查登录状态获取当前用户ID */
const checkLogin = async () => {
  try {
    const res = await api.getUserInfo()
    if (res.data.code === 200) {
      currentUserId.value = res.data.data.id
    }
  } catch (e) { /* 未登录 */ }
}

/** 页面初始化 */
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
  await loadClaimed()
})

/** 加入购物车 */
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

/** 格式化时间 */
const formatTime = (t) => t ? new Date(t).toLocaleDateString('zh-CN', { timeZone: 'Asia/Shanghai' }) : ''

/** 删除评论 */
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
.meta { color: #999; font-size: 14px; display: flex; gap: 24px; margin-bottom: 28px; }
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

/* 优惠券领取区域 */
.coupon-section { padding: 24px 28px; margin-bottom: 24px; }
.coupon-section-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }
.coupon-section-header h3 { font-size: 18px; color: #222; }
.link-more { color: #ff5000; font-size: 13px; text-decoration: none; }
.link-more:hover { text-decoration: underline; }
.coupon-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(320px, 1fr)); gap: 12px; }
.claim-card { display: flex; align-items: stretch; background: linear-gradient(135deg, #fff5f0, #ffe6d8); border: 1px dashed #ffb38a; border-radius: 8px; overflow: hidden; min-height: 96px; }
.claim-card-disabled { opacity: 0.55; }
.claim-left { width: 110px; flex-shrink: 0; padding: 10px; display: flex; flex-direction: column; justify-content: center; align-items: center; border-right: 1px dashed #ffb38a; color: #ff5000; }
.claim-value { display: flex; align-items: baseline; line-height: 1; }
.claim-value .symbol { font-size: 16px; font-weight: 500; }
.claim-value .num { font-size: 28px; font-weight: bold; margin: 0 2px; }
.claim-min { margin-top: 4px; font-size: 12px; color: #b8642a; text-align: center; }
.claim-mid { flex: 1; padding: 10px 14px; display: flex; flex-direction: column; justify-content: center; gap: 3px; }
.claim-name { font-size: 14px; font-weight: 600; color: #333; }
.claim-time { font-size: 12px; color: #999; }
.claim-stock { font-size: 12px; color: #b8642a; }
.btn-claim { width: 70px; flex-shrink: 0; border: none; background: #ff5000; color: #fff; font-size: 14px; font-weight: 600; cursor: pointer; transition: background 0.2s; }
.btn-claim:hover:not(:disabled) { background: #e64600; }
.btn-claim:disabled { background: #cccccc; cursor: not-allowed; }
</style>
