<template>
  <div class="admin-coupon-page">
    <div class="page-header">
      <h2>优惠券管理</h2>
      <el-button type="primary" @click="openCreateDialog">
        <el-icon><Plus /></el-icon>
        创建优惠券
      </el-button>
    </div>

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
          <span v-if="row.type === 1" class="coupon-value">¥{{ row.value }}</span>
          <span v-else class="coupon-value">{{ (row.value * 10).toFixed(1) }}折</span>
        </template>
      </el-table-column>
      <el-table-column prop="minAmount" label="使用门槛" width="120">
        <template #default="{ row }">满{{ row.minAmount }}元</template>
      </el-table-column>
      <el-table-column label="发放进度" width="160">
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
                     @click="handleStatusChange(row, 0)">
            禁用
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="createDialogVisible" title="创建优惠券" width="560px">
      <el-form :model="createForm" label-width="100px" ref="createFormRef">
        <el-form-item label="优惠券名称" prop="name"
                      :rules="[{ required: true, message: '请输入优惠券名称', trigger: 'blur' }]">
          <el-input v-model="createForm.name" placeholder="请输入优惠券名称" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="类型" prop="type"
                      :rules="[{ required: true, message: '请选择类型', trigger: 'change' }]">
          <el-radio-group v-model="createForm.type">
            <el-radio :value="1">满减券</el-radio>
            <el-radio :value="2">折扣券</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="面值/折扣" prop="value"
                      :rules="[{ required: true, message: '请输入面值或折扣率', trigger: 'blur' }]">
          <el-input-number v-model="createForm.value" :min="0.01" :step="0.01" :precision="2" style="width: 200px" />
          <span class="form-tip">
            满减券输入金额（元），折扣券输入折扣率（如0.8表示8折）
          </span>
        </el-form-item>
        <el-form-item label="使用门槛" prop="minAmount">
          <el-input-number v-model="createForm.minAmount" :min="0" :step="1" :precision="2" style="width: 200px" />
          <span class="form-tip">元，0表示无门槛</span>
        </el-form-item>
        <el-form-item label="发放总量" prop="totalCount"
                      :rules="[{ required: true, message: '请输入发放总量', trigger: 'blur' }]">
          <el-input-number v-model="createForm.totalCount" :min="1" :step="1" style="width: 200px" />
          <span class="form-tip">张</span>
        </el-form-item>
        <el-form-item label="领取方式" prop="receiveType"
                      :rules="[{ required: true, message: '请选择领取方式', trigger: 'change' }]">
          <el-radio-group v-model="createForm.receiveType">
            <el-radio :value="1">手动发放</el-radio>
            <el-radio :value="2">全站自动领取</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="有效期" prop="dateRange"
                      :rules="[{ required: true, message: '请选择有效期', trigger: 'change' }]">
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import api from '../api'

const coupons = ref([])
const loading = ref(false)
const creating = ref(false)
const granting = ref(false)

const createDialogVisible = ref(false)
const createFormRef = ref(null)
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

const handleStatusChange = async (row, targetStatus) => {
  const newStatus = targetStatus !== undefined ? targetStatus : row.status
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
      loadCoupons()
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

onMounted(() => {
  loadCoupons()
})
</script>

<style scoped>
.admin-coupon-page { padding: 24px; }
.page-header {
  display: flex; justify-content: space-between; align-items: center;
  margin-bottom: 20px;
}
.page-header h2 { font-size: 22px; color: #222; margin: 0; }
.coupon-value { color: #ff5000; font-weight: bold; }
.progress-wrap { display: flex; align-items: center; gap: 10px; }
.progress-text { font-size: 12px; color: #999; }
.date-range { font-size: 13px; color: #666; line-height: 1.6; }
.date-sep { margin: 0 4px; color: #999; }
.form-tip { margin-left: 10px; font-size: 12px; color: #999; }
.grant-coupon-info {
  padding: 20px; background: linear-gradient(135deg, #fff5f0, #fff);
  border-radius: 10px; text-align: center;
}
.grant-coupon-name { font-size: 18px; font-weight: bold; color: #333; margin-bottom: 8px; }
.grant-coupon-desc { color: #ff5000; font-size: 14px; }
</style>
