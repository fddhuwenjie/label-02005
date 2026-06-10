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

      <!-- 优惠券选择区 -->
      <div class="coupon-pick card">
        <div class="coupon-pick-header">
          <span class="title">使用优惠券</span>
          <button class="btn-link" @click="openCouponPicker"
                  :disabled="loadingCoupons || items.length === 0">
            {{ couponBtnText }}
          </button>
        </div>
        <div v-if="selectedCoupon" class="coupon-selected">
          <span class="tag">已选</span>
          <span class="name">{{ selectedCoupon.coupon?.name }}</span>
          <span class="discount">-¥{{ formatMoney(selectedCoupon.discountAmount) }}</span>
          <button class="btn-clear" @click="clearCoupon">取消</button>
        </div>
        <div v-else class="coupon-empty">未选择优惠券</div>
      </div>

      <!-- 底部合计栏 -->
      <div class="cart-footer card">
        <div class="amount-detail">
          <div class="amount-row">
            <span>商品总价</span>
            <span>¥{{ totalPrice }}</span>
          </div>
          <div class="amount-row" v-if="selectedCoupon">
            <span>优惠券抵扣</span>
            <span class="discount-text">-¥{{ formatMoney(selectedCoupon.discountAmount) }}</span>
          </div>
          <div class="amount-row total">
            <span>实付</span>
            <span class="total-price">¥{{ payAmount }}</span>
          </div>
        </div>
        <div class="footer-actions">
          <button class="btn btn-outline" @click="handleClear">清空购物车</button>
          <button class="btn btn-primary" @click="handleCheckout" :disabled="checkingOut">
            {{ checkingOut ? '提交中...' : '下单' }}
          </button>
        </div>
      </div>
    </div>
    <!-- 空购物车提示 -->
    <div v-else-if="!loading" class="empty-cart card">
      <p>购物车是空的</p>
      <router-link to="/" class="btn btn-primary">去逛逛</router-link>
    </div>
    <p v-else class="loading-text">加载中...</p>

    <!-- 选择优惠券弹窗 -->
    <div v-if="showCouponModal" class="modal-overlay" @click.self="showCouponModal = false">
      <div class="modal-box coupon-modal">
        <h3>选择优惠券</h3>
        <p class="picker-tip">订单金额：¥{{ totalPrice }}</p>
        <div v-if="usableCoupons.length" class="picker-list">
          <div v-for="uc in usableCoupons" :key="uc.id"
               class="picker-item"
               :class="{ selected: tempSelectedId === uc.id }"
               @click="tempSelectedId = uc.id">
            <div class="picker-left">
              <div class="picker-value">
                <template v-if="uc.coupon?.type === 1">
                  <span class="symbol">¥</span>
                  <span class="num">{{ formatValue(uc.coupon?.value) }}</span>
                </template>
                <template v-else>
                  <span class="num">{{ formatValue(uc.coupon?.value) }}</span>
                  <span class="symbol">折</span>
                </template>
              </div>
              <div class="picker-min">满 ¥{{ formatValue(uc.coupon?.minAmount) }} 可用</div>
            </div>
            <div class="picker-mid">
              <div class="picker-name">{{ uc.coupon?.name }}</div>
              <div class="picker-time">至 {{ formatDate(uc.coupon?.endTime) }}</div>
              <div class="picker-discount">本单可减 ¥{{ formatMoney(uc.discountAmount) }}</div>
            </div>
            <div class="picker-radio">
              <span class="radio-circle" :class="{ checked: tempSelectedId === uc.id }"></span>
            </div>
          </div>
        </div>
        <p v-else class="picker-empty">没有可用的优惠券</p>
        <div class="modal-actions">
          <button class="btn btn-outline" @click="tempSelectedId = null">不使用优惠券</button>
          <button class="btn btn-outline" @click="showCouponModal = false">取消</button>
          <button class="btn btn-primary" @click="confirmCoupon">确定</button>
        </div>
      </div>
    </div>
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

// 优惠券选择相关状态
const usableCoupons = ref([])
const loadingCoupons = ref(false)
const showCouponModal = ref(false)
const tempSelectedId = ref(null)
const selectedCoupon = ref(null)

/** 计算购物车总价（前端展示用，最终金额以后端为准） */
const totalPrice = computed(() => {
  return items.value.reduce((sum, item) => {
    return sum + (item.product?.price || 0) * item.quantity
  }, 0).toFixed(2)
})

/** 实付金额（展示用，后端二次校验） */
const payAmount = computed(() => {
  const total = parseFloat(totalPrice.value) || 0
  const discount = selectedCoupon.value ? parseFloat(selectedCoupon.value.discountAmount || 0) : 0
  return Math.max(0, total - discount).toFixed(2)
})

const couponBtnText = computed(() => {
  if (loadingCoupons.value) return '加载中...'
  if (selectedCoupon.value) return '更换'
  return '选择优惠券'
})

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

/** 修改商品数量（数量变化后清空已选优惠券，避免门槛失效） */
const changeQty = async (item, delta) => {
  const newQty = item.quantity + delta
  if (newQty < 1) return
  try {
    const res = await api.updateCart(item.id, newQty)
    if (res.data.code === 200) {
      item.quantity = newQty
      clearCoupon()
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
    clearCoupon()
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
    clearCoupon()
    toast.success('购物车已清空')
  } catch (e) {
    toast.error('清空失败')
  }
}

/** 打开优惠券选择弹窗：调用后端获取可用列表（金额由后端计算） */
const openCouponPicker = async () => {
  if (!items.value.length) return
  loadingCoupons.value = true
  try {
    const res = await api.getUsableCoupons(totalPrice.value)
    if (res.data.code === 200) {
      usableCoupons.value = res.data.data || []
      tempSelectedId.value = selectedCoupon.value ? selectedCoupon.value.id : null
      showCouponModal.value = true
    } else {
      toast.error(res.data.msg || '加载优惠券失败')
    }
  } catch (e) {
    toast.error('加载优惠券失败')
  } finally {
    loadingCoupons.value = false
  }
}

/** 确认选中的优惠券 */
const confirmCoupon = () => {
  if (tempSelectedId.value === null) {
    selectedCoupon.value = null
  } else {
    selectedCoupon.value = usableCoupons.value.find(uc => uc.id === tempSelectedId.value) || null
  }
  showCouponModal.value = false
}

/** 取消已选优惠券 */
const clearCoupon = () => {
  selectedCoupon.value = null
  tempSelectedId.value = null
}

/** 下单（携带 userCouponId 给后端，后端二次计算金额并锁定券） */
const handleCheckout = async () => {
  checkingOut.value = true
  try {
    const payload = selectedCoupon.value ? { userCouponId: selectedCoupon.value.id } : {}
    const res = await api.checkout(payload)
    if (res.data.code === 200) {
      toast.success('下单成功')
      items.value = []
      clearCoupon()
      router.push('/orders')
    } else {
      toast.error(res.data.msg || '下单失败')
    }
  } catch (e) {
    toast.error(e.response?.data?.msg || '下单失败，请重试')
  } finally {
    checkingOut.value = false
  }
}

/** 工具函数 */
const formatValue = (v) => {
  if (v === null || v === undefined) return '0'
  const n = Number(v)
  return Number.isInteger(n) ? n.toString() : n.toFixed(2).replace(/0+$/, '').replace(/\.$/, '')
}
const formatMoney = (v) => {
  const n = Number(v || 0)
  return n.toFixed(2)
}
const formatDate = (t) => t ? new Date(t).toLocaleDateString('zh-CN', { timeZone: 'Asia/Shanghai' }) : ''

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

/* 优惠券选择区 */
.coupon-pick { padding: 16px 20px; margin-bottom: 12px; }
.coupon-pick-header { display: flex; align-items: center; justify-content: space-between; }
.coupon-pick-header .title { font-size: 14px; color: #333; font-weight: 500; }
.btn-link { background: none; border: none; color: #ff5000; cursor: pointer; font-size: 14px; }
.btn-link:hover:not(:disabled) { text-decoration: underline; }
.btn-link:disabled { color: #ccc; cursor: not-allowed; }
.coupon-selected { display: flex; align-items: center; gap: 10px; margin-top: 12px; padding: 8px 12px; background: #fff5f0; border-radius: 6px; }
.coupon-selected .tag { background: #ff5000; color: #fff; font-size: 12px; padding: 2px 6px; border-radius: 4px; }
.coupon-selected .name { color: #333; font-size: 13px; flex: 1; }
.coupon-selected .discount { color: #ff5000; font-weight: 600; font-size: 14px; }
.btn-clear { background: none; border: 1px solid #ddd; color: #666; padding: 4px 10px; border-radius: 4px; cursor: pointer; font-size: 12px; }
.btn-clear:hover { border-color: #ff5000; color: #ff5000; }
.coupon-empty { margin-top: 8px; color: #999; font-size: 13px; }

/* 合计栏 */
.cart-footer { display: flex; justify-content: space-between; align-items: center; padding: 24px; margin-top: 8px; }
.amount-detail { display: flex; flex-direction: column; gap: 6px; }
.amount-row { display: flex; gap: 16px; align-items: baseline; font-size: 13px; color: #666; }
.amount-row span:first-child { min-width: 80px; }
.amount-row .discount-text { color: #ff5000; font-weight: 500; }
.amount-row.total { margin-top: 4px; }
.amount-row.total span:first-child { color: #333; font-size: 14px; }
.total-price { color: #ff5000; font-size: 28px; font-weight: bold; }
.footer-actions { display: flex; gap: 12px; }
.empty-cart { text-align: center; padding: 80px; }
.empty-cart p { color: #999; margin-bottom: 24px; font-size: 16px; }
.loading-text { text-align: center; color: #999; padding: 80px; }

/* 选券弹窗 */
.modal-overlay { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(0,0,0,0.4); display: flex; align-items: center; justify-content: center; z-index: 200; }
.modal-box { background: #fff; border-radius: 12px; padding: 28px; width: 480px; max-width: 90vw; max-height: 80vh; display: flex; flex-direction: column; }
.modal-box h3 { margin-bottom: 8px; font-size: 18px; color: #222; }
.coupon-modal { width: 540px; }
.picker-tip { color: #999; font-size: 13px; margin-bottom: 16px; }
.picker-list { flex: 1; overflow-y: auto; display: flex; flex-direction: column; gap: 10px; max-height: 50vh; }
.picker-item { display: flex; align-items: stretch; min-height: 86px; border: 2px solid #f0f0f0; border-radius: 8px; cursor: pointer; transition: border-color 0.2s; overflow: hidden; }
.picker-item:hover { border-color: #ffb38a; }
.picker-item.selected { border-color: #ff5000; background: #fff8f3; }
.picker-left { width: 100px; flex-shrink: 0; padding: 8px; display: flex; flex-direction: column; justify-content: center; align-items: center; color: #ff5000; border-right: 1px dashed #f0d0b8; }
.picker-value { display: flex; align-items: baseline; line-height: 1; }
.picker-value .symbol { font-size: 14px; }
.picker-value .num { font-size: 26px; font-weight: bold; margin: 0 2px; }
.picker-min { margin-top: 4px; font-size: 11px; color: #b8642a; }
.picker-mid { flex: 1; padding: 10px 14px; display: flex; flex-direction: column; justify-content: center; gap: 3px; }
.picker-name { font-size: 14px; color: #333; font-weight: 600; }
.picker-time { font-size: 12px; color: #999; }
.picker-discount { font-size: 12px; color: #ff5000; font-weight: 500; }
.picker-radio { width: 50px; flex-shrink: 0; display: flex; align-items: center; justify-content: center; }
.radio-circle { width: 18px; height: 18px; border-radius: 50%; border: 2px solid #ddd; transition: all 0.2s; }
.radio-circle.checked { border-color: #ff5000; background: #ff5000; box-shadow: inset 0 0 0 3px #fff; }
.picker-empty { text-align: center; color: #999; padding: 32px 0; }
.modal-actions { display: flex; justify-content: flex-end; gap: 12px; margin-top: 16px; }
</style>
