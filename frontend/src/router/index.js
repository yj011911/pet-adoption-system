import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '../stores/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/',
    name: 'UserHome',
    component: () => import('../views/UserHome.vue'),
    meta: { requiresAuth: true, role: 0 }
  },
  {
    path: '/admin',
    name: 'AdminDashboard',
    component: () => import('../views/AdminDashboard.vue'),
    meta: { requiresAuth: true, role: 1 }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 全局路由守卫
router.beforeEach((to, from, next) => {
  const userStore = useUserStore()

  if (to.meta.requiresAuth && !userStore.isLoggedIn) {
    return next({ name: 'Login' })
  }

  if (to.meta.role === 1 && userStore.role !== 1) {
    return next({ name: 'UserHome' })
  }

  if (to.meta.role === 0 && userStore.role === 1) {
    return next({ name: 'AdminDashboard' })
  }

  // 已登录用户访问登录页时重定向
  if (to.name === 'Login' && userStore.isLoggedIn) {
    return next(userStore.role === 1 ? { name: 'AdminDashboard' } : { name: 'UserHome' })
  }

  next()
})

export default router
