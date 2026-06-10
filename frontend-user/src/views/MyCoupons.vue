<template>
  <div class="coupons-page">
    <h2>我的优惠券</h2>
    <!-- Tab 切换：可用 / 已使用 / 已过期 -->
    <div class="tab-bar">
      <div v-for="tab in tabs" :key="tab.value"
           class="tab-item" :class="{ active: activeTab === tab.value }"
           @click="switchTab(tab.value)">
        {{ tab.label }}
      </div>
    </div>

    <!-- 优惠券列表 -->
    <div v-if="list.length" class="coupon-list">
      <div v-for="uc in list" :key="uc.id" class="coupon-card" :class="couponClass(uc)">
        <div class="coupon-left">
          <div class="coupon-value">
            <template v-if="uc.coupon?.type === 1">
              <span class="symbol">¥</span>
              <span class="num">{{ formatValue(uc.coupon?.value) }}</span>
            </template>
            <template v-else-if="uc.coupon?.type === 2">
              <span class="num">{{ formatValue(uc.coupon?.value) }}</span>
              <span class="symbol">折</span>
            </template>
          </div>
          <div class="coupon-threshold">
            满 ¥{{ formatValue(uc.coupon?.minAmount) }} 可用
          </div>
        </div>
        <div class="coupon-right">
          <div class="coupon-name">{{ uc.coupon?.name }}</div>
          <div class="coupon-desc">{{ uc.coupon?.description || '全场通用' }}</div>
          <div class="coupon-time">
            有效期：{{ formatDate(uc.coupon?.startTime) }} 至 {{ formatDate(uc.coupon?.endTime) }}
          </div>
          <div class="coupon-status">{{ statusText(uc) }}</div>
        </div>
      </div>
    </div>

    <!-- 空状态 -->
    <div v-else-if="!loading" class="empty card">
      <p>{{ emptyText }}</p>
      <router-link to="/" class="btn btn-primary">去逛逛</router-link>
    </div>
    <p v-else class="loading-text">加载中...</p>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import api from '../api'
import toast from '../utils/toast'

/** Tab 定义：available / used / expired */
const tabs = [
  { label: '可用', value: 'available' },
  { label: '已使用', value: 'used' },
  { label: '已过期', value: 'expired' }
]
const activeTab = ref('available')
const list = ref([])
const loading = ref(false)

const emptyText = computed(() => {
  if (activeTab.value === 'available') return '暂无可用优惠券'
  if (activeTab.value === 'used') return '暂无已使用优惠券'
  return '暂无已过期优惠券'
})

/** 切换 Tab 并重新加载 */
const switchTab = (tab) => {
  if (activeTab.value === tab) return
  activeTab.value = tab
  loadCoupons()
}

/** 加载我的优惠券列表 */
const loadCoupons = async () => {
  loading.value = true
  try {
    const res = await api.getMyCoupons(activeTab.value)
    list.value = res.data.code === 200 ? (res.data.data || []) : []
  } catch (e) {
    toast.error('加载优惠券失败')
    list.value = []
  } finally {
    loading.value = false
  }
}

/** 显示金额/折扣值，去掉无意义的 .00 */
const formatValue = (v) => {
  if (v === null || v === undefined) return '0'
  const n = Number(v)
  return Number.isInteger(n) ? n.toString() : n.toFixed(2).replace(/0+$/, '').replace(/\.$/, '')
}

/** 格式化日期 */
const formatDate = (t) => t ? new Date(t).toLocaleDateString('zh-CN', { timeZone: 'Asia/Shanghai' }) : ''

/** 状态文案：根据当前 Tab 与领取记录决定 */
const statusText = (uc) => {
  if (activeTab.value === 'used') return '已使用'
  if (activeTab.value === 'expired') return '已过期'
  return uc.status === 1 ? '锁定中（订单待支付）' : '可使用'
}

/** 卡片样式：失效灰色 */
const couponClass = (uc) => ({
  'coupon-disabled': activeTab.value !== 'available',
  'coupon-locked': activeTab.value === 'available' && uc.status === 1
})

onMounted(loadCoupons)
</script>

<style scoped>
.coupons-page h2 { margin-bottom: 24px; font-size: 20px; color: #222; }
.tab-bar { display: flex; border-bottom: 2px solid #f0f0f0; margin-bottom: 20px; }
.tab-item { padding: 12px 28px; cursor: pointer; font-size: 15px; color: #666; position: relative; transition: color 0.2s; }
.tab-item:hover { color: #ff5000; }
.tab-item.active { color: #ff5000; font-weight: 600; }
.tab-item.active::after { content: ''; position: absolute; left: 0; right: 0; bottom: -2px; height: 2px; background: #ff5000; }

.coupon-list { display: grid; grid-template-columns: repeat(auto-fill, minmax(360px, 1fr)); gap: 16px; }
.coupon-card { display: flex; background: linear-gradient(135deg, #ff6b3d, #ff5000); border-radius: 10px; overflow: hidden; color: #fff; min-height: 130px; box-shadow: 0 2px 8px rgba(255,80,0,0.15); }
.coupon-card.coupon-disabled { background: linear-gradient(135deg, #b8b8b8, #999); box-shadow: none; }
.coupon-card.coupon-locked { background: linear-gradient(135deg, #ffae8a, #ff8d5e); }

.coupon-left { width: 130px; flex-shrink: 0; padding: 16px; display: flex; flex-direction: column; justify-content: center; align-items: center; border-right: 1px dashed rgba(255,255,255,0.5); }
.coupon-value { display: flex; align-items: baseline; line-height: 1; }
.coupon-value .symbol { font-size: 20px; font-weight: 500; }
.coupon-value .num { font-size: 38px; font-weight: bold; margin: 0 2px; }
.coupon-threshold { margin-top: 6px; font-size: 12px; opacity: 0.9; text-align: center; }

.coupon-right { flex: 1; padding: 16px 18px; display: flex; flex-direction: column; gap: 4px; }
.coupon-name { font-size: 16px; font-weight: 600; margin-bottom: 2px; }
.coupon-desc { font-size: 12px; opacity: 0.9; }
.coupon-time { font-size: 12px; opacity: 0.85; }
.coupon-status { margin-top: auto; font-size: 12px; align-self: flex-end; padding: 3px 10px; background: rgba(255,255,255,0.25); border-radius: 12px; }

.empty { text-align: center; padding: 80px; }
.empty p { color: #999; margin-bottom: 24px; }
.loading-text { text-align: center; color: #999; padding: 80px; }
</style>
