<template>
  <div class="coupons-page">
    <h2>我的优惠券</h2>
    <div class="tab-bar">
      <button v-for="tab in tabs" :key="tab.key" :class="['tab-btn', { active: activeTab === tab.key }]"
              @click="activeTab = tab.key">
        {{ tab.label }} ({{ getCount(tab.key) }})
      </button>
    </div>
    <div v-if="filteredCoupons.length" class="coupon-list">
      <div v-for="item in filteredCoupons" :key="item.id" :class="['coupon-card', `coupon-status-${item.status}`]">
        <div class="coupon-left" :class="item.couponType === 1 ? 'type-deduct' : 'type-discount'">
          <template v-if="item.couponType === 1">
            <span class="coupon-symbol">¥</span>
            <span class="coupon-value">{{ item.couponValue }}</span>
          </template>
          <template v-else>
            <span class="coupon-value">{{ item.couponValue }}</span>
            <span class="coupon-symbol">折</span>
          </template>
        </div>
        <div class="coupon-right">
          <div class="coupon-name">{{ item.couponName }}</div>
          <div class="coupon-condition">
            {{ item.couponType === 1 ? '满减券' : '折扣券' }}
            · 满{{ item.couponMinAmount }}元可用
          </div>
          <div class="coupon-time">
            {{ formatTime(item.couponStartTime) }} ~ {{ formatTime(item.couponEndTime) }}
          </div>
          <div v-if="item.status === 2" class="coupon-badge expired">已过期</div>
          <div v-else-if="item.status === 1" class="coupon-badge used">已使用</div>
        </div>
      </div>
    </div>
    <div v-else-if="!loading" class="empty card">
      <p>暂无{{ tabs.find(t => t.key === activeTab)?.label }}优惠券</p>
    </div>
    <p v-else class="loading-text">加载中...</p>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import api from '../api'
import toast from '../utils/toast'

const coupons = ref([])
const loading = ref(true)
const activeTab = ref(0)

const tabs = [
  { key: 0, label: '可用' },
  { key: 1, label: '已使用' },
  { key: 2, label: '已过期' }
]

const filteredCoupons = computed(() => {
  return coupons.value.filter(c => c.status === activeTab.value)
})

const getCount = (status) => {
  return coupons.value.filter(c => c.status === status).length
}

const formatTime = (t) => t ? new Date(t).toLocaleDateString('zh-CN', { timeZone: 'Asia/Shanghai' }) : ''

onMounted(async () => {
  try {
    const res = await api.getMyCoupons()
    coupons.value = res.data.code === 200 ? (res.data.data || []) : []
  } catch (e) {
    toast.error('加载优惠券失败')
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.coupons-page h2 { margin-bottom: 24px; font-size: 20px; color: #222; }
.tab-bar { display: flex; gap: 0; margin-bottom: 20px; border-bottom: 2px solid #f0f0f0; }
.tab-btn { padding: 12px 24px; border: none; background: none; font-size: 15px; color: #999; cursor: pointer; border-bottom: 2px solid transparent; margin-bottom: -2px; transition: all 0.2s; }
.tab-btn.active { color: #ff5000; border-bottom-color: #ff5000; font-weight: 600; }
.tab-btn:hover { color: #ff5000; }
.coupon-list { display: flex; flex-direction: column; gap: 12px; }
.coupon-card { display: flex; border-radius: 10px; overflow: hidden; background: #fff; border: 1px solid #f0f0f0; transition: all 0.2s; }
.coupon-card:hover { box-shadow: 0 4px 16px rgba(0,0,0,0.06); }
.coupon-status-2 { opacity: 0.6; }
.coupon-status-1 { opacity: 0.7; }
.coupon-left { width: 120px; display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 20px 12px; color: #fff; position: relative; }
.coupon-left::after { content: ''; position: absolute; right: 0; top: 0; bottom: 0; width: 0; height: 0; }
.type-deduct { background: linear-gradient(135deg, #ff5000, #ff7700); }
.type-discount { background: linear-gradient(135deg, #ff2442, #ff6b6b); }
.coupon-symbol { font-size: 14px; font-weight: 500; }
.coupon-value { font-size: 32px; font-weight: bold; line-height: 1.1; }
.coupon-right { flex: 1; padding: 16px 20px; position: relative; }
.coupon-name { font-size: 15px; font-weight: 600; color: #333; margin-bottom: 6px; }
.coupon-condition { font-size: 13px; color: #888; margin-bottom: 4px; }
.coupon-time { font-size: 12px; color: #bbb; }
.coupon-badge { position: absolute; top: 16px; right: 20px; padding: 2px 10px; border-radius: 10px; font-size: 12px; font-weight: 500; }
.coupon-badge.expired { background: #f5f5f5; color: #bbb; }
.coupon-badge.used { background: #f0f9ff; color: #409eff; }
.empty { text-align: center; padding: 80px; }
.empty p { color: #999; margin-bottom: 24px; }
.loading-text { text-align: center; color: #999; padding: 80px; }
</style>
