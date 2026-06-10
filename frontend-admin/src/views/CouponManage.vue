<template>
  <div class="coupon-manage">
    <div class="page-header">
      <h2>优惠券管理</h2>
      <el-button type="primary" @click="openCreateDialog">创建优惠券</el-button>
    </div>

    <el-table :data="coupons" border stripe v-loading="loading" style="width: 100%">
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="name" label="名称" min-width="140" />
      <el-table-column label="类型" width="90">
        <template #default="{ row }">
          <el-tag :type="row.type === 1 ? 'danger' : 'warning'" size="small">
            {{ row.type === 1 ? '满减券' : '折扣券' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="面额/折扣" width="100">
        <template #default="{ row }">
          {{ row.type === 1 ? '¥' + row.value : row.value + '折' }}
        </template>
      </el-table-column>
      <el-table-column label="使用门槛" width="100">
        <template #default="{ row }">
          {{ row.minAmount > 0 ? '满' + row.minAmount : '无门槛' }}
        </template>
      </el-table-column>
      <el-table-column label="发放方式" width="110">
        <template #default="{ row }">
          <el-tag :type="row.distributeType === 1 ? 'info' : 'success'" size="small">
            {{ row.distributeType === 1 ? '手动发放' : '自动领取' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="发放/总量" width="100">
        <template #default="{ row }">
          {{ row.issuedCount }}/{{ row.totalCount }}
        </template>
      </el-table-column>
      <el-table-column label="有效期" min-width="180">
        <template #default="{ row }">
          {{ formatTime(row.startTime) }} ~ {{ formatTime(row.endTime) }}
        </template>
      </el-table-column>
      <el-table-column label="状态" width="80">
        <template #default="{ row }">
          <el-switch :model-value="row.status === 1" @change="toggleStatus(row)" active-text="启用" inactive-text="禁用" />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openDistributeDialog(row)" :disabled="row.status !== 1">发放</el-button>
          <el-button size="small" type="primary" @click="openEditDialog(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="handleDelete(row)" :disabled="row.issuedCount > 0">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="showCreateDialog" :title="editingCoupon ? '编辑优惠券' : '创建优惠券'" width="560px" destroy-on-close>
      <el-form :model="couponForm" label-width="100px" :rules="formRules" ref="formRef">
        <el-form-item label="名称" prop="name">
          <el-input v-model="couponForm.name" placeholder="如：新人满减券" />
        </el-form-item>
        <el-form-item label="类型" prop="type">
          <el-radio-group v-model="couponForm.type">
            <el-radio :value="1">满减券</el-radio>
            <el-radio :value="2">折扣券</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="couponForm.type === 1 ? '减免金额' : '折扣率'" prop="value">
          <el-input-number v-model="couponForm.value" :min="couponForm.type === 1 ? 0.01 : 1" :max="couponForm.type === 1 ? 9999 : 9.9" :precision="2" :step="couponForm.type === 1 ? 10 : 0.5" />
          <span class="form-tip">{{ couponForm.type === 1 ? '元' : '折（如8.0表示8折）' }}</span>
        </el-form-item>
        <el-form-item label="使用门槛" prop="minAmount">
          <el-input-number v-model="couponForm.minAmount" :min="0" :precision="2" :step="50" />
          <span class="form-tip">0表示无门槛</span>
        </el-form-item>
        <el-form-item label="发放总量" prop="totalCount">
          <el-input-number v-model="couponForm.totalCount" :min="1" :step="100" />
        </el-form-item>
        <el-form-item label="每人限领" prop="receiveLimit">
          <el-input-number v-model="couponForm.receiveLimit" :min="1" :max="10" />
        </el-form-item>
        <el-form-item label="发放方式" prop="distributeType">
          <el-radio-group v-model="couponForm.distributeType">
            <el-radio :value="1">手动发放</el-radio>
            <el-radio :value="2">全站自动领取</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="有效期" prop="dateRange">
          <el-date-picker v-model="couponForm.dateRange" type="datetimerange" range-separator="至" start-placeholder="开始时间" end-placeholder="结束时间" value-format="YYYY-MM-DDTHH:mm:ss" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showDistributeDialog" title="手动发放优惠券" width="480px" destroy-on-close>
      <el-form label-width="100px">
        <el-form-item label="优惠券">
          <el-input :model-value="distributingCoupon?.name" disabled />
        </el-form-item>
        <el-form-item label="用户ID列表">
          <el-input v-model="distributeUserIds" type="textarea" :rows="4" placeholder="请输入用户ID，每行一个，如：&#10;1&#10;2&#10;3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDistributeDialog = false">取消</el-button>
        <el-button type="primary" @click="handleDistribute" :loading="distributing">发放</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'

const coupons = ref([])
const loading = ref(false)
const submitting = ref(false)
const distributing = ref(false)
const showCreateDialog = ref(false)
const showDistributeDialog = ref(false)
const editingCoupon = ref(null)
const distributingCoupon = ref(null)
const distributeUserIds = ref('')
const formRef = ref(null)

const defaultForm = () => ({
  name: '',
  type: 1,
  value: 10,
  minAmount: 100,
  totalCount: 100,
  receiveLimit: 1,
  distributeType: 2,
  dateRange: []
})

const couponForm = ref(defaultForm())

const formRules = {
  name: [{ required: true, message: '请输入优惠券名称', trigger: 'blur' }],
  type: [{ required: true, message: '请选择类型', trigger: 'change' }],
  value: [{ required: true, message: '请输入面额/折扣率', trigger: 'blur' }],
  totalCount: [{ required: true, message: '请输入发放总量', trigger: 'blur' }],
  distributeType: [{ required: true, message: '请选择发放方式', trigger: 'change' }],
  dateRange: [{ required: true, message: '请选择有效期', trigger: 'change' }]
}

const formatTime = (t) => {
  if (!t) return ''
  return new Date(t).toLocaleString('zh-CN', { timeZone: 'Asia/Shanghai' })
}

const loadCoupons = async () => {
  loading.value = true
  try {
    const res = await api.getCouponList()
    coupons.value = res.data.code === 200 ? (res.data.data || []) : []
  } catch (e) {
    ElMessage.error('加载优惠券列表失败')
  } finally {
    loading.value = false
  }
}

const openCreateDialog = () => {
  editingCoupon.value = null
  couponForm.value = defaultForm()
  showCreateDialog.value = true
}

const openEditDialog = (row) => {
  editingCoupon.value = row
  couponForm.value = {
    name: row.name,
    type: row.type,
    value: row.value,
    minAmount: row.minAmount,
    totalCount: row.totalCount,
    receiveLimit: row.receiveLimit,
    distributeType: row.distributeType,
    dateRange: [row.startTime, row.endTime]
  }
  showCreateDialog.value = true
}

const handleSubmit = async () => {
  if (!couponForm.value.dateRange || couponForm.value.dateRange.length !== 2) {
    ElMessage.warning('请选择有效期')
    return
  }
  submitting.value = true
  try {
    const payload = {
      name: couponForm.value.name,
      type: couponForm.value.type,
      value: couponForm.value.value,
      minAmount: couponForm.value.minAmount,
      totalCount: couponForm.value.totalCount,
      receiveLimit: couponForm.value.receiveLimit,
      distributeType: couponForm.value.distributeType,
      startTime: couponForm.value.dateRange[0],
      endTime: couponForm.value.dateRange[1]
    }
    let res
    if (editingCoupon.value) {
      payload.id = editingCoupon.value.id
      res = await api.updateCoupon(payload)
    } else {
      res = await api.createCoupon(payload)
    }
    if (res.data.code === 200) {
      ElMessage.success(editingCoupon.value ? '更新成功' : '创建成功')
      showCreateDialog.value = false
      await loadCoupons()
    } else {
      ElMessage.error(res.data.msg || '操作失败')
    }
  } catch (e) {
    ElMessage.error('操作失败')
  } finally {
    submitting.value = false
  }
}

const toggleStatus = async (row) => {
  try {
    const res = await api.toggleCouponStatus(row.id)
    if (res.data.code === 200) {
      ElMessage.success('状态已切换')
      await loadCoupons()
    } else {
      ElMessage.error(res.data.msg || '操作失败')
    }
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除该优惠券吗？', '提示', { type: 'warning' })
    const res = await api.deleteCoupon(row.id)
    if (res.data.code === 200) {
      ElMessage.success('删除成功')
      await loadCoupons()
    } else {
      ElMessage.error(res.data.msg || '删除失败')
    }
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const openDistributeDialog = (row) => {
  distributingCoupon.value = row
  distributeUserIds.value = ''
  showDistributeDialog.value = true
}

const handleDistribute = async () => {
  const ids = distributeUserIds.value.split('\n').map(s => s.trim()).filter(Boolean).map(Number).filter(n => !isNaN(n) && n > 0)
  if (ids.length === 0) {
    ElMessage.warning('请输入有效的用户ID')
    return
  }
  distributing.value = true
  try {
    const res = await api.distributeCoupon({
      couponId: distributingCoupon.value.id,
      userIds: ids
    })
    if (res.data.code === 200) {
      ElMessage.success('发放成功')
      showDistributeDialog.value = false
      await loadCoupons()
    } else {
      ElMessage.error(res.data.msg || '发放失败')
    }
  } catch (e) {
    ElMessage.error('发放失败')
  } finally {
    distributing.value = false
  }
}

onMounted(loadCoupons)
</script>

<style scoped>
.coupon-manage { padding: 0; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.page-header h2 { font-size: 20px; color: #333; margin: 0; }
.form-tip { margin-left: 8px; color: #999; font-size: 12px; }
</style>
