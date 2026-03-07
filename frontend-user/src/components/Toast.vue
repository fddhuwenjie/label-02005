<template>
  <!-- 自定义 Toast 提示组件，替代原生 alert -->
  <Teleport to="body">
    <Transition name="toast-fade">
      <div v-if="visible" class="toast-overlay">
        <div :class="['toast-box', `toast-${type}`]">
          <span class="toast-icon">{{ iconMap[type] }}</span>
          <span class="toast-msg">{{ message }}</span>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup>
import { ref } from 'vue'

const visible = ref(false)
const message = ref('')
const type = ref('info') // success | error | info | warning

const iconMap = {
  success: '✅',
  error: '❌',
  info: 'ℹ️',
  warning: '⚠️'
}

/**
 * 显示 Toast 提示
 * @param {string} msg - 提示文字
 * @param {string} t - 类型：success/error/info/warning
 * @param {number} duration - 显示时长（毫秒）
 */
const show = (msg, t = 'info', duration = 2500) => {
  message.value = msg
  type.value = t
  visible.value = true
  setTimeout(() => { visible.value = false }, duration)
}

// 暴露方法给父组件调用
defineExpose({ show })
</script>

<style scoped>
.toast-overlay {
  position: fixed; top: 60px; left: 50%; transform: translateX(-50%);
  z-index: 9999; pointer-events: none;
}
.toast-box {
  display: flex; align-items: center; gap: 8px;
  padding: 12px 24px; border-radius: 8px;
  font-size: 14px; box-shadow: 0 4px 16px rgba(0,0,0,0.12);
  background: #fff; color: #333;
}
.toast-success { border-left: 4px solid #27ae60; }
.toast-error { border-left: 4px solid #e74c3c; }
.toast-info { border-left: 4px solid #3498db; }
.toast-warning { border-left: 4px solid #f39c12; }
.toast-icon { font-size: 18px; }

/* 过渡动画 */
.toast-fade-enter-active, .toast-fade-leave-active {
  transition: all 0.3s ease;
}
.toast-fade-enter-from, .toast-fade-leave-to {
  opacity: 0; transform: translateX(-50%) translateY(-20px);
}
</style>
