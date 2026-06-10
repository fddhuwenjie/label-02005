<template>
  <div class="admin-layout">
    <aside class="sidebar">
      <div class="logo">🛒 商城管理</div>
      <nav class="menu">
        <div class="menu-item active">
          <el-icon><Ticket /></el-icon>
          <span>优惠券管理</span>
        </div>
      </nav>
    </aside>
    <main class="main-content">
      <header class="page-header">
        <h2>优惠券管理</h2>
        <div class="header-right">
          <span class="admin-name">管理员</span>
          <el-button size="small" @click="handleLogout">退出</el-button>
        </div>
      </header>

      <div class="toolbar">
        <el-button type="primary" @click="openCreateDialog">
          <el-icon><Plus /></el-icon>
          创建优惠券
        </el-button>
      </div>

      <div class="table-card">
        <el-table :data="coupons" v-loading="loading" border stripe>
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="name" label="优惠券名称" min-width="180" />
          <el-table-column label="类型" width="100">
            <template #default="{ row }">
              <el-tag :type="row.type === 1 ? 'danger' : 'warning'" size="small">
                {{ row.type === 1 ? '满减券' : '折扣券' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="面值/折扣" width="120">
            <template #default="{ row }">
              <span class="coupon-value">
                <template v-if="row.type === 1">¥{{ row.value }}</template>
                <template v-else>{{ (row.value * 10).toFixed(1) }}折</template>
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="minAmount" label="使用门槛" width="120">
            <template #default="{ row }">满{{ row.minAmount }}元</template>
          </el-table-column>
          <el-table-column label="发放进度" width="180">
            <template #default="{ row }">
              <div class="progress-wrap">
                <el-progress :percentage="Math.round(row.receivedCount / row.totalCount * 100)"
                             :stroke-width="10" size="small" />
                <span class="progress-text">{{ row.receivedCount }}/{{ row.totalCount }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="usedCount" label="已使用" width="80" />
          <el-table-column label="领取方式" width="120">
            <template #default="{ row }">
              <el-tag :type="row.receiveType === 1 ? 'info' : 'success'" size="small">
                {{ row.receiveType === 1 ? '手动发放' : '自动领取' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="有效期" width="240">
            <template #default="{ row }">
              <div class="date-range">
                <span>{{ formatDate(row.startTime) }}</span>
                <span class="date-sep">至</span>
                <span>{{ formatDate(row.endTime) }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-switch v-model="row.status" :active-value="1" :inactive-value="0"
                         @change="handleStatusChange(row)" size="small" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="180" fixed="right">
            <template #default="{ row }">
              <el-button size="small" type="primary" link @click="openGrantDialog(row)">
                发放
              </el-button>
              <el-button size="small" type="danger" link
                         :disabled="row.status === 0"
                         @click="handleDisable(row)">
                禁用
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </main>

    <el-dialog v-model="createDialogVisible" title="创建优惠券" width="560px">
      <el-form :model="createForm" label-width="100px">
        <el-form-item label="优惠券名称">
          <el-input v-model="createForm.name" placeholder="请输入优惠券名称" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="createForm.type">
            <el-radio :value="1">满减券</el-radio>
            <el-radio :value="2">折扣券</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="面值/折扣">
          <el-input-number v-model="createForm.value" :min="0.01" :step="0.01" :precision="2" style="width: 200px" />
          <span class="form-tip">
            满减券输入金额（元），折扣券输入折扣率（如0.8表示8折）
          </span>
        </el-form-item>
        <el-form-item label="使用门槛">
          <el-input-number v-model="createForm.minAmount" :min="0" :step="1" :precision="2" style="width: 200px" />
          <span class="form-tip">元，0表示无门槛</span>
        </el-form-item>
        <el-form-item label="发放总量">
          <el-input-number v-model="createForm.totalCount" :min="1" :step="1" style="width: 200px" />
          <span class="form-tip">张</span>
        </el-form-item>
        <el-form-item label="领取方式">
          <el-radio-group v-model="createForm.receiveType">
            <el-radio :value="1">手动发放</el-radio>
            <el-radio :value="2">全站自动领取</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="有效期">
          <el-date-picker
            v-model="createForm.dateRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleCreate" :loading="creating">创建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="grantDialogVisible" title="发放优惠券" width="480px">
      <div class="grant-coupon-info" v-if="grantCoupon">
        <div class="grant-coupon-name">{{ grantCoupon.name }}</div>
        <div class="grant-coupon-desc">
          <span v-if="grantCoupon.type === 1">满{{ grantCoupon.minAmount }}减{{ grantCoupon.value }}</span>
          <span v-else>满{{ grantCoupon.minAmount }}享{{ (grantCoupon.value * 10).toFixed(1) }}折</span>
        </div>
      </div>
      <el-form label-width="100px" style="margin-top: 20px">
        <el-form-item label="用户ID列表">
          <el-input
            v-model="grantUserIds"
            type="textarea"
            :rows="4"
            placeholder="请输入用户ID，多个用逗号分隔，如：1,2,3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="grantDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleGrant" :loading="granting">发放</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Ticket } from '@element-plus/icons-vue'
import api from '../api'

const router = useRouter()
const coupons = ref([])
const loading = ref(false)
const creating = ref(false)
const granting = ref(false)

const createDialogVisible = ref(false)
const createForm = ref({
  name: '',
  type: 1,
  value: 10,
  minAmount: 0,
  totalCount: 100,
  receiveType: 2,
  dateRange: []
})

const grantDialogVisible = ref(false)
const grantCoupon = ref(null)
const grantUserIds = ref('')

const formatDate = (d) => {
  if (!d) return ''
  const date = new Date(d)
  return date.toLocaleString('zh-CN', { timeZone: 'Asia/Shanghai' })
}

const loadCoupons = async () => {
  loading.value = true
  try {
    const res = await api.getAdminCoupons()
    if (res.data.code === 200) {
      coupons.value = res.data.data || []
    } else {
      ElMessage.error(res.data.msg || '加载失败')
    }
  } catch (e) {
    ElMessage.error('加载优惠券列表失败')
  } finally {
    loading.value = false
  }
}

const openCreateDialog = () => {
  createForm.value = {
    name: '',
    type: 1,
    value: 10,
    minAmount: 0,
    totalCount: 100,
    receiveType: 2,
    dateRange: []
  }
  createDialogVisible.value = true
}

const handleCreate = async () => {
  if (!createForm.value.name.trim()) {
    ElMessage.warning('请输入优惠券名称')
    return
  }
  if (!createForm.value.type) {
    ElMessage.warning('请选择优惠券类型')
    return
  }
  if (!createForm.value.value || createForm.value.value <= 0) {
    ElMessage.warning('请输入有效的面值或折扣率')
    return
  }
  if (createForm.value.type === 2 && createForm.value.value >= 1) {
    ElMessage.warning('折扣券折扣率必须小于1')
    return
  }
  if (!createForm.value.totalCount || createForm.value.totalCount <= 0) {
    ElMessage.warning('请输入有效的发放总量')
    return
  }
  if (!createForm.value.dateRange || createForm.value.dateRange.length !== 2) {
    ElMessage.warning('请选择有效期')
    return
  }

  creating.value = true
  try {
    const res = await api.createCoupon({
      name: createForm.value.name.trim(),
      type: createForm.value.type,
      value: createForm.value.value,
      minAmount: createForm.value.minAmount,
      totalCount: createForm.value.totalCount,
      receiveType: createForm.value.receiveType,
      startTime: createForm.value.dateRange[0],
      endTime: createForm.value.dateRange[1]
    })
    if (res.data.code === 200) {
      ElMessage.success('创建成功')
      createDialogVisible.value = false
      loadCoupons()
    } else {
      ElMessage.error(res.data.msg || '创建失败')
    }
  } catch (e) {
    ElMessage.error('创建失败，请重试')
  } finally {
    creating.value = false
  }
}

const handleStatusChange = async (row) => {
  const newStatus = row.status
  const action = newStatus === 1 ? '启用' : '禁用'
  try {
    await ElMessageBox.confirm(`确定要${action}该优惠券吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    const res = await api.updateCouponStatus(row.id, newStatus)
    if (res.data.code === 200) {
      ElMessage.success(`${action}成功`)
    } else {
      ElMessage.error(res.data.msg || `${action}失败`)
      row.status = newStatus === 1 ? 0 : 1
    }
  } catch (e) {
    if (e !== 'cancel') {
      row.status = newStatus === 1 ? 0 : 1
    }
  }
}

const handleDisable = (row) => {
  row.status = 0
  handleStatusChange(row)
}

const openGrantDialog = (coupon) => {
  grantCoupon.value = coupon
  grantUserIds.value = ''
  grantDialogVisible.value = true
}

const handleGrant = async () => {
  if (!grantUserIds.value.trim()) {
    ElMessage.warning('请输入用户ID')
    return
  }
  const userIds = grantUserIds.value
    .split(/[,，\s]+/)
    .map(s => parseInt(s.trim()))
    .filter(id => !isNaN(id) && id > 0)
  if (!userIds.length) {
    ElMessage.warning('请输入有效的用户ID')
    return
  }

  granting.value = true
  try {
    const res = await api.grantCoupon({
      couponId: grantCoupon.value.id,
      userIds: userIds
    })
    if (res.data.code === 200) {
      ElMessage.success(res.data.data || '发放完成')
      grantDialogVisible.value = false
      loadCoupons()
    } else {
      ElMessage.error(res.data.msg || '发放失败')
    }
  } catch (e) {
    ElMessage.error('发放失败，请重试')
  } finally {
    granting.value = false
  }
}

const handleLogout = async () => {
  try {
    await api.logout()
  } catch (e) { /* ignore */ }
  localStorage.removeItem('admin_token')
  ElMessage.success('已退出登录')
  router.push('/login')
}

onMounted(() => {
  loadCoupons()
})
</script>

<style scoped>
.admin-layout {
  display: flex;
  min-height: 100vh;
}
.sidebar {
  width: 220px;
  background: #001529;
  color: #fff;
  flex-shrink: 0;
}
.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  font-weight: bold;
  border-bottom: 1px solid rgba(255,255,255,0.1);
}
.menu {
  padding: 12px 0;
}
.menu-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 24px;
  cursor: pointer;
  transition: background 0.2s;
  color: rgba(255,255,255,0.7);
}
.menu-item:hover {
  background: rgba(255,255,255,0.08);
  color: #fff;
}
.menu-item.active {
  background: #1890ff;
  color: #fff;
}
.main-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.page-header {
  height: 60px;
  background: #fff;
  border-bottom: 1px solid #e8e8e8;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
}
.page-header h2 {
  font-size: 18px;
  color: #333;
  margin: 0;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}
.admin-name {
  color: #666;
  font-size: 14px;
}
.toolbar {
  padding: 16px 24px;
  background: #fff;
  border-bottom: 1px solid #e8e8e8;
}
.table-card {
  flex: 1;
  padding: 16px 24px;
  overflow: auto;
}
.coupon-value { color: #ff5000; font-weight: bold; }
.progress-wrap { display: flex; align-items: center; gap: 10px; }
.progress-text { font-size: 12px; color: #999; }
.date-range { font-size: 13px; color: #666; line-height: 1.6; }
.date-sep { margin: 0 4px; color: #999; }
.form-tip { margin-left: 10px; font-size: 12px; color: #999; }
.grant-coupon-info {
  padding: 20px;
  background: linear-gradient(135deg, #fff5f0, #fff);
  border-radius: 10px;
  text-align: center;
}
.grant-coupon-name { font-size: 18px; font-weight: bold; color: #333; margin-bottom: 8px; }
.grant-coupon-desc { color: #ff5000; font-size: 14px; }
</style>
