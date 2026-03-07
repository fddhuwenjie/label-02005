<template>
  <div class="login-page">
    <div class="login-box card">
      <h2>{{ isRegister ? '注册' : '登录' }}</h2>
      <!-- 用户名 -->
      <div class="form-group">
        <label for="username">用户名</label>
        <input id="username" v-model="form.username" placeholder="请输入用户名（2-20个字符）"
               @blur="validateField('username')" />
        <span v-if="errors.username" class="field-error">{{ errors.username }}</span>
      </div>
      <!-- 密码 -->
      <div class="form-group">
        <label for="password">密码</label>
        <input id="password" v-model="form.password" type="password"
               placeholder="请输入密码（至少6位）" @blur="validateField('password')" />
        <span v-if="errors.password" class="field-error">{{ errors.password }}</span>
      </div>
      <!-- 注册时显示昵称 -->
      <div v-if="isRegister" class="form-group">
        <label for="nickname">昵称</label>
        <input id="nickname" v-model="form.nickname" placeholder="请输入昵称（可选）" />
      </div>
      <!-- 提交按钮 -->
      <button class="btn btn-primary" style="width:100%" @click="handleSubmit" :disabled="loading">
        {{ loading ? '处理中...' : (isRegister ? '注册' : '登录') }}
      </button>
      <!-- 切换登录/注册 -->
      <p class="switch-link">
        {{ isRegister ? '已有账号？' : '没有账号？' }}
        <a href="#" @click.prevent="switchMode">
          {{ isRegister ? '去登录' : '去注册' }}
        </a>
      </p>
    </div>
  </div>
</template>

<script setup>
import { ref, inject } from 'vue'
import { useRouter } from 'vue-router'
import api from '../api'
import toast from '../utils/toast'

const router = useRouter()
const refreshUser = inject('refreshUser')

const isRegister = ref(false)
const loading = ref(false)
const form = ref({ username: '', password: '', nickname: '' })
const errors = ref({ username: '', password: '' })

/**
 * 单字段验证
 * @param {string} field - 字段名
 */
const validateField = (field) => {
  if (field === 'username') {
    const val = form.value.username.trim()
    if (!val) {
      errors.value.username = '用户名不能为空'
    } else if (val.length < 2 || val.length > 20) {
      errors.value.username = '用户名长度为2-20个字符'
    } else {
      errors.value.username = ''
    }
  }
  if (field === 'password') {
    const val = form.value.password
    if (!val) {
      errors.value.password = '密码不能为空'
    } else if (val.length < 6) {
      errors.value.password = '密码长度至少6位'
    } else {
      errors.value.password = ''
    }
  }
}

/** 验证所有字段，返回是否通过 */
const validateAll = () => {
  validateField('username')
  validateField('password')
  return !errors.value.username && !errors.value.password
}

/** 切换登录/注册模式 */
const switchMode = () => {
  isRegister.value = !isRegister.value
  errors.value = { username: '', password: '' }
}

/** 提交登录或注册 */
const handleSubmit = async () => {
  if (!validateAll()) return
  loading.value = true
  try {
    const res = isRegister.value
      ? await api.register(form.value)
      : await api.login(form.value)
    if (res.data.code === 200) {
      if (isRegister.value) {
        toast.success('注册成功，请登录')
        isRegister.value = false
        form.value = { username: '', password: '', nickname: '' }
      } else {
        toast.success('登录成功')
        await refreshUser()
        router.push('/')
      }
    } else {
      toast.error(res.data.msg || '操作失败')
    }
  } catch (e) {
    toast.error('网络错误，请检查网络连接')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page { display: flex; justify-content: center; padding-top: 60px; }
.login-box { width: 420px; padding: 40px; box-shadow: 0 8px 32px rgba(0,0,0,0.08); }
.login-box h2 { text-align: center; margin-bottom: 32px; font-size: 24px; color: #222; }
.field-error { color: #e74c3c; font-size: 12px; margin-top: 6px; display: block; }
.switch-link { text-align: center; margin-top: 20px; font-size: 14px; color: #888; }
</style>
