<template>
  <div class="coupons-page">
    <h2>我的优惠券</h2>
    <div class="tabs">
      <div :class="['tab', activeTab === 0 ? 'active' : '']" @click="switchTab(0)">可用</div>
      <div :class="['tab', activeTab === 1 ? 'active' : '']" @click="switchTab(1)">已使用</div>
      <div :class="['tab', activeTab === 2 ? 'active' : '']" @click="switchTab(2)">已过期</div>
    </div>
    <div v-if="coupons.length" class="coupon-list">
      <div v-for="uc in coupons" :key="uc.id" :class="['coupon-card', getStatusClass(uc.status)]">
        <div class="coupon-left">
          <div class="coupon-value">
            <template v-if="uc.coupon.type === 1">
              <span class="symbol">¥</span>
              <span class="amount">{{ uc.coupon.amount }}</span>
            </template>
            <template v-else>
              <span class="discount">{{ (uc.coupon.discount * 10).toFixed(1) }}</span>
              <span class="symbol">折</span>
            </template>
          </div>
          <div class="coupon-condition">
            满{{ uc.coupon.minAmount || 0 }}元可用
          </div>
        </div>
        <div class="coupon-right">
          <div class="coupon-name">{{ uc.coupon.name }}</div>
          <div class="coupon-time">有效期至 {{ formatDate(uc.coupon.endTime) }}</div>
          <div class="coupon-status" v-if="uc.status !== 0">
            {{ uc.status === 1 ? '已使用' : '已过期' }}
          </div>
        </div>
      </div>
    </div>
    <div v-else class="empty">
      <p>{{ activeTab === 0 ? '暂无可用优惠券' : activeTab === 1 ? '暂无已使用优惠券' : '暂无已过期优惠券' }}</p>
      <router-link to="/" class="btn btn-primary">去领券</router-link>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api from '../api'

const activeTab = ref(0)
const coupons = ref([])

const loadCoupons = async () => {
  try {
    const res = await api.getMyCoupons(activeTab.value)
    coupons.value = res.data.code === 200 ? (res.data.data || []) : []
  } catch (e) {
    coupons.value = []
  }
}

const switchTab = (tab) => {
  activeTab.value = tab
  loadCoupons()
}

const formatDate = (t) => {
  if (!t) return ''
  return new Date(t).toLocaleDateString('zh-CN', { timeZone: 'Asia/Shanghai' })
}

const getStatusClass = (status) => {
  if (status === 1) return 'used'
  if (status === 2) return 'expired'
  return ''
}

onMounted(loadCoupons)
</script>

<style scoped>
.coupons-page h2 { margin-bottom: 20px; font-size: 20px; color: #222; }
.tabs { display: flex; gap: 0; margin-bottom: 20px; border-bottom: 2px solid #f0f0f0; }
.tab { padding: 12px 32px; cursor: pointer; font-size: 15px; color: #666; border-bottom: 2px solid transparent; margin-bottom: -2px; }
.tab.active { color: #ff5000; border-bottom-color: #ff5000; font-weight: 600; }
.coupon-list { display: flex; flex-direction: column; gap: 12px; }
.coupon-card { display: flex; background: linear-gradient(135deg, #ff5000, #ff7722); border-radius: 12px; overflow: hidden; color: white; position: relative; }
.coupon-card.used { background: linear-gradient(135deg, #999, #bbb); }
.coupon-card.expired { background: linear-gradient(135deg, #ccc, #ddd); color: #888; }
.coupon-left { width: 160px; padding: 24px 16px; display: flex; flex-direction: column; align-items: center; justify-content: center; border-right: 2px dashed rgba(255,255,255,0.3); position: relative; }
.coupon-left::before, .coupon-left::after { content: ''; position: absolute; width: 16px; height: 16px; border-radius: 50%; background: #f5f5f5; right: -8px; }
.coupon-left::before { top: -8px; }
.coupon-left::after { bottom: -8px; }
.coupon-value { display: flex; align-items: baseline; }
.coupon-value .symbol { font-size: 18px; }
.coupon-value .amount { font-size: 42px; font-weight: bold; margin: 0 2px; }
.coupon-value .discount { font-size: 42px; font-weight: bold; }
.coupon-condition { font-size: 12px; opacity: 0.9; margin-top: 6px; }
.coupon-right { flex: 1; padding: 20px 24px; display: flex; flex-direction: column; justify-content: center; position: relative; }
.coupon-name { font-size: 18px; font-weight: 600; margin-bottom: 8px; }
.coupon-time { font-size: 13px; opacity: 0.85; }
.coupon-status { position: absolute; right: 20px; top: 50%; transform: translateY(-50%); font-size: 14px; border: 1px solid currentColor; padding: 4px 12px; border-radius: 4px; opacity: 0.7; }
.empty { text-align: center; padding: 80px 20px; }
.empty p { color: #999; margin-bottom: 24px; font-size: 15px; }
</style>
