import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../pages/Login.vue'),
    meta: { guest: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('../pages/Register.vue'),
    meta: { guest: true }
  },
  {
    path: '/',
    component: () => import('../layouts/MainLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      {
        path: '',
        redirect: '/inbox'
      },
      {
        path: 'inbox',
        name: 'Inbox',
        component: () => import('../pages/Inbox.vue')
      },
      {
        path: 'sent',
        name: 'Sent',
        component: () => import('../pages/Sent.vue')
      },
      {
        path: 'spam',
        name: 'Spam',
        component: () => import('../pages/Spam.vue')
      },
      {
        path: 'compose',
        name: 'Compose',
        component: () => import('../pages/Compose.vue')
      },
      {
        path: 'mail/:id',
        name: 'MailDetail',
        component: () => import('../pages/MailDetail.vue')
      },
      {
        path: 'settings',
        name: 'Settings',
        component: () => import('../pages/Settings.vue')
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// Navigation guard
router.beforeEach((to, from, next) => {
  const authStore = useAuthStore()

  if (to.meta.requiresAuth && !authStore.isAuthenticated) {
    next('/login')
  } else if (to.meta.guest && authStore.isAuthenticated) {
    next('/inbox')
  } else {
    next()
  }
})

export default router
