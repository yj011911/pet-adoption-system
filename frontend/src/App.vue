<template>
  <div id="root" :data-theme="theme">
    <div id="global-loading-bar" :class="{ active: loadingBarVisible }"></div>
    <ToastContainer ref="toastRef" />
    <ConfirmDialog ref="confirmRef" />
    <router-view v-slot="{ Component }">
      <transition name="page-fade" mode="out-in">
        <component :is="Component" />
      </transition>
    </router-view>
    <!-- 深色模式切换按钮 -->
    <button class="theme-toggle-btn" @click="toggleTheme" :title="theme === 'dark' ? '切换到浅色模式' : '切换到深色模式'">
      {{ theme === 'dark' ? '☀️' : '🌙' }}
    </button>
  </div>
</template>

<script setup>
import { provide, ref, onMounted } from 'vue'
import ToastContainer from './components/ToastContainer.vue'
import ConfirmDialog from './components/ConfirmDialog.vue'

const toastRef = ref(null)
const confirmRef = ref(null)

// 全局提供 showToast 和 showConfirm
provide('showToast', (msg, type = 'info', duration = 3500) => {
  toastRef.value?.add(msg, type, duration)
})

provide('showConfirm', (msg, icon = '⚠️') => {
  return confirmRef.value?.show(msg, icon)
})

// 带文本输入框的确认弹窗，返回 { confirmed, text }
provide('showPrompt', (msg, icon = '✉️', placeholder = '') => {
  return confirmRef.value?.prompt(msg, icon, placeholder)
})

// 挂载到 window 上，供 axios 拦截器使用
window.__showToast = (msg, type = 'info', duration = 3500) => {
  toastRef.value?.add(msg, type, duration)
}

// ==================== 深色模式 ====================
const theme = ref('light')

function applyTheme(t) {
  theme.value = t
  document.body.dataset.theme = t
  localStorage.setItem('theme', t)
}

function toggleTheme() {
  applyTheme(theme.value === 'dark' ? 'light' : 'dark')
}

function initTheme() {
  const saved = localStorage.getItem('theme')
  if (saved === 'dark' || saved === 'light') {
    applyTheme(saved)
    return
  }
  // 首次访问，检查系统偏好
  if (window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches) {
    applyTheme('dark')
  }
}

// ==================== 全局加载进度条 ====================
const loadingBarVisible = ref(false)
let pendingRequests = 0

window.__startLoading = () => {
  pendingRequests++
  if (pendingRequests === 1) {
    loadingBarVisible.value = true
    const bar = document.getElementById('global-loading-bar')
    if (bar) {
      bar.style.width = '30%'
    }
  }
}

window.__progressLoading = () => {
  const bar = document.getElementById('global-loading-bar')
  if (bar && loadingBarVisible.value) {
    const currentWidth = parseFloat(bar.style.width) || 30
    const nextWidth = Math.min(currentWidth + (90 - currentWidth) * 0.3, 90)
    bar.style.width = nextWidth + '%'
  }
}

window.__stopLoading = () => {
  pendingRequests = Math.max(0, pendingRequests - 1)
  if (pendingRequests === 0) {
    const bar = document.getElementById('global-loading-bar')
    if (bar) {
      bar.style.width = '100%'
      setTimeout(() => {
        loadingBarVisible.value = false
        bar.style.width = '0'
      }, 300)
    }
  }
}

onMounted(() => {
  initTheme()
})
</script>

<style scoped>
.theme-toggle-btn {
  position: fixed;
  bottom: 24px;
  right: 24px;
  width: 48px;
  height: 48px;
  border-radius: 50%;
  border: 1px solid var(--border, #E8ECF1);
  background: var(--card-bg, #fff);
  font-size: 22px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: var(--shadow, 0 4px 24px rgba(0,0,0,0.08));
  transition: transform 0.2s ease, box-shadow 0.2s ease;
  z-index: 9997;
  line-height: 1;
  padding: 0;
}
.theme-toggle-btn:hover {
  transform: scale(1.1);
  box-shadow: 0 6px 28px rgba(0,0,0,0.15);
}
.theme-toggle-btn:active {
  transform: scale(0.95);
}
</style>
