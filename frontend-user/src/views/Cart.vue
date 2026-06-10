<template>
  <div class="cart-page">
    <h2>我的购物车</h2>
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
        <div class="quantity-ctrl">
          <button @click="changeQty(item, -1)" :disabled="item.quantity <= 1">-</button>
          <span>{{ item.quantity }}</span>
          <button @click="changeQty(item, 1)">+</button>
        </div>
        <div class="item-total">¥{{ ((item.product?.price || 0) * item.quantity).toFixed(2) }}</div>
        <button class="btn btn-danger" @click="removeItem(item.id)">删除</button>
      </div>

      <div class="coupon-section card" v-if="availableCoupons.length || selectedCoupon">
        <div class="coupon-header" @click="showCouponPicker = !showCouponPicker">
          <span>🎫 优惠券</span>
          <span v-if="selectedCoupon" class="coupon-selected">
            已选：{{ selectedCoupon.coupon.type === 1 ? '满减¥' + selectedCoupon.coupon.amount : (selectedCoupon.coupon.discount * 10).toFixed(1) + '折' }}
            <span class="coupon-discount">-¥{{ Number(discount).toFixed(2) }}</span>
          </span>
          <span v-else class="coupon-select-text">{{ availableCoupons.length }}张可用 ></span>
        </div>
        <div v-if="showCouponPicker && availableCoupons.length" class="coupon-picker">
          <div v-for="uc in availableCoupons" :key="uc.id"
               :class="['coupon-option', selectedUserCouponId === uc.id ? 'selected' : '']"
               @click="selectCoupon(uc)">
            <div class="coupon-option-left">
              <span class="c-val" v-if="uc.coupon.type === 1">¥{{ uc.coupon.amount }}</span>
              <span class="c-val" v-else>{{ (uc.coupon.discount * 10).toFixed(1) }}折</span>
              <span class="c-cond">满{{ uc.coupon.minAmount || 0 }}可用</span>
            </div>
            <div class="coupon-option-name">{{ uc.coupon.name }}</div>
          </div>
          <div v-if="selectedUserCouponId" class="coupon-clear" @click.stop="clearCoupon">不使用优惠券</div>
        </div>
      </div>

      <div class="cart-footer card">
        <div class="total-info">
          <div class="total-line">商品合计：<span>¥{{ totalPrice }}</span></div>
          <div class="total-line discount-line" v-if="Number(discount) > 0">优惠券优惠：<span>-¥{{ Number(discount).toFixed(2) }}</span></div>
          <div class="total-pay">实付：<span class="total-price">¥{{ payAmount }}</span></div>
        </div>
        <div class="footer-actions">
          <button class="btn btn-outline" @click="handleClear">清空购物车</button>
          <button class="btn btn-primary" @click="handleCheckout" :disabled="checkingOut">
            {{ checkingOut ? '提交中...' : '提交订单' }}
          </button>
        </div>
      </div>
    </div>
    <div v-else-if="!loading" class="empty-cart card">
      <p>购物车是空的</p>
      <router-link to="/" class="btn btn-primary">去逛逛</router-link>
    </div>
    <p v-else class="loading-text">加载中...</p>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import api from '../api'
import toast from '../utils/toast'

const router = useRouter()
const items = ref([])
const loading = ref(true)
const checkingOut = ref(false)
const availableCoupons = ref([])
const selectedUserCouponId = ref(null)
const selectedCoupon = ref(null)
const discount = ref(0)
const showCouponPicker = ref(false)

const totalPrice = computed(() => {
  return items.value.reduce((sum, item) => {
    return sum + (item.product?.price || 0) * item.quantity
  }, 0).toFixed(2)
})

const payAmount = computed(() => {
  const total = Number(totalPrice.value)
  const disc = Number(discount.value)
  return (total - disc > 0 ? total - disc : 0).toFixed(2)
})

const loadCart = async () => {
  loading.value = true
  try {
    const res = await api.getCart()
    items.value = res.data.code === 200 ? (res.data.data || []) : []
    await loadAvailableCoupons()
  } catch (e) {
    toast.error('加载购物车失败')
    items.value = []
  } finally {
    loading.value = false
  }
}

const loadAvailableCoupons = async () => {
  try {
    const res = await api.getCouponsForOrder(Number(totalPrice.value), selectedUserCouponId.value)
    if (res.data.code === 200) {
      availableCoupons.value = res.data.data.coupons || []
      discount.value = res.data.data.discount || 0
      selectedCoupon.value = res.data.data.selectedCoupon
    }
  } catch (e) {
    availableCoupons.value = []
  }
}

watch(() => Number(totalPrice.value), () => {
  if (items.value.length > 0) loadAvailableCoupons()
})

const selectCoupon = async (uc) => {
  selectedUserCouponId.value = uc.id
  const res = await api.getCouponsForOrder(Number(totalPrice.value), uc.id)
  if (res.data.code === 200) {
    discount.value = res.data.data.discount || 0
    selectedCoupon.value = res.data.data.selectedCoupon
  }
  showCouponPicker.value = false
}

const clearCoupon = async () => {
  selectedUserCouponId.value = null
  selectedCoupon.value = null
  discount.value = 0
  showCouponPicker.value = false
}

const changeQty = async (item, delta) => {
  const newQty = item.quantity + delta
  if (newQty < 1) return
  try {
    const res = await api.updateCart(item.id, newQty)
    if (res.data.code === 200) {
      item.quantity = newQty
      await loadAvailableCoupons()
    } else {
      toast.error(res.data.msg || '更新数量失败')
    }
  } catch (e) {
    toast.error('更新数量失败')
  }
}

const removeItem = async (id) => {
  try {
    await api.deleteCart(id)
    items.value = items.value.filter(i => i.id !== id)
    toast.success('已删除')
    await loadAvailableCoupons()
  } catch (e) {
    toast.error('删除失败')
  }
}

const handleClear = async () => {
  try {
    await api.clearCart()
    items.value = []
    selectedUserCouponId.value = null
    selectedCoupon.value = null
    discount.value = 0
    toast.success('购物车已清空')
  } catch (e) {
    toast.error('清空失败')
  }
}

const handleCheckout = async () => {
  checkingOut.value = true
  try {
    const payload = {}
    if (selectedUserCouponId.value) {
      payload.userCouponId = selectedUserCouponId.value
    }
    const res = await api.checkout(payload)
    if (res.data.code === 200) {
      const payRes = await api.payOrder(res.data.data.id)
      if (payRes.data.code === 200) {
        toast.success('下单并支付成功')
      } else {
        toast.success('下单成功')
      }
      items.value = []
      selectedUserCouponId.value = null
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
.coupon-section { padding: 0; margin-bottom: 12px; overflow: hidden; }
.coupon-header { display: flex; justify-content: space-between; align-items: center; padding: 18px 24px; cursor: pointer; font-size: 15px; }
.coupon-selected { color: #ff5000; font-weight: 500; display: flex; align-items: center; gap: 12px; }
.coupon-discount { color: #ff5000; font-weight: bold; font-size: 16px; }
.coupon-select-text { color: #999; font-size: 14px; }
.coupon-picker { padding: 0 24px 16px; border-top: 1px solid #f5f5f5; }
.coupon-option { display: flex; align-items: center; gap: 16px; padding: 14px 0; border-bottom: 1px solid #f5f5f5; cursor: pointer; }
.coupon-option:last-child { border-bottom: none; }
.coupon-option.selected { background: #fff5f0; margin: 0 -12px; padding: 14px 12px; border-radius: 8px; border-bottom: none; }
.coupon-option-left { display: flex; align-items: baseline; gap: 6px; min-width: 130px; }
.coupon-option-left .c-val { color: #ff5000; font-size: 20px; font-weight: bold; }
.coupon-option-left .c-cond { color: #999; font-size: 12px; }
.coupon-option-name { flex: 1; color: #333; font-size: 14px; }
.coupon-clear { text-align: center; padding: 12px; color: #999; font-size: 14px; cursor: pointer; }
.coupon-clear:hover { color: #ff5000; }
.cart-footer { display: flex; justify-content: space-between; align-items: center; padding: 24px; margin-top: 8px; }
.total-info { text-align: right; }
.total-line { font-size: 14px; color: #666; margin-bottom: 4px; }
.total-line span { color: #333; margin-left: 8px; }
.discount-line span { color: #ff5000; }
.total-pay { font-size: 15px; color: #333; margin-top: 8px; padding-top: 8px; border-top: 1px solid #f0f0f0; }
.total-price { color: #ff5000; font-size: 28px; font-weight: bold; margin-left: 8px; }
.footer-actions { display: flex; gap: 12px; margin-left: 24px; }
.empty-cart { text-align: center; padding: 80px; }
.empty-cart p { color: #999; margin-bottom: 24px; font-size: 16px; }
.loading-text { text-align: center; color: #999; padding: 80px; }
</style>
