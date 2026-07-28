import axios from 'axios'
import { useUserStore } from '../stores/user'
import router from '../router'

const api = axios.create({
  baseURL: '',
  timeout: 15000
})

// Toast bridge — avoids direct Vue dependency in interceptor
function toast(msg, type = 'info') {
  if (window.__showToast) {
    window.__showToast(msg, type)
  }
}

// ========== Token 自动刷新机制 ==========
let isRefreshing = false     // 是否正在刷新
let refreshPromise = null     // 当前刷新请求的 Promise（防止并发刷新）

async function doRefresh(userStore) {
  const rt = userStore.refreshToken
  if (!rt) return false

  try {
    const res = await axios.post('/auth/refresh', { refreshToken: rt })
    if (res.data.code === 200) {
      const { accessToken, refreshToken: newRt } = res.data.data
      userStore.setToken(accessToken, newRt)
      return true
    }
    return false
  } catch {
    return false
  }
}

// 请求拦截器：自动附加 Authorization 头 + 触发加载进度条
api.interceptors.request.use(config => {
  const userStore = useUserStore()
  if (userStore.token) {
    config.headers.Authorization = `Bearer ${userStore.token}`
  }
  if (window.__startLoading) window.__startLoading()
  return config
})

// 响应拦截器：处理各类错误 + 401 自动刷新 + 完成加载进度条
api.interceptors.response.use(
  response => {
    if (window.__stopLoading) window.__stopLoading()
    return response
  },
  async error => {
    if (window.__stopLoading) window.__stopLoading()

    const status = error.response?.status
    const originalRequest = error.config

    // 401 时尝试自动刷新 token（仅对非 refresh 接口重试一次）
    if (status === 401 && !originalRequest._isRetry && !originalRequest.url?.includes('/auth/refresh')) {
      const userStore = useUserStore()

      if (userStore.refreshToken) {
        // 使用锁防止并发刷新
        if (!isRefreshing) {
          isRefreshing = true
          const success = await doRefresh(userStore)
          isRefreshing = false
          refreshPromise = null

          if (success) {
            // 用新 token 重试原始请求
            originalRequest._isRetry = true
            originalRequest.headers.Authorization = `Bearer ${userStore.token}`
            return api(originalRequest)
          }
        } else {
          // 已有刷新请求在进行中，等待其完成后重试
          if (!refreshPromise) {
            refreshPromise = new Promise(resolve => {
              const check = setInterval(() => {
                if (!isRefreshing) {
                  clearInterval(check)
                  resolve()
                }
              }, 100)
            })
          }
          await refreshPromise
          originalRequest._isRetry = true
          originalRequest.headers.Authorization = `Bearer ${userStore.token}`
          return api(originalRequest)
        }
      }

      // 没有 refresh token 或刷新失败，执行登出
      userStore.logout()
      router.push({ name: 'Login' })
      toast('登录已过期，请重新登录', 'warning')
    } else if (status === 403) {
      toast('权限不足', 'error')
    } else if (status === 400) {
      const msg = error.response?.data?.message || '请求参数错误'
      toast(msg, 'error')
    } else if (status === 500) {
      toast('服务器内部错误，请稍后重试', 'error')
    } else if (!error.response) {
      // 网络错误（无响应）
      toast('网络连接失败，请检查网络', 'error')
    }

    return Promise.reject(error)
  }
)

// ========== 密码安全：SHA-256 哈希 ==========
// 优先用 Web Crypto API（HTTPS/localhost 安全上下文）；
// HTTP + 公网 IP 访问时 crypto.subtle 不存在，自动回退到纯 JS 实现（两者输出一致）。
const SHA256_K = new Uint32Array([
  0x428a2f98,0x71374491,0xb5c0fbcf,0xe9b5dba5,0x3956c25b,0x59f111f1,0x923f82a4,0xab1c5ed5,
  0xd807aa98,0x12835b01,0x243185be,0x550c7dc3,0x72be5d74,0x80deb1fe,0x9bdc06a7,0xc19bf174,
  0xe49b69c1,0xefbe4786,0x0fc19dc6,0x240ca1cc,0x2de92c6f,0x4a7484aa,0x5cb0a9dc,0x76f988da,
  0x983e5152,0xa831c66d,0xb00327c8,0xbf597fc7,0xc6e00bf3,0xd5a79147,0x06ca6351,0x14292967,
  0x27b70a85,0x2e1b2138,0x4d2c6dfc,0x53380d13,0x650a7354,0x766a0abb,0x81c2c92e,0x92722c85,
  0xa2bfe8a1,0xa81a664b,0xc24b8b70,0xc76c51a3,0xd192e819,0xd6990624,0xf40e3585,0x106aa070,
  0x19a4c116,0x1e376c08,0x2748774c,0x34b0bcb5,0x391c0cb3,0x4ed8aa4a,0x5b9cca4f,0x682e6ff3,
  0x748f82ee,0x78a5636f,0x84c87814,0x8cc70208,0x90befffa,0xa4506ceb,0xbef9a3f7,0xc67178f2
])

function sha256Fallback(bytes) {
  let h0=0x6a09e667,h1=0xbb67ae85,h2=0x3c6ef372,h3=0xa54ff53a,h4=0x510e527f,h5=0x9b05688c,h6=0x1f83d9ab,h7=0x5be0cd19
  const l = bytes.length
  const bitLen = l * 8
  const withOne = l + 1
  const k = (56 - withOne % 64 + 64) % 64
  const total = withOne + k + 8
  const msg = new Uint8Array(total)
  msg.set(bytes)
  msg[l] = 0x80
  const dv = new DataView(msg.buffer)
  dv.setUint32(total - 8, Math.floor(bitLen / 0x100000000))
  dv.setUint32(total - 4, bitLen >>> 0)
  const w = new Uint32Array(64)
  const rotr = (x,n)=>(x>>>n)|(x<<(32-n))
  for (let i=0;i<total;i+=64){
    for (let t=0;t<16;t++) w[t]=dv.getUint32(i+t*4)
    for (let t=16;t<64;t++){
      const s0=rotr(w[t-15],7)^rotr(w[t-15],18)^(w[t-15]>>>3)
      const s1=rotr(w[t-2],17)^rotr(w[t-2],19)^(w[t-2]>>>10)
      w[t]=(w[t-16]+s0+w[t-7]+s1)|0
    }
    let a=h0,b=h1,c=h2,d=h3,e=h4,f=h5,g=h6,h=h7
    for (let t=0;t<64;t++){
      const S1=rotr(e,6)^rotr(e,11)^rotr(e,25)
      const ch=(e&f)^(~e&g)
      const temp1=(h+S1+ch+SHA256_K[t]+w[t])|0
      const S0=rotr(a,2)^rotr(a,13)^rotr(a,22)
      const maj=(a&b)^(a&c)^(b&c)
      const temp2=(S0+maj)|0
      h=g;g=f;f=e;e=(d+temp1)|0;d=c;c=b;b=a;a=(temp1+temp2)|0
    }
    h0=(h0+a)|0;h1=(h1+b)|0;h2=(h2+c)|0;h3=(h3+d)|0;h4=(h4+e)|0;h5=(h5+f)|0;h6=(h6+g)|0;h7=(h7+h)|0
  }
  const toHex = x => (x>>>0).toString(16).padStart(8,'0')
  return toHex(h0)+toHex(h1)+toHex(h2)+toHex(h3)+toHex(h4)+toHex(h5)+toHex(h6)+toHex(h7)
}

async function sha256(text) {
  const data = new TextEncoder().encode(text)
  // 安全上下文（HTTPS / localhost）优先用原生 Web Crypto，否则回退纯 JS
  if (globalThis.crypto?.subtle) {
    try {
      const hashBuffer = await crypto.subtle.digest('SHA-256', data)
      return Array.from(new Uint8Array(hashBuffer)).map(b => b.toString(16).padStart(2, '0')).join('')
    } catch {
      // 某些环境 subtle 存在但调用抛异常，继续回退
    }
  }
  return sha256Fallback(data)
}

// ========== Auth API ==========
export const authApi = {
  login: async (username, password) =>
    api.post('/auth/login', { username, password: await sha256(password) }),
  logout: () => api.post('/auth/logout'),
  register: async (username, password, email, phone) =>
    api.post('/auth/register', { username, password: await sha256(password), email, phone }),
  changePassword: async (oldPassword, newPassword) =>
    api.put('/auth/change-password', { oldPassword: await sha256(oldPassword), newPassword: await sha256(newPassword) }),
  adminResetPassword: (username) =>
    api.put('/auth/admin/reset-password', { username }),
  resetPasswordBySms: async (phone, smsCode, newPassword) =>
    api.post('/auth/reset-password-sms', { phone, smsCode, newPassword: await sha256(newPassword) }),
  changePhone: (smsCode, newPhone) =>
    api.put('/auth/change-phone', { smsCode, newPhone }),
  bindPhone: (phone, smsCode) =>
    api.post('/auth/bind-phone', { phone, smsCode }),
  verifyPhone: (smsCode) =>
    api.post('/auth/verify-phone', { smsCode }),
  loginHistory: () => api.get('/auth/login-history'),
}

// ========== SMS API ==========
export const smsApi = {
  sendCode: (phone, scene = 'login') => api.post('/sms/send', { phone, scene }),
  verifyCode: (phone, code, scene = 'login') => api.post('/sms/verify', { phone, code, scene }),
}

// ========== Pet API ==========
export const petApi = {
  list: () => api.get('/pets/list'),
  page: (pageNum = 1, pageSize = 10) => api.get('/pets/page', { params: { pageNum, pageSize } }),
  search: (name, healthStatus) => api.get('/pets/search', { params: { name, healthStatus } }),
  advancedSearch: (params) => api.get('/pets/search/advanced', { params }),
  species: () => api.get('/pets/species'),
  getById: (id) => api.get(`/pets/${id}`),
  add: (pet) => api.post('/pets', pet),
  update: (pet) => api.put('/pets', pet),
  delete: (id) => api.delete(`/pets/${id}`),
  uploadImage: (file) => {
    const formData = new FormData()
    formData.append('file', file)
    return api.post('/pets/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  applyAdoption: (petId, reason) => api.post(`/pets/${petId}/apply`, reason ? { reason } : {}),
  myAdoptions: () => api.get('/pets/my-adoptions'),
  myPets: () => api.get('/pets/my-pets'),
  cancelAdoption: (id) => api.put(`/pets/my-adoptions/${id}/cancel`),
  adoptionStatuses: () => api.get('/pets/adoption-statuses'),
  adoptionTimeline: (id) => api.get(`/pets/my-adoptions/${id}/timeline`),

  // 宠物图片
  getImages: (petId) => api.get(`/pets/${petId}/images`),
  addImage: (petId, imageUrl) => api.post(`/pets/${petId}/images`, { imageUrl }),
  removeImage: (imageId) => api.delete(`/pets/images/${imageId}`),
}

// ========== Favorite API ==========
export const favoriteApi = {
  toggle: (petId) => api.post(`/favorites/${petId}`),
  list: () => api.get('/favorites'),
  status: () => api.get('/favorites/status'),
}

// ========== Comment API ==========
export const commentApi = {
  getByPet: (petId) => api.get(`/comments/pet/${petId}`),
  add: (petId, content) => api.post(`/comments/pet/${petId}`, { content }),
  delete: (id) => api.delete(`/comments/${id}`),
}

// ========== User API ==========
export const userApi = {
  getProfile: () => api.get('/users/profile'),
  updateProfile: (data) => api.put('/users/profile', data),
  uploadAvatar: (file) => {
    const formData = new FormData()
    formData.append('file', file)
    return api.post('/users/avatar', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },
  saveAvatar: (avatarUrl) => api.put('/users/avatar', { avatar: avatarUrl }),
}

// ========== Species Dictionary API ==========
export const speciesApi = {
  list: () => api.get('/species'),
  add: (data) => api.post('/species', data),
  update: (data) => api.put('/species', data),
  delete: (id) => api.delete(`/species/${id}`),
}

// ========== Admin API ==========
export const adminApi = {
  // 领养管理
  allAdoptions: () => api.get('/pets/admin/adoptions'),
  reviewAdoption: (id, status, comment) => api.put(`/pets/admin/adoptions/${id}`, { status, comment }),

  // 批量操作
  batchDeletePets: (ids) => api.post('/pets/admin/batch-delete', ids),
  batchReviewAdoptions: (ids, status) => api.post('/pets/admin/batch-review', { ids, status }),

  // 操作日志
  logs: (pageNum = 1, pageSize = 15) => api.get('/pets/admin/logs', { params: { pageNum, pageSize } }),

  // 回收站
  recycleBin: () => api.get('/pets/admin/recycle-bin'),
  restorePet: (id) => api.put(`/pets/admin/recycle-bin/${id}/restore`),
  permanentDelete: (id) => api.delete(`/pets/admin/recycle-bin/${id}`),

  // 导出
  exportData: () => api.get('/pets/admin/export', { responseType: 'blob' }),

  // 用户管理
  userList: (pageNum = 1, pageSize = 15) => api.get('/users/admin/list', { params: { pageNum, pageSize } }),
  userStats: () => api.get('/users/admin/stats'),
  setUserStatus: (username, status) => api.put(`/users/admin/${username}/status`, { status }),
  deleteUser: (username) => api.delete(`/users/admin/${username}`),
  getUserAdoptions: (username) => api.get(`/users/admin/${username}/adoptions`),

  // 公告管理
  announcements: (pageNum = 1, pageSize = 15, keyword = '') => api.get('/announcements/admin', { params: { pageNum, pageSize, keyword } }),
  createAnnouncement: (data) => api.post('/announcements', data),
  updateAnnouncement: (data) => api.put('/announcements', data),
  deleteAnnouncement: (id) => api.delete(`/announcements/${id}`),

  // 评论管理
  allComments: (pageNum = 1, pageSize = 20) => api.get('/comments/admin', { params: { pageNum, pageSize } }),
  adminDeleteComment: (id) => api.delete(`/comments/admin/${id}`),

  // Redis 监控
  redisStats: () => api.get('/redis/stats'),
  redisClearCache: () => api.delete('/redis/cache'),
}

// ========== Announcement API (public) ==========
export const announcementApi = {
  published: () => api.get('/announcements/published'),
}

// ========== Notification API (站内通知) ==========
export const notificationApi = {
  my: () => api.get('/notifications'),
  markRead: (id) => api.put(`/notifications/${id}/read`),
  readAll: () => api.put('/notifications/read-all'),
}

// ========== Appointment API (看宠预约) ==========
export const appointmentApi = {
  // 用户端
  create: (petId, visitDate, timeSlot, phone, remark) =>
    api.post('/appointments', { petId, visitDate, timeSlot, phone, remark }),
  my: () => api.get('/appointments/my'),
  cancel: (id) => api.put(`/appointments/${id}/cancel`),

  // 管理端
  adminList: (pageNum = 1, pageSize = 15, status = null) =>
    api.get('/appointments/admin', { params: { pageNum, pageSize, status } }),
  review: (id, status, comment) => api.put(`/appointments/admin/${id}/review`, { status, comment }),
  pendingCount: () => api.get('/appointments/admin/pending-count'),
}

// ========== Post API (发现社区) ==========
export const postApi = {
  // 用户端
  feed: (pageNum = 1, pageSize = 10, type = null, sort = 'latest', keyword = null) =>
    api.get('/posts', { params: { pageNum, pageSize, type, sort, keyword } }),
  detail: (id) => api.get(`/posts/${id}`),
  create: (type, content, images) => api.post('/posts', { type, content, images }),
  delete: (id) => api.delete(`/posts/${id}`),
  toggleLike: (id) => api.post(`/posts/${id}/like`),
  comments: (id) => api.get(`/posts/${id}/comments`),
  addComment: (id, content) => api.post(`/posts/${id}/comments`, { content }),
  deleteComment: (id) => api.delete(`/posts/comments/${id}`),
  report: (targetType, targetId, reason) => api.post('/posts/report', { targetType, targetId, reason }),
  uploadImage: (file) => {
    const formData = new FormData()
    formData.append('file', file)
    return api.post('/posts/upload-image', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  },

  // 管理端
  adminList: (pageNum = 1, pageSize = 15, keyword = '') =>
    api.get('/posts/admin/list', { params: { pageNum, pageSize, keyword } }),
  adminDelete: (id) => api.delete(`/posts/admin/${id}`),
  adminComments: (pageNum = 1, pageSize = 20) =>
    api.get('/posts/admin/comments', { params: { pageNum, pageSize } }),
  adminDeleteComment: (id) => api.delete(`/posts/admin/comments/${id}`),
  adminReports: (pageNum = 1, pageSize = 15, status = null) =>
    api.get('/posts/admin/reports', { params: { pageNum, pageSize, status } }),
  adminPendingReportCount: () => api.get('/posts/admin/reports/pending-count'),
  handleReport: (id, action) => api.put(`/posts/admin/reports/${id}`, { action }),
}

// ========== Stats API（数据大屏） ==========
export const statsApi = {
  dashboard: () => api.get('/stats/admin/dashboard'),
}

// ========== Health API ==========
export const healthApi = {
  // Vaccinations
  getVaccinations: (petId) => api.get(`/pets/${petId}/health/vaccinations`),
  addVaccination: (petId, data) => api.post(`/pets/${petId}/health/vaccinations`, data),
  updateVaccination: (petId, id, data) => api.put(`/pets/${petId}/health/vaccinations/${id}`, data),
  deleteVaccination: (petId, id) => api.delete(`/pets/${petId}/health/vaccinations/${id}`),

  // Medical Records
  getMedicalRecords: (petId) => api.get(`/pets/${petId}/health/medical-records`),
  addMedicalRecord: (petId, data) => api.post(`/pets/${petId}/health/medical-records`, data),
  updateMedicalRecord: (petId, id, data) => api.put(`/pets/${petId}/health/medical-records/${id}`, data),
  deleteMedicalRecord: (petId, id) => api.delete(`/pets/${petId}/health/medical-records/${id}`),

  // Checkups
  getCheckups: (petId) => api.get(`/pets/${petId}/health/checkups`),
  addCheckup: (petId, data) => api.post(`/pets/${petId}/health/checkups`, data),
  updateCheckup: (petId, id, data) => api.put(`/pets/${petId}/health/checkups/${id}`, data),
  deleteCheckup: (petId, id) => api.delete(`/pets/${petId}/health/checkups/${id}`),
  completeCheckup: (petId, id) => api.post(`/pets/${petId}/health/checkups/${id}/complete`),

  // Metrics
  getMetrics: (petId) => api.get(`/pets/${petId}/health/metrics`),
  addMetric: (petId, data) => api.post(`/pets/${petId}/health/metrics`, data),
  deleteMetric: (petId, id) => api.delete(`/pets/${petId}/health/metrics/${id}`),

  // Summary & Timeline
  getSummary: (petId) => api.get(`/pets/${petId}/health/summary`),
  getTimeline: (petId) => api.get(`/pets/${petId}/health/timeline`),
  recalculateStatus: (petId) => api.post(`/pets/${petId}/health/recalculate-status`),

  // Export
  exportHealthReport: (petId) => api.get(`/pets/${petId}/health/export-report`, { responseType: 'blob' }),
}

export default api
