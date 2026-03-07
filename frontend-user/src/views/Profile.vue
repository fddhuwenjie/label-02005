<template>
  <div class="profile-page">
    <div class="profile-box card">
      <h2>个人信息</h2>
      <div class="form-group">
        <label>用户名</label>
        <input :value="form.username" disabled class="disabled-input" />
      </div>
      <div class="form-group">
        <label>昵称</label>
        <input v-model="form.nickname" placeholder="请输入昵称" />
      </div>
      <div class="form-group">
        <label>头像链接</label>
        <input v-model="form.avatar" placeholder="请输入头像图片URL" />
      </div>
      <div v-if="form.avatar" class="avatar-preview">
        <img :src="form.avatar" alt="头像预览" @error="e => e.target.style.display='none'" />
      </div>
      <button class="btn btn-primary" style="width:100%" @click="handleSave" :disabled="saving">
        {{ saving ? '保存中...' : '保存修改' }}
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, inject } from 'vue'
import api from '../api'
import toast from '../utils/toast'

const refreshUser = inject('refreshUser')
const saving = ref(false)
const form = ref({ username: '', nickname: '', avatar: '' })

onMounted(async () => {
  try {
    const res = await api.getUserInfo()
    if (res.data.code === 200) {
      const u = res.data.data
      form.value = { username: u.username, nickname: u.nickname || '', avatar: u.avatar || '' }
    }
  } catch (e) { /* 拦截器会处理 401 */ }
})

const handleSave = async () => {
  if (!form.value.nickname.trim()) {
    toast.warning('昵称不能为空')
    return
  }
  saving.value = true
  try {
    const res = await api.updateProfile({
      nickname: form.value.nickname.trim(),
      avatar: form.value.avatar.trim()
    })
    if (res.data.code === 200) {
      toast.success('修改成功')
      await refreshUser()
    } else {
      toast.error(res.data.msg || '修改失败')
    }
  } catch (e) {
    toast.error('保存失败，请重试')
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.profile-page { display: flex; justify-content: center; padding-top: 40px; }
.profile-box { width: 460px; padding: 40px; box-shadow: 0 8px 32px rgba(0,0,0,0.08); }
.profile-box h2 { text-align: center; margin-bottom: 32px; font-size: 22px; color: #222; }
.disabled-input { background: #f5f5f5; color: #999; cursor: not-allowed; }
.avatar-preview { text-align: center; margin-bottom: 20px; }
.avatar-preview img { width: 80px; height: 80px; border-radius: 50%; object-fit: cover; border: 2px solid #f0f0f0; }
</style>
