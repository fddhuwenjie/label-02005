<template>
  <div class="coupon-manage">
    <div class="page-header">
      <h2>优惠券管理</h2>
      <el-button type="primary" @click="openCreate">创建优惠券</el-button>
    </div>

    <el-table v-loading="loading" :data="list" border stripe style="width:100%">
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
        <template #default="{ row }">{{ row.issuedCount }}/{{ row.totalCount }}</template>
      </el-table-column>
      <el-table-column label="有效期" min-width="180">
        <template #default="{ row }">
          {{ formatTime(row.startTime) }} ~ {{ formatTime(row.endTime) }}
        </template>
      </el-table-column>
      <el-table-column label="状态" width="80">
        <template #default="{ row }">
          <el-switch
            :model-value="row.status === 1"
            @change="() => toggleStatus(row)"
            active-text="启用"
            inactive-text="禁用" />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button
            v-if="row.distributeType === 1"
            size="small"
            type="primary"
            @click="openDistribute(row)">
            发放
          </el-button>
          <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 创建/编辑弹窗 -->
    <el-dialog
      v-model="formVisible"
      :title="editing ? '编辑优惠券' : '创建优惠券'"
      width="600px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="110px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="如：新人满100减20券" />
        </el-form-item>
        <el-form-item label="类型" prop="type">
          <el-radio-group v-model="form.type">
            <el-radio :value="1">满减券</el-radio>
            <el-radio :value="2">折扣券</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="form.type === 1 ? '面额(元)' : '折扣值'" prop="value">
          <el-input-number v-model="form.value" :min="0.1" :step="form.type === 1 ? 1 : 0.1" />
          <span class="form-tip" v-if="form.type === 2">如 9 表示 9 折，需小于 10</span>
        </el-form-item>
        <el-form-item label="使用门槛(元)">
          <el-input-number v-model="form.minAmount" :min="0" :step="10" />
          <span class="form-tip">0 表示无门槛</span>
        </el-form-item>
        <el-form-item label="发放总量" prop="totalCount">
          <el-input-number v-model="form.totalCount" :min="1" :step="100" />
        </el-form-item>
        <el-form-item label="每人限领">
          <el-input-number v-model="form.receiveLimit" :min="1" :max="10" />
        </el-form-item>
        <el-form-item label="发放方式" prop="distributeType">
          <el-radio-group v-model="form.distributeType">
            <el-radio :value="1">手动发放</el-radio>
            <el-radio :value="2">全站自动领取</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="有效期" prop="dateRange">
          <el-date-picker
            v-model="form.dateRange"
            type="datetimerange"
            value-format="YYYY-MM-DDTHH:mm:ss"
            range-separator="至"
            start-placeholder="生效时间"
            end-placeholder="失效时间" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">确定</el-button>
      </template>
    </el-dialog>

    <!-- 手动发放弹窗 -->
    <el-dialog v-model="distributeVisible" title="手动发放优惠券" width="500px">
      <p style="margin-bottom:12px;color:#666;">
        优惠券：<strong>{{ distributeTarget?.name }}</strong>
      </p>
      <el-form>
        <el-form-item label="目标用户ID">
          <el-input
            v-model="distributeUserIds"
            type="textarea"
            :rows="6"
            placeholder="每行一个用户ID，例如：&#10;1&#10;2&#10;3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="distributeVisible = false">取消</el-button>
        <el-button type="primary" :loading="distributing" @click="handleDistribute">发放</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'

const list = ref([])
const loading = ref(false)
const saving = ref(false)
const distributing = ref(false)
const formVisible = ref(false)
const distributeVisible = ref(false)
const editing = ref(null)
const distributeTarget = ref(null)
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

const form = ref(defaultForm())

const rules = {
  name: [{ required: true, message: '请输入优惠券名称', trigger: 'blur' }],
  type: [{ required: true, message: '请选择类型', trigger: 'change' }],
  value: [{ required: true, message: '请输入面额/折扣率', trigger: 'blur' }],
  totalCount: [{ required: true, message: '请输入发放总量', trigger: 'blur' }],
  distributeType: [{ required: true, message: '请选择发放方式', trigger: 'change' }],
  dateRange: [{ required: true, message: '请选择有效期', trigger: 'change' }]
}

const formatTime = (t) => t ? new Date(t).toLocaleString('zh-CN', { timeZone: 'Asia/Shanghai' }) : ''

const loadList = async () => {
  loading.value = true
  try {
    const res = await api.getCouponList()
    list.value = res.data.code === 200 ? (res.data.data || []) : []
  } catch {
    ElMessage.error('加载优惠券列表失败')
  } finally {
    loading.value = false
  }
}

const openCreate = () => {
  editing.value = null
  form.value = defaultForm()
  formVisible.value = true
}

const openEdit = (row) => {
  editing.value = row
  form.value = {
    name: row.name,
    type: row.type,
    value: Number(row.value),
    minAmount: Number(row.minAmount),
    totalCount: row.totalCount,
    receiveLimit: row.receiveLimit,
    distributeType: row.distributeType,
    dateRange: [row.startTime, row.endTime]
  }
  formVisible.value = true
}

const handleSave = async () => {
  if (!form.value.dateRange || form.value.dateRange.length !== 2) {
    ElMessage.warning('请选择有效期')
    return
  }
  saving.value = true
  try {
    const payload = {
      name: form.value.name,
      type: form.value.type,
      value: form.value.value,
      minAmount: form.value.minAmount,
      totalCount: form.value.totalCount,
      receiveLimit: form.value.receiveLimit,
      distributeType: form.value.distributeType,
      startTime: form.value.dateRange[0],
      endTime: form.value.dateRange[1]
    }
    let res
    if (editing.value) {
      payload.id = editing.value.id
      res = await api.updateCoupon(payload)
    } else {
      res = await api.createCoupon(payload)
    }
    if (res.data.code === 200) {
      ElMessage.success(editing.value ? '更新成功' : '创建成功')
      formVisible.value = false
      await loadList()
    } else {
      ElMessage.error(res.data.msg || '操作失败')
    }
  } catch {
    ElMessage.error('操作失败')
  } finally {
    saving.value = false
  }
}

const toggleStatus = async (row) => {
  try {
    const res = await api.toggleCouponStatus(row.id)
    if (res.data.code === 200) {
      ElMessage.success('状态已更新')
      await loadList()
    } else {
      ElMessage.error(res.data.msg || '操作失败')
    }
  } catch {
    ElMessage.error('操作失败')
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除优惠券「${row.name}」吗？`, '提示', { type: 'warning' })
    const res = await api.deleteCoupon(row.id)
    if (res.data.code === 200) {
      ElMessage.success('删除成功')
      await loadList()
    } else {
      ElMessage.error(res.data.msg || '删除失败')
    }
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

const openDistribute = (row) => {
  distributeTarget.value = row
  distributeUserIds.value = ''
  distributeVisible.value = true
}

const handleDistribute = async () => {
  const ids = distributeUserIds.value
    .split('\n')
    .map(s => s.trim())
    .filter(Boolean)
    .map(Number)
    .filter(n => !isNaN(n) && n > 0)
  if (ids.length === 0) {
    ElMessage.warning('请输入有效的用户ID')
    return
  }
  distributing.value = true
  try {
    const res = await api.distributeCoupon({
      couponId: distributeTarget.value.id,
      userIds: ids
    })
    if (res.data.code === 200) {
      const d = res.data.data
      ElMessage.success(`发放完成：成功 ${d.success}/${d.total}`)
      distributeVisible.value = false
      await loadList()
    } else {
      ElMessage.error(res.data.msg || '发放失败')
    }
  } catch {
    ElMessage.error('发放失败')
  } finally {
    distributing.value = false
  }
}

onMounted(loadList)
</script>

<style scoped>
.coupon-manage { padding: 0; }
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}
.page-header h2 { font-size: 20px; color: #333; margin: 0; }
.form-tip { margin-left: 8px; color: #999; font-size: 12px; }
</style>
