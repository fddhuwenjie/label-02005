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
        <div class="item-total">¥{{ (item.product?.price * item.quantity).toFixed(2) }}</div>
        <button class="btn btn-danger" @click="removeItem(item.id)">删除</button>
      </div>
      <div class="cart-footer card">
        <div class="footer-left">
          <div class="coupon-select">
            <span class="coupon-label">优惠券：</span>
            <select v-model="selectedCouponId" @change="onCouponChange" class="coupon-dropdown">
              <option :value="null">不使用优惠券</option>
              <option v-for="c in availableCoupons" :key="c.id" :value="c.couponId">
                {{ c.couponName }}（{{ c.couponType === 1 ? '¥'+c.couponValue : c.couponValue+'折' }}，满{{ c.couponMinAmount }}可用）
              </option>
            </select>
          </div>
          <div v-if="selectedCouponId" class="discount-info">
            优惠：-¥{{ discountAmount }}
          </div>
        </div>
        <div class="total">
          合计：<span class="total-price">¥{{ payAmount }}</span>
          <span v-if="discountAmount > 0" class="original-total">¥{{ totalPrice }}</span>
        </div>
        <div class="footer-actions">
          <button class="btn btn-outline" @click="handleClear">清空购物车</button>
          <button class="btn btn-primary" @click="handleCheckout" :disabled="checkingOut">
            {{ checkingOut ? '提交中...' : '下单' }}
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
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import api from '../api'
import toast from '../utils/toast'

const router = useRouter()
const items = ref([])
const loading = ref(true)
const checkingOut = ref(false)
const availableCoupons = ref([])
const selectedCouponId = ref(null)
const discountAmount = ref('0.00')

const totalPrice = computed(() => {
  return items.value.reduce((sum, item) => {
    return sum + (item.product?.price || 0) * item.quantity
  }, 0).toFixed(2)
})

const payAmount = computed(() => {
  const total = parseFloat(totalPrice.value)
  const discount = parseFloat(discountAmount.value)
  return Math.max(total - discount, 0.01).toFixed(2)
})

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

const loadAvailableCoupons = async () => {
  if (items.value.length === 0) {
    availableCoupons.value = []
    return
  }
  try {
    const res = await api.getAvailableCoupons(totalPrice.value)
    if (res.data.code === 200) {
      availableCoupons.value = res.data.data || []
    }
  } catch (e) { /* ignore */ }
}

const onCouponChange = () => {
  if (selectedCouponId.value) {
    const coupon = availableCoupons.value.find(c => c.couponId === selectedCouponId.value)
    if (coupon) {
      if (coupon.couponType === 1) {
        discountAmount.value = parseFloat(coupon.couponValue).toFixed(2)
      } else {
        const total = parseFloat(totalPrice.value)
        const payRate = parseFloat(coupon.couponValue) / 10
        const discount = total - total * payRate
        discountAmount.value = discount.toFixed(2)
      }
    }
  } else {
    discountAmount.value = '0.00'
  }
}

watch(totalPrice, () => {
  loadAvailableCoupons()
  if (selectedCouponId.value) {
    const coupon = availableCoupons.value.find(c => c.couponId === selectedCouponId.value)
    if (!coupon) {
      selectedCouponId.value = null
      discountAmount.value = '0.00'
    } else {
      onCouponChange()
    }
  }
})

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

const removeItem = async (id) => {
  try {
    await api.deleteCart(id)
    items.value = items.value.filter(i => i.id !== id)
    toast.success('已删除')
  } catch (e) {
    toast.error('删除失败')
  }
}

const handleClear = async () => {
  try {
    await api.clearCart()
    items.value = []
    toast.success('购物车已清空')
  } catch (e) {
    toast.error('清空失败')
  }
}

const handleCheckout = async () => {
  checkingOut.value = true
  try {
    const res = await api.checkout(selectedCouponId.value)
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
.cart-footer { display: flex; justify-content: space-between; align-items: center; padding: 24px; margin-top: 8px; flex-wrap: wrap; gap: 12px; }
.footer-left { display: flex; flex-direction: column; gap: 6px; }
.coupon-select { display: flex; align-items: center; gap: 8px; }
.coupon-label { font-size: 14px; color: #666; white-space: nowrap; }
.coupon-dropdown { padding: 8px 12px; border: 1px solid #e0e0e0; border-radius: 6px; font-size: 13px; outline: none; background: #fafafa; max-width: 320px; }
.coupon-dropdown:focus { border-color: #ff5000; }
.discount-info { font-size: 13px; color: #ff5000; font-weight: 500; }
.total { font-size: 14px; color: #666; }
.total-price { color: #ff5000; font-size: 28px; font-weight: bold; }
.original-total { color: #bbb; font-size: 14px; text-decoration: line-through; margin-left: 8px; }
.footer-actions { display: flex; gap: 12px; }
.empty-cart { text-align: center; padding: 80px; }
.empty-cart p { color: #999; margin-bottom: 24px; font-size: 16px; }
.loading-text { text-align: center; color: #999; padding: 80px; }
</style>
