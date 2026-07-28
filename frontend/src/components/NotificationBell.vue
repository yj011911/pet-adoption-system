<template>
  <div class="notification-bell" ref="bellRef">
    <button class="bell-btn" @click="toggleDropdown">
      <span class="bell-icon">🔔</span>
      <span v-if="unreadCount > 0" class="badge">{{ unreadCount > 99 ? '99+' : unreadCount }}</span>
    </button>

    <div v-if="showDropdown" class="dropdown" @click.stop>
      <div class="dropdown-header">
        <span class="dropdown-title">通知</span>
        <button v-if="notifications.length > 0" class="clear-btn" @click="clearAll">全部已读</button>
      </div>
      <div class="dropdown-body">
        <div v-if="notifications.length === 0" class="empty-notif">暂无通知</div>
        <div
          v-for="(n, idx) in notifications"
          :key="idx"
          :class="['notif-item', n.read ? '' : 'unread']"
          @click="markRead(n)"
        >
          <div class="notif-icon">{{ notifIcon(n) }}</div>
          <div class="notif-content">
            <div class="notif-title">{{ n.title }}</div>
            <div class="notif-msg">{{ n.message }}</div>
            <div class="notif-time">{{ formatTime(n.time) }}</div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { onNotification } from '../services/websocket'
import { notificationApi } from '../api'

const props = defineProps({
  type: { type: String, default: 'admin' }  // 'admin' 或 'user'
})

const emit = defineEmits(['navigate'])

const showDropdown = ref(false)
const notifications = ref([])
const bellRef = ref(null)
let unsub = null

const unreadCount = computed(() => notifications.value.filter(n => !n.read).length)

function toggleDropdown() {
  showDropdown.value = !showDropdown.value
}

// 加载历史通知（落库持久化，离线/刷新不丢）
async function loadHistory() {
  try {
    const res = await notificationApi.my()
    if (res.data.code === 200) {
      notifications.value = (res.data.data || []).map(row => ({
        id: row.id,
        type: row.type,
        title: row.title,
        message: row.message,
        refId: row.refId,
        time: row.createTime,
        read: row.isRead === 1
      }))
    }
  } catch {
    // 加载失败静默，不影响实时推送
  }
}

function markRead(n) {
  if (!n.read) {
    n.read = true
    if (n.id) notificationApi.markRead(n.id).catch(() => {})
  }
  showDropdown.value = false
  // 交给父组件跳转定位（帖子/宠物/领养/公告）
  emit('navigate', n)
}

function notifIcon(n) {
  if (n.type === 'NEW_ADOPTION') return '📋'
  if (n.type === 'ADOPTION_REVIEW') return String(n.title || '').includes('通过') ? '✅' : '❌'
  if (n.type === 'NEW_APPOINTMENT') return '📅'
  if (n.type === 'APPOINTMENT_REVIEW') return String(n.title || '').includes('确认') ? '✅' : '❌'
  if (n.type === 'POST_COMMENT') return '💬'
  if (n.type === 'POST_MENTION') return '📢'
  if (n.type === 'CHECKUP_DUE') return '🩺'
  if (n.type === 'PET_COMMENT') return '💬'
  if (n.type === 'ANNOUNCEMENT') return '📣'
  if (n.type === 'FAVORITE_UPDATE') return '⭐'
  return '🔔'
}

function clearAll() {
  notifications.value.forEach(n => n.read = true)
  notificationApi.readAll().catch(() => {})
}

function formatTime(t) {
  if (!t) return ''
  return String(t).replace('T', ' ').substring(0, 16)
}

// 点击外部关闭
function handleClickOutside(e) {
  if (bellRef.value && !bellRef.value.contains(e.target)) {
    showDropdown.value = false
  }
}

onMounted(() => {
  loadHistory()
  unsub = onNotification(props.type, (data) => {
    notifications.value.unshift({ ...data, read: false })
    if (notifications.value.length > 50) {
      notifications.value = notifications.value.slice(0, 50)
    }
  })
  document.addEventListener('click', handleClickOutside)
})

onUnmounted(() => {
  if (unsub) unsub()
  document.removeEventListener('click', handleClickOutside)
})
</script>

<style scoped>
.notification-bell {
  position: relative;
  display: inline-block;
}

.bell-btn {
  position: relative;
  background: none;
  border: none;
  cursor: pointer;
  padding: 6px;
  font-size: 20px;
  transition: transform 0.2s;
}

.bell-btn:hover { transform: scale(1.1); }

.badge {
  position: absolute;
  top: 0;
  right: 0;
  background: #e74c3c;
  color: white;
  font-size: 10px;
  font-weight: 700;
  min-width: 18px;
  height: 18px;
  border-radius: 9px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 4px;
}

.dropdown {
  position: absolute;
  top: 100%;
  right: 0;
  width: 320px;
  max-height: 400px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 8px 32px rgba(0,0,0,0.15);
  z-index: 1000;
  overflow: hidden;
  animation: dropIn 0.2s ease;
}

@keyframes dropIn {
  from { opacity: 0; transform: translateY(-8px); }
  to { opacity: 1; transform: translateY(0); }
}

.dropdown-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 16px;
  border-bottom: 1px solid #f0ebe5;
}

.dropdown-title {
  font-size: 15px;
  font-weight: 700;
  color: #333;
}

.clear-btn {
  background: none;
  border: none;
  color: #e07856;
  font-size: 12px;
  cursor: pointer;
}

.dropdown-body {
  max-height: 340px;
  overflow-y: auto;
}

.empty-notif {
  text-align: center;
  padding: 32px;
  color: #ccc;
  font-size: 13px;
}

.notif-item {
  display: flex;
  gap: 10px;
  padding: 12px 16px;
  cursor: pointer;
  border-bottom: 1px solid #f8f5f2;
  transition: background 0.15s;
}

.notif-item:hover { background: #faf7f2; }
.notif-item.unread { background: #fff8f5; }

.notif-icon { font-size: 18px; flex-shrink: 0; margin-top: 2px; }

.notif-content { flex: 1; min-width: 0; }

.notif-title {
  font-size: 13px;
  font-weight: 600;
  color: #333;
  margin-bottom: 2px;
}

.notif-msg {
  font-size: 12px;
  color: #888;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notif-time {
  font-size: 11px;
  color: #bbb;
  margin-top: 4px;
}
</style>
