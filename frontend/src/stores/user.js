import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const refreshToken = ref(localStorage.getItem('refreshToken') || '')
  const username = ref('')
  const role = ref(-1)

  const isLoggedIn = computed(() => !!token.value && role.value !== -1)
  const isAdmin = computed(() => role.value === 1)

  // 解码 JWT payload（JWT 用 Base64URL 编码，且需按 UTF-8 还原，否则中文用户名会解码失败）
  function decodePayload(jwt) {
    const base64 = jwt.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    const bytes = Uint8Array.from(atob(base64), c => c.charCodeAt(0))
    return JSON.parse(new TextDecoder('utf-8').decode(bytes))
  }

  // 从 JWT 中解析用户信息
  function parseToken(jwt) {
    try {
      const payload = decodePayload(jwt)
      return { username: payload.username, role: payload.role, exp: payload.exp }
    } catch {
      return null
    }
  }

  function isTokenExpired(jwt) {
    try {
      return decodePayload(jwt).exp * 1000 < Date.now()
    } catch {
      return true
    }
  }

  // 初始化：从 localStorage 恢复登录状态
  function init() {
    if (token.value && !isTokenExpired(token.value)) {
      const info = parseToken(token.value)
      if (info) {
        username.value = info.username
        role.value = info.role
        return true
      }
    }
    // access token 过期但有 refresh token 时，不立即登出，留给拦截器处理
    if (refreshToken.value) {
      const info = parseToken(token.value) // token 可能已过期但仍可解析 payload
      if (info) {
        username.value = info.username
        role.value = info.role
      }
      return true // 返回 true，让 api 拦截器触发 refresh
    }
    logout()
    return false
  }

  function setToken(jwt, newRefreshToken) {
    token.value = jwt
    localStorage.setItem('token', jwt)
    if (newRefreshToken) {
      refreshToken.value = newRefreshToken
      localStorage.setItem('refreshToken', newRefreshToken)
    }
    const info = parseToken(jwt)
    if (info) {
      username.value = info.username
      role.value = info.role
    }
  }

  function logout() {
    token.value = ''
    refreshToken.value = ''
    username.value = ''
    role.value = -1
    localStorage.removeItem('token')
    localStorage.removeItem('refreshToken')
  }

  return { token, refreshToken, username, role, isLoggedIn, isAdmin, init, setToken, logout, isTokenExpired }
})
