import { createApp } from 'vue'
import { createPinia } from 'pinia'
import router from './router'
import App from './App.vue'
import './assets/global.css'
import { useUserStore } from './stores/user'
import { connectWebSocket } from './services/websocket'

const app = createApp(App)
const pinia = createPinia()
app.use(pinia)

// 从 localStorage 恢复登录状态
const userStore = useUserStore()
userStore.init()

// 如果已登录，自动连接 WebSocket
if (userStore.isLoggedIn) {
  connectWebSocket()
}

app.use(router)
app.mount('#app')
