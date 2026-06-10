<template>
  <div>
    <el-card>
      <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px;">
        <h2 style="margin: 0;">优惠券管理</h2>
        <el-button type="primary" @click="openCreateDialog">创建优惠券</el-button>
      </div>
      <el-table :data="coupons" border style="width: 100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="名称" min-width="150" />
        <el-table-column label="类型" width="90">
          <template #default="{ row }">
            <el-tag :type="row.type === 1 ? 'danger' : 'warning'">
              {{ row.type === 1 ? '满减券' : '折扣券' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="优惠" width="120">
          <template #default="{ row }">
            <span v-if="row.type === 1" style="color: #ff5000; font-weight: bold;">¥{{ row.amount }}</span>
            <span v-else style="color: #ff5000; font-weight: bold;">{{ (row.discount * 10).toFixed(1) }}折</span>
          </template>
        </el-table-column>
        <el-table-column label="使用门槛" width="100">
          <template #default="{ row }">满{{ row.minAmount || 0 }}元</template>
        </el-table-column>
        <el-table-column label="发放/已领/已用" width="140">
          <template #default="{ row }">
            {{ row.totalCount }} / {{ row.takeCount || 0 }} / {{ row.usedCount || 0 }}
          </template>
        </el-table-column>
        <el-table-column label="有效期" min-width="200">
          <template #default="{ row }">
            {{ formatDate(row.startTime) }} ~ {{ formatDate(row.endTime) }}
          </template>
        </el-table-column>
        <el-table-column label="自动领取" width="90">
          <template #default="{ row }">
            <el-tag :type="row.autoReceive === 1 ? 'success' : 'info'" size="small">
              {{ row.autoReceive === 1 ? '是' : '否' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
              {{ row.status === 1 ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="openGrantDialog(row)">发放</el-button>
            <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="createDialogVisible" title="创建优惠券" width="560px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="优惠券名称">
          <el-input v-model="form.name" placeholder="请输入名称" />
        </el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="form.type">
            <el-radio :label="1">满减券</el-radio>
            <el-radio :label="2">折扣券</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.type === 1" label="面额">
          <el-input-number v-model="form.amount" :min="0.01" :precision="2" placeholder="元" />
          <span style="margin-left: 8px; color: #999;">元</span>
        </el-form-item>
        <el-form-item v-if="form.type === 2" label="折扣率">
          <el-input-number v-model="form.discount" :min="0.1" :max="0.99" :step="0.1" :precision="2" />
          <span style="margin-left: 8px; color: #999;">0.8表示8折</span>
        </el-form-item>
        <el-form-item label="使用门槛">
          <el-input-number v-model="form.minAmount" :min="0" :precision="2" />
          <span style="margin-left: 8px; color: #999;">元，0表示无门槛</span>
        </el-form-item>
        <el-form-item label="发放总量">
          <el-input-number v-model="form.totalCount" :min="1" />
          <span style="margin-left: 8px; color: #999;">张</span>
        </el-form-item>
        <el-form-item label="有效期">
          <el-date-picker
            v-model="dateRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%;"
          />
        </el-form-item>
        <el-form-item label="全站自动领取">
          <el-switch v-model="form.autoReceive" :active-value="1" :inactive-value="0" />
          <span style="margin-left: 8px; color: #999;">用户登录后自动领取</span>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :label="1">上架</el-radio>
            <el-radio :label="0">下架</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleCreate" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="grantDialogVisible" title="手动发放优惠券" width="420px">
      <el-form label-width="100px">
        <el-form-item label="优惠券">{{ currentCoupon?.name }}</el-form-item>
        <el-form-item label="用户ID">
          <el-input v-model="grantUserId" placeholder="请输入用户ID" />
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
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'

const api = axios.create({ baseURL: '/api' })

const coupons = ref([])
const createDialogVisible = ref(false)
const grantDialogVisible = ref(false)
const submitting = ref(false)
const granting = ref(false)
const currentCoupon = ref(null)
const grantUserId = ref('')
const dateRange = ref([])

const defaultForm = () => ({
  name: '',
  type: 1,
  amount: 10,
  discount: 0.8,
  minAmount: 0,
  totalCount: 100,
  autoReceive: 0,
  status: 1
})
const form = ref(defaultForm())

const formatDate = (t) => {
  if (!t) return ''
  return new Date(t).toLocaleString('zh-CN', { timeZone: 'Asia/Shanghai' })
}

const loadCoupons = async () => {
  try {
    const res = await api.get('/admin/coupon/list')
    coupons.value = res.data.data || []
  } catch (e) {
    ElMessage.error('加载失败')
  }
}

const openCreateDialog = () => {
  form.value = defaultForm()
  dateRange.value = []
  createDialogVisible.value = true
}

const handleCreate = async () => {
  if (!form.value.name) { ElMessage.warning('请输入名称'); return }
  if (!dateRange.value || dateRange.value.length !== 2) { ElMessage.warning('请选择有效期'); return }
  submitting.value = true
  try {
    const data = {
      ...form.value,
      startTime: dateRange.value[0],
      endTime: dateRange.value[1]
    }
    const res = await api.post('/admin/coupon/create', data)
    if (res.data.code === 200) {
      ElMessage.success('创建成功')
      createDialogVisible.value = false
      await loadCoupons()
    } else {
      ElMessage.error(res.data.msg || '创建失败')
    }
  } catch (e) {
    ElMessage.error('创建失败')
  } finally {
    submitting.value = false
  }
}

const openGrantDialog = (row) => {
  currentCoupon.value = row
  grantUserId.value = ''
  grantDialogVisible.value = true
}

const handleGrant = async () => {
  if (!grantUserId.value) { ElMessage.warning('请输入用户ID'); return }
  granting.value = true
  try {
    const res = await api.post('/admin/coupon/grant', {
      userId: Number(grantUserId.value),
      couponId: currentCoupon.value.id
    })
    if (res.data.code === 200) {
      ElMessage.success('发放成功')
      grantDialogVisible.value = false
      await loadCoupons()
    } else {
      ElMessage.error(res.data.msg || '发放失败')
    }
  } catch (e) {
    ElMessage.error('发放失败')
  } finally {
    granting.value = false
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定删除该优惠券？', '提示', { type: 'warning' })
    await api.delete(`/admin/coupon/delete/${row.id}`)
    ElMessage.success('删除成功')
    await loadCoupons()
  } catch (e) { /* cancel */ }
}

onMounted(loadCoupons)
</script>
