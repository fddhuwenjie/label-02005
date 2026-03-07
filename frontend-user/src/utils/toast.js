import { createApp, ref, h } from 'vue'

/**
 * 全局 Toast 工具
 * 用法：
 *   import toast from '@/utils/toast'
 *   toast.success('操作成功')
 *   toast.error('操作失败')
 *   toast.info('提示信息')
 *   toast.warning('警告信息')
 */

// Toast 状态
const toasts = ref([])
let toastId = 0

// 创建挂载容器（仅一次）
let container = null
function ensureContainer() {
  if (container) return
  container = document.createElement('div')
  container.id = 'toast-container'
  container.style.cssText = 'position:fixed;top:60px;left:50%;transform:translateX(-50%);z-index:9999;display:flex;flex-direction:column;gap:8px;pointer-events:none;'
  document.body.appendChild(container)
}

function showToast(msg, type = 'info', duration = 2500) {
  ensureContainer()
  const id = ++toastId
  // 创建 toast DOM
  const el = document.createElement('div')
  el.style.cssText = 'display:flex;align-items:center;gap:8px;padding:12px 24px;border-radius:8px;font-size:14px;box-shadow:0 4px 16px rgba(0,0,0,0.12);background:#fff;color:#333;opacity:0;transform:translateY(-20px);transition:all 0.3s ease;'
  const icons = { success: '✅', error: '❌', info: 'ℹ️', warning: '⚠️' }
  const colors = { success: '#27ae60', error: '#e74c3c', info: '#3498db', warning: '#f39c12' }
  el.style.borderLeft = `4px solid ${colors[type] || colors.info}`
  el.innerHTML = `<span style="font-size:18px">${icons[type] || icons.info}</span><span>${msg}</span>`
  container.appendChild(el)
  // 触发动画
  requestAnimationFrame(() => {
    el.style.opacity = '1'
    el.style.transform = 'translateY(0)'
  })
  // 自动移除
  setTimeout(() => {
    el.style.opacity = '0'
    el.style.transform = 'translateY(-20px)'
    setTimeout(() => el.remove(), 300)
  }, duration)
}

export default {
  success: (msg, duration) => showToast(msg, 'success', duration),
  error: (msg, duration) => showToast(msg, 'error', duration),
  info: (msg, duration) => showToast(msg, 'info', duration),
  warning: (msg, duration) => showToast(msg, 'warning', duration)
}
