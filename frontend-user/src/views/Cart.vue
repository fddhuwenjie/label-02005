<template>
  <div class="cart-page">
    <h2>我的购物车</h2>
    <!-- 购物车列表 -->
    <div v-if="items.length" class="cart-list">
      <div v-for="item in items" :key="item.id" class="cart-item card">
        <img :src="item.product?.image" :alt="item.product?.name"
             @click="$router.push(`/product/${item.productId}`)"
             @error="e => e.target.src='https://placehold.co/400x400/f0f0f0/999?text='+encodeURIComponent((item.product?.name||'商品').slice(0,4))" />
        <div class="item-info">
          <div class="item-name" @click="$router.push(`/product/${item.productId}`)">
            {{ item.product?.name }}
          </div>
          <div class="item-price">¥{{ item.product?.price }}</div>
        </div>
        <!-- 数量调整 -->
        <div class="quantity-ctrl">
          <button @click="changeQty(item, -1)" :disabled="item.quantity <= 1">-</button>
          <span>{{ item.quantity }}</span>
          <button @click="changeQty(item, 1)">+</button>
        </div>
        <div class="item-total">¥{{ (item.product?.price * item.quantity).toFixed(2) }}</div>
        <button class="btn btn-danger" @click="removeItem(item.id)">删除</button>
      </div>
      <!-- 底部合计栏 -->
      <div class="cart-footer card">
        <div class="coupon-row">
          <span class="coupon-label">优惠券</span>
          <div class="coupon-select" @click="openCouponPicker">
            <span v-if="selectedCoupon" class="selected-coupon">
              <span class="selected-value">
                -¥{{ discountAmount.toFixed(2) }}
              </span>
              <span class="selected-name">{{ selectedCoupon.couponName }}</span>
            </span>
            <span v-else-if="usableCoupons.length" class="coupon-placeholder">
              有{{ usableCoupons.length }}张可用
            </span>
            <span v-else class="coupon-none">暂无可用</span>
            <span class="arrow">›</span>
          </div>
        </div>
        <div class="total">
          <div v-if="selectedCoupon" class="total-original">
            商品金额：<span>¥{{ totalPrice }}</span>
          </div>
          实付：<span class="total-price">¥{{ finalPrice.toFixed(2) }}</span>
        </div>
        <div class="footer-actions">
          <button class="btn btn-outline" @click="handleClear">清空购物车</button>
          <button class="btn btn-primary" @click="handleCheckout" :disabled="checkingOut">
            {{ checkingOut ? '提交中...' : '下单' }}
          </button>
        </div>
      </div>
    </div>

    <div v-if="showCouponPicker" class="coupon-picker-overlay" @click.self="showCouponPicker = false">
      <div class="coupon-picker">
        <div class="picker-header">
          <h3>选择优惠券</h3>
          <span class="close-btn" @click="showCouponPicker = false">×</span>
        </div>
        <div class="picker-content">
          <div v-if="usableCoupons.length" class="picker-list">
            <div v-for="coupon in usableCoupons" :key="coupon.id"
                 class="picker-coupon" :class="{ active: selectedCoupon?.id === coupon.id }"
                 @click="selectCoupon(coupon)">
              <div class="picker-coupon-left">
                <span class="picker-value">
                  <template v-if="coupon.type === 1">¥{{ coupon.value }}</template>
                  <template v-else>{{ (coupon.value * 10).toFixed(1) }}折</template>
                </span>
                <span class="picker-condition">满{{ coupon.minAmount }}可用</span>
              </div>
              <div class="picker-coupon-right">
                <div class="picker-name">{{ coupon.couponName }}</div>
                <div class="picker-expire">有效期至 {{ formatExpire(coupon.expireTime) }}</div>
              </div>
              <div v-if="selectedCoupon?.id === coupon.id" class="check-mark">✓</div>
            </div>
          </div>
          <div v-else class="picker-empty">
            <p>暂无可用优惠券</p>
          </div>
        </div>
        <div class="picker-footer">
          <button class="btn btn-outline" @click="clearCouponSelection">不使用优惠券</button>
          <button class="btn btn-primary" @click="confirmCouponSelection">确定</button>
        </div>
      </div>
    </div>
    <!-- 空购物车提示 -->
    <div v-else-if="!loading" class="empty-cart card">
      <p>购物车是空的</p>
      <router-link to="/" class="btn btn-primary">去逛逛</router-link>
    </div>
    <p v-else class="loading-text">加载中...</p>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import api from '../api'
import toast from '../utils/toast'

const router = useRouter()
const items = ref([])
const loading = ref(true)
const checkingOut = ref(false)
const showCouponPicker = ref(false)
const usableCoupons = ref([])
const selectedCoupon = ref(null)
const tempSelectedCoupon = ref(null)
const discountAmount = ref(0)

/** 计算购物车总价 */
const totalPrice = computed(() => {
  return items.value.reduce((sum, item) => {
    return sum + (item.product?.price || 0) * item.quantity
  }, 0).toFixed(2)
})

const finalPrice = computed(() => {
  const total = parseFloat(totalPrice.value)
  const discount = parseFloat(discountAmount.value) || 0
  return Math.max(0, total - discount)
})

const formatExpire = (t) => {
  if (!t) return ''
  const d = new Date(t)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

/** 加载购物车数据 */
const loadCart = async () => {
  loading.value = true
  try {
    const res = await api.getCart()
    items.value = res.data.code === 200 ? (res.data.data || []) : []
  } catch (e) {
    toast.error('加载购物车失败')
    items.value = []
  } finally {
    loading.value = false
  }
}

/** 修改商品数量 */
const changeQty = async (item, delta) => {
  const newQty = item.quantity + delta
  if (newQty < 1) return
  try {
    const res = await api.updateCart(item.id, newQty)
    if (res.data.code === 200) {
      item.quantity = newQty
    } else {
      toast.error(res.data.msg || '更新数量失败')
    }
  } catch (e) {
    toast.error('更新数量失败')
  }
}

/** 删除购物车中的商品 */
const removeItem = async (id) => {
  try {
    await api.deleteCart(id)
    items.value = items.value.filter(i => i.id !== id)
    toast.success('已删除')
  } catch (e) {
    toast.error('删除失败')
  }
}

/** 清空购物车 */
const handleClear = async () => {
  try {
    await api.clearCart()
    items.value = []
    toast.success('购物车已清空')
  } catch (e) {
    toast.error('清空失败')
  }
}

const loadUsableCoupons = async () => {
  if (!items.value.length) {
    usableCoupons.value = []
    return
  }
  try {
    const res = await api.getUsableCoupons(parseFloat(totalPrice.value))
    if (res.data.code === 200) {
      usableCoupons.value = res.data.data || []
    }
  } catch (e) { /* 加载失败不影响主流程 */ }
}

const selectCoupon = (coupon) => {
  tempSelectedCoupon.value = coupon
}

const confirmCouponSelection = () => {
  selectedCoupon.value = tempSelectedCoupon.value
  if (selectedCoupon.value) {
    calculateDiscount()
  } else {
    discountAmount.value = 0
  }
  showCouponPicker.value = false
}

const clearCouponSelection = () => {
  tempSelectedCoupon.value = null
  selectedCoupon.value = null
  discountAmount.value = 0
  showCouponPicker.value = false
}

const calculateDiscount = async () => {
  if (!selectedCoupon.value) {
    discountAmount.value = 0
    return
  }
  try {
    const res = await api.calculateDiscount(selectedCoupon.value.id, parseFloat(totalPrice.value))
    if (res.data.code === 200) {
      discountAmount.value = res.data.data || 0
    }
  } catch (e) {
    discountAmount.value = 0
  }
}

/** 下单 */
const handleCheckout = async () => {
  checkingOut.value = true
  try {
    const res = await api.checkout(selectedCoupon.value?.id)
    if (res.data.code === 200) {
      toast.success('下单成功')
      items.value = []
      router.push('/orders')
    } else {
      toast.error(res.data.msg || '下单失败')
    }
  } catch (e) {
    toast.error('下单失败，请重试')
  } finally {
    checkingOut.value = false
  }
}

onMounted(loadCart)

const openCouponPicker = async () => {
  tempSelectedCoupon.value = selectedCoupon.value
  await loadUsableCoupons()
  showCouponPicker.value = true
}
</script>

<style scoped>
.cart-page h2 { margin-bottom: 24px; font-size: 20px; color: #222; }
.cart-item { display: flex; align-items: center; gap: 20px; padding: 20px; margin-bottom: 12px; }
.cart-item img { width: 90px; height: 90px; object-fit: cover; border-radius: 8px; cursor: pointer; background: #f8f8f8; }
.item-info { flex: 1; }
.item-name { font-size: 14px; cursor: pointer; line-height: 1.5; color: #333; }
.item-name:hover { color: #ff5000; }
.item-price { color: #ff5000; margin-top: 6px; font-weight: 500; }
.quantity-ctrl { display: flex; align-items: center; gap: 8px; }
.quantity-ctrl button { width: 30px; height: 30px; border: 1px solid #e0e0e0; background: #fafafa; border-radius: 6px; cursor: pointer; font-size: 16px; transition: all 0.2s; }
.quantity-ctrl button:hover:not(:disabled) { background: #fff5f0; border-color: #ff5000; color: #ff5000; }
.quantity-ctrl button:disabled { opacity: 0.3; cursor: not-allowed; }
.quantity-ctrl span { min-width: 28px; text-align: center; font-weight: 500; }
.item-total { font-weight: bold; color: #ff5000; min-width: 90px; text-align: right; font-size: 16px; }
.cart-footer { display: flex; flex-direction: column; gap: 16px; padding: 20px 24px; margin-top: 8px; }
.coupon-row { display: flex; align-items: center; gap: 16px; padding-bottom: 16px; border-bottom: 1px solid #f0f0f0; }
.coupon-label { font-size: 14px; color: #333; font-weight: 500; }
.coupon-select {
  flex: 1; display: flex; align-items: center; justify-content: space-between;
  padding: 10px 16px; background: #f9f9f9; border-radius: 8px; cursor: pointer;
  transition: background 0.2s;
}
.coupon-select:hover { background: #fff5f0; }
.selected-coupon { display: flex; align-items: center; gap: 10px; }
.selected-value { color: #ff5000; font-weight: bold; font-size: 15px; }
.selected-name { color: #333; font-size: 13px; }
.coupon-placeholder { color: #ff5000; font-size: 14px; }
.coupon-none { color: #999; font-size: 14px; }
.arrow { color: #ccc; font-size: 20px; }
.total-original { font-size: 13px; color: #999; margin-bottom: 6px; text-align: right; }
.total { text-align: right; }
.total > div:first-child { margin-bottom: 8px; }
.footer-actions { display: flex; justify-content: flex-end; gap: 12px; }

.coupon-picker-overlay {
  position: fixed; top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(0,0,0,0.4); display: flex; align-items: flex-end;
  justify-content: center; z-index: 300;
}
.coupon-picker {
  background: #fff; width: 100%; max-width: 600px;
  border-radius: 16px 16px 0 0; max-height: 70vh;
  display: flex; flex-direction: column;
}
.picker-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 20px 24px; border-bottom: 1px solid #f0f0f0;
}
.picker-header h3 { font-size: 18px; color: #222; margin: 0; }
.close-btn { font-size: 28px; color: #999; cursor: pointer; line-height: 1; }
.close-btn:hover { color: #333; }
.picker-content { flex: 1; overflow-y: auto; padding: 16px 24px; }
.picker-list { display: flex; flex-direction: column; gap: 12px; }
.picker-coupon {
  display: flex; align-items: center; gap: 16px;
  padding: 16px; border: 2px solid #e8e8e8; border-radius: 10px;
  cursor: pointer; transition: all 0.2s; position: relative;
  background: linear-gradient(135deg, #fffaf5 0%, #fff 100%);
}
.picker-coupon:hover { border-color: #ffb080; }
.picker-coupon.active { border-color: #ff5000; background: #fff5f0; }
.picker-coupon-left {
  width: 100px; text-align: center;
  padding-right: 16px; border-right: 1px dashed #ffd0b0;
}
.picker-value {
  display: block; color: #ff5000; font-size: 28px; font-weight: bold;
}
.picker-condition { display: block; color: #999; font-size: 12px; margin-top: 4px; }
.picker-coupon-right { flex: 1; }
.picker-name { font-size: 15px; color: #333; font-weight: 500; margin-bottom: 6px; }
.picker-expire { font-size: 12px; color: #999; }
.check-mark {
  position: absolute; right: 16px; top: 50%; transform: translateY(-50%);
  width: 24px; height: 24px; background: #ff5000; color: #fff;
  border-radius: 50%; display: flex; align-items: center; justify-content: center;
  font-size: 14px; font-weight: bold;
}
.picker-empty { text-align: center; padding: 60px 0; color: #999; }
.picker-footer {
  display: flex; gap: 12px; padding: 16px 24px;
  border-top: 1px solid #f0f0f0;
}
.empty-cart { text-align: center; padding: 80px; }
.empty-cart p { color: #999; margin-bottom: 24px; font-size: 16px; }
.loading-text { text-align: center; color: #999; padding: 80px; }
</style>
