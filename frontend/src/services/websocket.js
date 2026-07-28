import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client/dist/sockjs'
import { useUserStore } from '../stores/user'

let stompClient = null
const listeners = new Map()

/**
 * 连接 WebSocket
 */
export function connectWebSocket() {
  const userStore = useUserStore()
  if (!userStore.isLoggedIn || stompClient?.connected) return

  stompClient = new Client({
    webSocketFactory: () => new SockJS('/ws'),
    reconnectDelay: 5000,
    onConnect: () => {
      console.log('WebSocket 已连接')

      // 管理员订阅 /topic/admin/notifications
      if (userStore.role === 1) {
        stompClient.subscribe('/topic/admin/notifications', (message) => {
          const data = JSON.parse(message.body)
          emit('admin', data)
        })
      }

      // 所有用户订阅个人通知（公告等系统通知也由后端逐个推送到此频道）
      stompClient.subscribe(`/topic/user/${userStore.username}/notifications`, (message) => {
        const data = JSON.parse(message.body)
        emit('user', data)
      })
    },
    onDisconnect: () => {
      console.log('WebSocket 已断开')
    },
    onStompError: (frame) => {
      console.error('WebSocket STOMP 错误:', frame)
    }
  })

  stompClient.activate()
}

/**
 * 断开 WebSocket
 */
export function disconnectWebSocket() {
  if (stompClient) {
    stompClient.deactivate()
    stompClient = null
  }
  listeners.clear()
}

/**
 * 监听通知（按类型：'admin' 或 'user'）
 */
export function onNotification(type, callback) {
  if (!listeners.has(type)) {
    listeners.set(type, new Set())
  }
  listeners.get(type).add(callback)

  // 返回取消订阅的函数
  return () => {
    listeners.get(type)?.delete(callback)
  }
}

/**
 * 触发通知回调
 */
function emit(type, data) {
  listeners.get(type)?.forEach(cb => cb(data))
  listeners.get('all')?.forEach(cb => cb(data))
}
