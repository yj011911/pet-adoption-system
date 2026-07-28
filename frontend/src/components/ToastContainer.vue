<template>
  <div class="toast-container">
    <div
      v-for="toast in toasts"
      :key="toast.id"
      :class="['toast', `toast-${toast.type}`, toast.exiting ? 'toast-exit' : '']"
    >
      <span class="toast-icon">{{ icons[toast.type] || icons.info }}</span>
      <span class="toast-message">{{ toast.message }}</span>
      <button class="toast-close" @click="dismiss(toast)">✕</button>
      <div class="toast-progress" :style="{ animationDuration: toast.duration + 'ms' }"></div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'

const toasts = ref([])
const icons = { success: '✅', error: '❌', warning: '⚠️', info: 'ℹ️' }
let nextId = 0

function add(message, type = 'info', duration = 3500) {
  const toast = { id: nextId++, message, type, duration, exiting: false }
  toasts.value.push(toast)
  setTimeout(() => dismiss(toast), duration)
}

function dismiss(toast) {
  if (toast.exiting) return
  toast.exiting = true
  setTimeout(() => {
    toasts.value = toasts.value.filter(t => t.id !== toast.id)
  }, 300)
}

defineExpose({ add })
</script>
