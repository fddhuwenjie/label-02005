<template>
  <div class="coupons-page">
    <h2>我的优惠券</h2>
    <el-tabs v-model="activeTab" @tab-change="loadCoupons" class="coupon-tabs">
      <el-tab-pane label="可使用" name="0"></el-tab-pane>
      <el-tab-pane label="已使用" name="1"></el-tab-pane>
      <el-tab-pane label="已过期" name="2"></el-tab-pane>
    </el-tabs>

    <div v-if="coupons.length" class="coupon-list">
      <div v-for="coupon in coupons" :key="coupon.id"
           class="coupon-card" :class="{ disabled: coupon.status !== 0 }">
        <div class="coupon-left">
          <div class="coupon-value">
            <span v-if="coupon.type === 1" class="value-symbol">¥</span>
            <span class="value-num">
              {{ coupon.type === 1 ? coupon.value : (coupon.value * 10).toFixed(1) }}
            </span>
            <span v-if="coupon.type === 2" class="value-unit">折</span>
          </div>
          <div class="coupon-condition">
            满{{ coupon.minAmount }}可用
          </div>
        </div>
        <div class="coupon-right">
          <div class="coupon-name">{{ coupon.couponName }}</div>
          <div class="coupon-time">
            有效期至 {{ formatTime(coupon.expireTime) }}
          </div>
          <div class="coupon-status">
            <span v-if="coupon.status === 0" class="status-usable">可使用</span>
            <span v-else-if="coupon.status === 1" class="status-used">已使用</span>
            <span v-else class="status-expired">已过期</span>
          </div>
        </div>
      </div>
    </div>
    <div v-else-if="!loading" class="empty card">
      <p>暂无优惠券</p>
      <router-link to="/" class="btn btn-primary">去逛逛</router-link>
    </div>
    <p v-else class="loading-text">加载中...</p>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import api from '../api'
import toast from '../utils/toast'

const router = useRouter()
const activeTab = ref('0')
const coupons = ref([])
const loading = ref(true)

const formatTime = (t) => {
  if (!t) return ''
  const d = new Date(t)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

const loadCoupons = async () => {
  loading.value = true
  try {
    const res = await api.getMyCoupons(parseInt(activeTab.value))
    if (res.data.code === 200) {
      coupons.value = res.data.data || []
    }
  } catch (e) {
    toast.error('加载优惠券失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadCoupons()
})
</script>

<style scoped>
.coupons-page h2 { margin-bottom: 20px; font-size: 20px; color: #222; }
.coupon-tabs { margin-bottom: 20px; }
.coupon-list { display: flex; flex-direction: column; gap: 16px; }

.coupon-card {
  display: flex;
  background: linear-gradient(135deg, #fff5f0 0%, #ffffff 100%);
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0,0,0,0.08);
  position: relative;
}
.coupon-card.disabled {
  background: linear-gradient(135deg, #f5f5f5 0%, #fafafa 100%);
  opacity: 0.7;
}

.coupon-left {
  width: 140px;
  padding: 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #ff6b00 0%, #ff8c33 100%);
  color: #fff;
  position: relative;
}
.coupon-card.disabled .coupon-left {
  background: linear-gradient(135deg, #999 0%, #bbb 100%);
}

.coupon-left::after {
  content: '';
  position: absolute;
  right: -6px;
  top: 50%;
  transform: translateY(-50%);
  width: 12px;
  height: 12px;
  background: #fff;
  border-radius: 50%;
}

.coupon-value { display: flex; align-items: baseline; }
.value-symbol { font-size: 16px; font-weight: 500; }
.value-num { font-size: 36px; font-weight: bold; line-height: 1; }
.value-unit { font-size: 16px; font-weight: 500; }
.coupon-condition { font-size: 12px; margin-top: 6px; opacity: 0.9; }

.coupon-right {
  flex: 1;
  padding: 20px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  position: relative;
}
.coupon-name { font-size: 16px; font-weight: 500; color: #333; margin-bottom: 8px; }
.coupon-time { font-size: 13px; color: #999; margin-bottom: 8px; }
.coupon-status { position: absolute; top: 20px; right: 20px; }
.status-usable { color: #ff5000; font-size: 13px; font-weight: 500; }
.status-used { color: #999; font-size: 13px; }
.status-expired { color: #999; font-size: 13px; }

.empty { text-align: center; padding: 80px; }
.empty p { color: #999; margin-bottom: 24px; }
.loading-text { text-align: center; color: #999; padding: 80px; }
</style>
