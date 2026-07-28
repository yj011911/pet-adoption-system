<template>
  <div class="login-page">
    <!-- ========== 左侧装饰面板 ========== -->
    <div class="decor-panel">
      <div class="decor-gradient"></div>
      <!-- 浮动装饰元素 -->
      <div class="floating-el f1">
        <svg viewBox="0 0 80 80" fill="none"><circle cx="40" cy="28" r="10" fill="rgba(255,255,255,0.15)"/><circle cx="24" cy="48" r="7" fill="rgba(255,255,255,0.12)"/><circle cx="56" cy="48" r="7" fill="rgba(255,255,255,0.12)"/><circle cx="32" cy="62" r="6" fill="rgba(255,255,255,0.10)"/><circle cx="48" cy="62" r="6" fill="rgba(255,255,255,0.10)"/></svg>
      </div>
      <div class="floating-el f2">
        <svg viewBox="0 0 60 60" fill="none"><path d="M30 10 C35 10, 45 18, 45 28 C45 42, 30 50, 30 50 C30 50, 15 42, 15 28 C15 18, 25 10, 30 10Z" fill="rgba(255,255,255,0.12)"/></svg>
      </div>
      <div class="floating-el f3">
        <svg viewBox="0 0 80 80" fill="none"><circle cx="40" cy="28" r="10" fill="rgba(255,255,255,0.13)"/><circle cx="24" cy="48" r="7" fill="rgba(255,255,255,0.10)"/><circle cx="56" cy="48" r="7" fill="rgba(255,255,255,0.10)"/><circle cx="32" cy="62" r="6" fill="rgba(255,255,255,0.08)"/><circle cx="48" cy="62" r="6" fill="rgba(255,255,255,0.08)"/></svg>
      </div>
      <div class="floating-el f4">
        <svg viewBox="0 0 60 60" fill="none"><path d="M30 10 C35 10, 45 18, 45 28 C45 42, 30 50, 30 50 C30 50, 15 42, 15 28 C15 18, 25 10, 30 10Z" fill="rgba(255,255,255,0.10)"/></svg>
      </div>
      <div class="floating-el f5">
        <svg viewBox="0 0 50 50" fill="none"><circle cx="25" cy="18" r="6" fill="rgba(255,255,255,0.11)"/><circle cx="15" cy="32" r="4.5" fill="rgba(255,255,255,0.09)"/><circle cx="35" cy="32" r="4.5" fill="rgba(255,255,255,0.09)"/><circle cx="20" cy="42" r="4" fill="rgba(255,255,255,0.07)"/><circle cx="30" cy="42" r="4" fill="rgba(255,255,255,0.07)"/></svg>
      </div>
      <!-- 品牌文字 -->
      <div class="decor-brand">
        <div class="brand-paw-icon">
          <svg viewBox="0 0 80 80" fill="none"><circle cx="40" cy="28" r="11" fill="rgba(255,255,255,0.9)"/><circle cx="22" cy="46" r="8" fill="rgba(255,255,255,0.85)"/><circle cx="58" cy="46" r="8" fill="rgba(255,255,255,0.85)"/><circle cx="31" cy="62" r="7" fill="rgba(255,255,255,0.8)"/><circle cx="49" cy="62" r="7" fill="rgba(255,255,255,0.8)"/></svg>
        </div>
        <h1 class="brand-title">宠物管理系统</h1>
        <p class="brand-subtitle">Pet Adoption & Management Platform</p>
        <div class="brand-divider"></div>
        <p class="brand-desc">为每一只毛孩子找到温暖的家</p>
      </div>
      <!-- 底部装饰圆点 -->
      <div class="decor-dots">
        <span></span><span></span><span></span>
      </div>
    </div>

    <!-- ========== 右侧表单面板 ========== -->
    <div class="form-panel">
      <div class="login-card">
        <div class="login-header">
          <h2>欢迎回来</h2>
          <p>请登录您的账号以继续</p>
        </div>

        <form @submit.prevent="handleLogin" class="login-form">
          <div class="form-group">
            <label>用户名</label>
            <div class="input-wrapper">
              <svg class="input-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>
              <input
                v-model="username"
                type="text"
                placeholder="请输入用户名"
                autocomplete="username"
              />
            </div>
          </div>

          <div class="form-group">
            <label>密码</label>
            <div class="input-wrapper">
              <svg class="input-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="11" width="18" height="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg>
              <input
                v-model="password"
                type="password"
                placeholder="请输入密码"
                autocomplete="current-password"
              />
            </div>
          </div>

          <button type="submit" class="login-btn" :disabled="loading">
            <span v-if="loading" class="spinner"></span>
            <span>{{ loading ? '登录中...' : '登 录' }}</span>
          </button>
        </form>

        <div class="login-footer">
          <span>还没有账号？</span>
          <a href="#" @click.prevent="showRegister = true">立即注册</a>
          <span class="footer-sep">|</span>
          <a href="#" @click.prevent="showForgotPassword = true">忘记密码？</a>
        </div>
      </div>
    </div>

    <!-- 忘记密码弹窗 -->
    <div :class="['modal-overlay', showForgotPassword ? 'active' : '']" @click.self="showForgotPassword = false">
      <div class="modal-content register-modal">
        <h3>🔑 重置密码</h3>
        <div class="form-group">
          <label>手机号</label>
          <div class="phone-row">
            <input v-model="fpPhone" type="text" placeholder="请输入注册时绑定的手机号" maxlength="11" />
            <button
              type="button"
              class="btn-sms"
              :disabled="fpSmsCooldown > 0 || !fpPhone || fpPhone.length < 11"
              @click="sendFpSmsCode"
            >
              {{ fpSmsCooldown > 0 ? fpSmsCooldown + 's' : '获取验证码' }}
            </button>
          </div>
        </div>
        <div class="form-group" v-if="fpPhone && fpPhone.length >= 11">
          <label>短信验证码</label>
          <div class="phone-row">
            <input v-model="fpSmsCode" type="text" placeholder="请输入6位验证码" maxlength="6" />
            <button type="button" class="btn-sms" :disabled="!fpSmsCode" @click="verifyFpSmsCode">
              验证
            </button>
          </div>
          <span v-if="fpSmsVerified" style="color:#27ae60;font-size:12px;">✓ 验证通过</span>
        </div>
        <div class="form-group" v-if="fpSmsVerified">
          <label>新密码</label>
          <input v-model="fpNewPassword" type="password" placeholder="至少8位，含大小写字母和数字" />
          <div v-if="fpNewPassword" class="pwd-strength">
            <div class="pwd-strength-bar">
              <div class="pwd-strength-fill" :class="fpPwdStrengthClass"></div>
            </div>
            <span class="pwd-strength-text" :class="fpPwdStrengthClass">{{ fpPwdStrengthText }}</span>
          </div>
          <div class="pwd-requirements">
            <span :class="{ met: fpNewPassword.length >= 8 }">✓ 至少8位</span>
            <span :class="{ met: /[A-Z]/.test(fpNewPassword) }">✓ 大写字母</span>
            <span :class="{ met: /[a-z]/.test(fpNewPassword) }">✓ 小写字母</span>
            <span :class="{ met: /\d/.test(fpNewPassword) }">✓ 数字</span>
          </div>
        </div>
        <div class="modal-buttons">
          <button class="btn btn-outline" @click="showForgotPassword = false; resetFpForm()">取消</button>
          <button class="btn btn-primary" :disabled="!fpSmsVerified || !fpNewPassword" @click="handleResetPassword">
            重置密码
          </button>
        </div>
      </div>
    </div>

    <!-- 注册弹窗 -->
    <div :class="['modal-overlay', showRegister ? 'active' : '']" @click.self="showRegister = false">
      <div class="modal-content register-modal">
        <h3>📝 注册新账号</h3>
        <div class="form-group">
          <label>用户名</label>
          <input v-model="regUsername" type="text" placeholder="请输入用户名" maxlength="20" />
        </div>
        <div class="form-group">
          <label>邮箱 *</label>
          <input v-model="regEmail" type="email" placeholder="请输入邮箱地址" />
        </div>
        <div class="form-group">
          <label>手机号</label>
          <div class="phone-row">
            <input v-model="regPhone" type="text" placeholder="请输入手机号（选填）" maxlength="11" />
            <button
              type="button"
              class="btn-sms"
              :disabled="smsCooldown > 0 || !regPhone || regPhone.length < 11"
              @click="sendSmsCode"
            >
              {{ smsCooldown > 0 ? smsCooldown + 's' : '获取验证码' }}
            </button>
          </div>
        </div>
        <div class="form-group" v-if="regPhone && regPhone.length >= 11">
          <label>短信验证码</label>
          <div class="phone-row">
            <input v-model="smsCode" type="text" placeholder="请输入6位验证码" maxlength="6" />
            <button type="button" class="btn-sms" :disabled="!smsCode" @click="verifySmsCode">
              验证
            </button>
          </div>
          <span v-if="smsVerified" style="color:#27ae60;font-size:12px;">✓ 验证通过</span>
        </div>
        <div class="form-group">
          <label>密码</label>
          <input v-model="regPassword" type="password" placeholder="至少8位，含大小写字母和数字" />
          <!-- 密码强度指示器 -->
          <div v-if="regPassword" class="pwd-strength">
            <div class="pwd-strength-bar">
              <div class="pwd-strength-fill" :class="pwdStrengthClass"></div>
            </div>
            <span class="pwd-strength-text" :class="pwdStrengthClass">{{ pwdStrengthText }}</span>
          </div>
          <div class="pwd-requirements">
            <span :class="{ met: regPassword.length >= 8 }">✓ 至少8位</span>
            <span :class="{ met: /[A-Z]/.test(regPassword) }">✓ 大写字母</span>
            <span :class="{ met: /[a-z]/.test(regPassword) }">✓ 小写字母</span>
            <span :class="{ met: /\d/.test(regPassword) }">✓ 数字</span>
          </div>
        </div>
        <div class="modal-buttons">
          <button class="btn btn-outline" @click="showRegister = false">取消</button>
          <button class="btn btn-primary" @click="handleRegister">注册</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, inject } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../stores/user'
import { authApi, smsApi } from '../api'
import { connectWebSocket } from '../services/websocket'

const router = useRouter()
const userStore = useUserStore()
const showToast = inject('showToast')

const username = ref('')
const password = ref('')
const loading = ref(false)

const showRegister = ref(false)
const regUsername = ref('')
const regEmail = ref('')
const regPhone = ref('')
const smsCode = ref('')
const smsVerified = ref(false)
const smsCooldown = ref(0)
const regPassword = ref('')

// 忘记密码
const showForgotPassword = ref(false)
const fpPhone = ref('')
const fpSmsCode = ref('')
const fpSmsVerified = ref(false)
const fpSmsCooldown = ref(0)
const fpNewPassword = ref('')

// 密码强度计算
const pwdStrength = computed(() => {
  const p = regPassword.value
  if (!p) return -1
  let score = 0
  if (p.length >= 8) score++
  if (p.length >= 12) score++
  if (/[A-Z]/.test(p)) score++
  if (/[a-z]/.test(p)) score++
  if (/\d/.test(p)) score++
  if (/[^A-Za-z0-9]/.test(p)) score++
  if (score <= 2) return 0
  if (score <= 4) return 1
  return 2
})

const pwdStrengthText = computed(() => ['弱', '中', '强'][pwdStrength.value] || '')
const pwdStrengthClass = computed(() => ['weak', 'medium', 'strong'][pwdStrength.value] || '')

async function handleLogin() {
  if (!username.value || !password.value) {
    showToast('用户名和密码不能为空', 'warning')
    return
  }
  loading.value = true
  try {
    const res = await authApi.login(username.value, password.value)
    if (res.data.code === 200) {
      const { accessToken, refreshToken } = res.data.data
      userStore.setToken(accessToken, refreshToken)
      connectWebSocket()
      showToast('登录成功，欢迎回来！', 'success')
      router.push(userStore.isAdmin ? '/admin' : '/')
    } else {
      showToast(res.data.message, 'error')
    }
  } catch (err) {
    showToast(err.response?.data?.message || '网络错误', 'error')
  } finally {
    loading.value = false
  }
}

// 发送短信验证码
async function sendSmsCode() {
  if (!regPhone.value || regPhone.value.length < 11) {
    showToast('请输入正确的手机号', 'warning')
    return
  }
  try {
    const res = await smsApi.sendCode(regPhone.value)
    if (res.data.code === 200) {
      showToast('验证码已发送', 'success')
      smsCooldown.value = 60
      const timer = setInterval(() => {
        smsCooldown.value--
        if (smsCooldown.value <= 0) clearInterval(timer)
      }, 1000)
    } else {
      showToast(res.data.message || '发送失败', 'error')
    }
  } catch (err) {
    showToast(err.response?.data?.message || '发送失败', 'error')
  }
}

// 验证短信验证码（注册）
async function verifySmsCode() {
  if (!smsCode.value) {
    showToast('请输入验证码', 'warning')
    return
  }
  try {
    const res = await smsApi.verifyCode(regPhone.value, smsCode.value)
    if (res.data.code === 200) {
      smsVerified.value = true
      showToast('验证通过', 'success')
    } else {
      smsVerified.value = false
      showToast(res.data.message || '验证失败', 'error')
    }
  } catch (err) {
    smsVerified.value = false
    showToast(err.response?.data?.message || '验证失败', 'error')
  }
}

// 忘记密码 - 发送短信
async function sendFpSmsCode() {
  if (!fpPhone.value || fpPhone.value.length < 11) {
    showToast('请输入正确的手机号', 'warning')
    return
  }
  try {
    const res = await smsApi.sendCode(fpPhone.value, 'reset_password')
    if (res.data.code === 200) {
      showToast('验证码已发送', 'success')
      fpSmsCooldown.value = 60
      const timer = setInterval(() => {
        fpSmsCooldown.value--
        if (fpSmsCooldown.value <= 0) clearInterval(timer)
      }, 1000)
    } else {
      showToast(res.data.message || '发送失败', 'error')
    }
  } catch (err) {
    showToast(err.response?.data?.message || '发送失败', 'error')
  }
}

async function handleRegister() {
  if (!regUsername.value || !regPassword.value) {
    showToast('请填写用户名和密码', 'warning')
    return
  }
  if (!regEmail.value) {
    showToast('请填写邮箱', 'warning')
    return
  }
  if (!/^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(regEmail.value)) {
    showToast('邮箱格式不正确', 'warning')
    return
  }
  if (regPhone.value && !smsVerified.value) {
    showToast('请完成手机号短信验证', 'warning')
    return
  }
  if (regPassword.value.length < 8) {
    showToast('密码不能少于8位', 'warning')
    return
  }
  if (!/[A-Z]/.test(regPassword.value)) {
    showToast('密码必须包含至少一个大写字母', 'warning')
    return
  }
  if (!/[a-z]/.test(regPassword.value)) {
    showToast('密码必须包含至少一个小写字母', 'warning')
    return
  }
  if (!/\d/.test(regPassword.value)) {
    showToast('密码必须包含至少一个数字', 'warning')
    return
  }
  try {
    const res = await authApi.register(regUsername.value, regPassword.value, regEmail.value, regPhone.value || null)
    if (res.data.code === 200) {
      showToast('注册成功，请登录', 'success')
      showRegister.value = false
      username.value = regUsername.value
      // 重置注册表单
      regEmail.value = ''
      regPhone.value = ''
      smsCode.value = ''
      smsVerified.value = false
    } else {
      showToast(res.data.message, 'error')
    }
  } catch (err) {
    showToast(err.response?.data?.message || '注册失败', 'error')
  }
}

// 忘记密码 - 验证短信
async function verifyFpSmsCode() {
  if (!fpSmsCode.value) {
    showToast('请输入验证码', 'warning')
    return
  }
  try {
    const res = await smsApi.verifyCode(fpPhone.value, fpSmsCode.value, 'reset_password')
    if (res.data.code === 200) {
      fpSmsVerified.value = true
      showToast('验证通过', 'success')
    } else {
      fpSmsVerified.value = false
      showToast(res.data.message || '验证失败', 'error')
    }
  } catch (err) {
    fpSmsVerified.value = false
    showToast(err.response?.data?.message || '验证失败', 'error')
  }
}

// 忘记密码 - 提交重置
async function handleResetPassword() {
  if (fpNewPassword.value.length < 8) {
    showToast('密码不能少于8位', 'warning')
    return
  }
  if (!/[A-Z]/.test(fpNewPassword.value)) {
    showToast('密码必须包含至少一个大写字母', 'warning')
    return
  }
  if (!/[a-z]/.test(fpNewPassword.value)) {
    showToast('密码必须包含至少一个小写字母', 'warning')
    return
  }
  if (!/\d/.test(fpNewPassword.value)) {
    showToast('密码必须包含至少一个数字', 'warning')
    return
  }
  try {
    const res = await authApi.resetPasswordBySms(fpPhone.value, fpSmsCode.value, fpNewPassword.value)
    if (res.data.code === 200) {
      showToast('密码重置成功，请登录', 'success')
      showForgotPassword.value = false
      resetFpForm()
    } else {
      showToast(res.data.message, 'error')
    }
  } catch (err) {
    showToast(err.response?.data?.message || '重置失败', 'error')
  }
}

function resetFpForm() {
  fpPhone.value = ''
  fpSmsCode.value = ''
  fpSmsVerified.value = false
  fpSmsCooldown.value = 0
  fpNewPassword.value = ''
}

// 忘记密码的密码强度
const fpPwdStrength = computed(() => {
  const p = fpNewPassword.value
  if (!p) return -1
  let score = 0
  if (p.length >= 8) score++
  if (p.length >= 12) score++
  if (/[A-Z]/.test(p)) score++
  if (/[a-z]/.test(p)) score++
  if (/\d/.test(p)) score++
  if (/[^A-Za-z0-9]/.test(p)) score++
  if (score <= 2) return 0
  if (score <= 4) return 1
  return 2
})
const fpPwdStrengthText = computed(() => ['弱', '中', '强'][fpPwdStrength.value] || '')
const fpPwdStrengthClass = computed(() => ['weak', 'medium', 'strong'][fpPwdStrength.value] || '')
</script>

<style scoped>
/* ========== 整体布局 ========== */
.login-page {
  min-height: 100vh;
  display: flex;
  background: var(--bg, #faf7f2);
}

/* ========== 左侧装饰面板 ========== */
.decor-panel {
  position: relative;
  width: 52%;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  flex-shrink: 0;
}

.decor-gradient {
  position: absolute;
  inset: 0;
  background: linear-gradient(135deg, #D96C5B 0%, #c0573f 30%, #a84832 60%, #8b3a28 100%);
}

[data-theme="dark"] .decor-gradient {
  background: linear-gradient(135deg, #1a1a2e 0%, #2d1b2e 30%, #3a1c2a 60%, #1e1e3a 100%);
}

/* 浮动装饰元素 */
.floating-el {
  position: absolute;
  opacity: 0;
  animation: floatIn 1s ease forwards, floatDrift 8s ease-in-out infinite;
}
.floating-el svg { width: 100%; height: 100%; }

.f1 { width: 90px; top: 12%; left: 10%; animation-delay: 0.3s, 1.3s; }
.f2 { width: 55px; top: 22%; right: 15%; animation-delay: 0.6s, 1.6s; }
.f3 { width: 70px; bottom: 25%; left: 18%; animation-delay: 0.9s, 1.9s; }
.f4 { width: 50px; bottom: 15%; right: 22%; animation-delay: 1.2s, 2.2s; }
.f5 { width: 45px; top: 55%; left: 8%; animation-delay: 1.5s, 2.5s; }

@keyframes floatIn {
  from { opacity: 0; transform: translateY(30px) scale(0.8); }
  to { opacity: 1; transform: translateY(0) scale(1); }
}
@keyframes floatDrift {
  0%, 100% { transform: translateY(0) rotate(0deg); }
  33% { transform: translateY(-12px) rotate(3deg); }
  66% { transform: translateY(8px) rotate(-2deg); }
}

/* 品牌文字区域 */
.decor-brand {
  position: relative;
  z-index: 2;
  text-align: center;
  color: #fff;
  padding: 40px;
  animation: brandIn 0.8s ease 0.2s both;
}

@keyframes brandIn {
  from { opacity: 0; transform: translateY(40px); }
  to { opacity: 1; transform: translateY(0); }
}

.brand-paw-icon {
  width: 80px;
  height: 80px;
  margin: 0 auto 24px;
  animation: pawBounce 2s ease-in-out infinite;
}

@keyframes pawBounce {
  0%, 100% { transform: translateY(0) rotate(0); }
  25% { transform: translateY(-8px) rotate(-5deg); }
  75% { transform: translateY(-4px) rotate(3deg); }
}

.brand-title {
  font-family: var(--font-display, Georgia, serif);
  font-size: 2.4rem;
  font-weight: 700;
  letter-spacing: 2px;
  margin-bottom: 8px;
  text-shadow: 0 2px 12px rgba(0,0,0,0.15);
}

.brand-subtitle {
  font-size: 0.88rem;
  opacity: 0.7;
  letter-spacing: 1px;
  font-weight: 400;
  margin-bottom: 0;
}

.brand-divider {
  width: 48px;
  height: 3px;
  background: rgba(255,255,255,0.5);
  border-radius: 2px;
  margin: 24px auto;
}

.brand-desc {
  font-size: 1rem;
  opacity: 0.85;
  font-weight: 500;
  letter-spacing: 0.5px;
}

/* 底部装饰圆点 */
.decor-dots {
  position: absolute;
  bottom: 32px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  gap: 8px;
  z-index: 2;
}
.decor-dots span {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: rgba(255,255,255,0.35);
}
.decor-dots span:first-child { background: rgba(255,255,255,0.7); }

/* ========== 右侧表单面板 ========== */
.form-panel {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;
  min-height: 100vh;
}

.login-card {
  width: 100%;
  max-width: 400px;
  animation: cardIn 0.6s ease 0.4s both;
}

@keyframes cardIn {
  from { opacity: 0; transform: translateX(30px); }
  to { opacity: 1; transform: translateX(0); }
}

.login-header {
  margin-bottom: 36px;
  animation: headerIn 0.5s ease 0.6s both;
}

@keyframes headerIn {
  from { opacity: 0; transform: translateY(16px); }
  to { opacity: 1; transform: translateY(0); }
}

.login-header h2 {
  font-family: var(--font-display, Georgia, serif);
  font-size: 1.9rem;
  font-weight: 700;
  color: var(--text, #2C3E50);
  margin-bottom: 8px;
}

.login-header p {
  color: var(--text-secondary, #8B95A5);
  font-size: 0.92rem;
}

/* ========== 表单 ========== */
.login-form {
  display: flex;
  flex-direction: column;
  gap: 22px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.form-group label {
  font-weight: 600;
  font-size: 0.82rem;
  color: var(--text-secondary, #4A5568);
  letter-spacing: 0.3px;
  text-transform: uppercase;
}

.input-wrapper {
  position: relative;
  display: flex;
  align-items: center;
}

.input-icon {
  position: absolute;
  left: 14px;
  width: 18px;
  height: 18px;
  color: var(--text-secondary, #8B95A5);
  pointer-events: none;
  transition: color 0.2s;
}

.input-wrapper input {
  width: 100%;
  padding-left: 42px;
  height: 46px;
  border-radius: 10px;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.input-wrapper input:focus {
  border-color: var(--primary);
  box-shadow: 0 0 0 3px rgba(217,108,91,0.12);
}

.input-wrapper:focus-within .input-icon {
  color: var(--primary);
}

/* ========== 登录按钮 ========== */
.login-btn {
  width: 100%;
  height: 48px;
  border: none;
  border-radius: 10px;
  background: linear-gradient(135deg, var(--primary, #D96C5B), #c0573f);
  color: #fff;
  font-size: 1rem;
  font-weight: 700;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  margin-top: 10px;
  transition: transform 0.2s, box-shadow 0.2s, opacity 0.2s;
  box-shadow: 0 4px 16px rgba(217,108,91,0.3);
  letter-spacing: 1px;
}

.login-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(217,108,91,0.4);
}

.login-btn:active:not(:disabled) {
  transform: translateY(0);
  box-shadow: 0 4px 12px rgba(217,108,91,0.25);
}

.login-btn:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

.spinner {
  width: 18px;
  height: 18px;
  border: 2px solid rgba(255,255,255,0.3);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.6s linear infinite;
}

@keyframes spin { to { transform: rotate(360deg); } }

/* ========== 底部链接 ========== */
.login-footer {
  text-align: center;
  margin-top: 28px;
  font-size: 0.88rem;
  color: var(--text-secondary, #8B95A5);
  animation: footerIn 0.5s ease 0.8s both;
}

@keyframes footerIn {
  from { opacity: 0; }
  to { opacity: 1; }
}

.login-footer a {
  color: var(--primary, #D96C5B);
  font-weight: 600;
  text-decoration: none;
  margin-left: 4px;
  transition: color 0.2s;
}

.login-footer a:hover {
  text-decoration: underline;
  color: #c0573f;
}

.login-footer .footer-sep {
  color: var(--border, #E8ECF1);
  margin: 0 8px;
  user-select: none;
}

/* ========== 密码强度指示器 ========== */
.pwd-strength {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
}
.pwd-strength-bar {
  flex: 1;
  height: 4px;
  background: var(--border, #e0e0e0);
  border-radius: 2px;
  overflow: hidden;
}
.pwd-strength-fill {
  height: 100%;
  border-radius: 2px;
  transition: width 0.3s, background 0.3s;
}
.pwd-strength-fill.weak { width: 33%; background: #e74c3c; }
.pwd-strength-fill.medium { width: 66%; background: #f39c12; }
.pwd-strength-fill.strong { width: 100%; background: #27ae60; }
.pwd-strength-text {
  font-size: 0.8rem;
  font-weight: 600;
  min-width: 20px;
}
.pwd-strength-text.weak { color: #e74c3c; }
.pwd-strength-text.medium { color: #f39c12; }
.pwd-strength-text.strong { color: #27ae60; }

.pwd-requirements {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 12px;
  margin-top: 8px;
  font-size: 0.75rem;
  color: var(--text-secondary, #999);
}
.pwd-requirements .met { color: #27ae60; }

/* ========== 弹窗通用 ========== */
.register-modal { max-width: 480px; }

.phone-row { display: flex; gap: 8px; }
.phone-row input { flex: 1; }

.btn-sms {
  white-space: nowrap;
  padding: 0 14px;
  height: 40px;
  border: 1px solid var(--primary);
  border-radius: 8px;
  background: var(--card-bg, #fff);
  color: var(--primary);
  font-size: 0.82rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}
.btn-sms:hover:not(:disabled) {
  background: var(--primary);
  color: white;
}
.btn-sms:disabled {
  opacity: 0.5;
  cursor: not-allowed;
  border-color: var(--border, #ccc);
  color: var(--text-secondary, #999);
}

/* ========== 响应式 ========== */
@media (max-width: 900px) {
  .decor-panel { display: none; }
  .login-page {
    background: linear-gradient(135deg, #D96C5B 0%, #c0573f 50%, #a84832 100%);
  }
  [data-theme="dark"] .login-page {
    background: linear-gradient(135deg, #1a1a2e 0%, #2d1b2e 50%, #3a1c2a 100%);
  }
  .form-panel {
    padding: 24px;
  }
  .login-card {
    background: var(--card-bg, #fff);
    border-radius: 20px;
    padding: 40px 32px;
    box-shadow: 0 20px 60px rgba(0,0,0,0.15);
    backdrop-filter: blur(20px);
  }
  [data-theme="dark"] .login-card {
    background: rgba(22, 33, 62, 0.85);
    backdrop-filter: blur(20px);
    border: 1px solid var(--border);
  }
}

@media (min-width: 901px) {
  .login-card {
    background: var(--card-bg, #fff);
    border-radius: 20px;
    padding: 44px 40px;
    box-shadow: 0 8px 40px rgba(0,0,0,0.06);
    border: 1px solid var(--border, #E8ECF1);
  }
  [data-theme="dark"] .login-card {
    background: rgba(22, 33, 62, 0.6);
    backdrop-filter: blur(12px);
    border: 1px solid var(--border);
    box-shadow: 0 8px 40px rgba(0,0,0,0.3);
  }
}

@media (max-width: 480px) {
  .login-card {
    padding: 32px 24px;
    border-radius: 16px;
  }
  .login-header h2 {
    font-size: 1.5rem;
  }
}
</style>
