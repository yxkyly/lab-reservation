import { createRouter, createWebHashHistory } from 'vue-router'
import { auth, fetchMe } from '../store/auth'
import { getToken } from '../api/http'

const routes = [
  { path: '/login', component: () => import('../views/Login.vue'), meta: { public: true } },
  { path: '/register', component: () => import('../views/Register.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('../views/Layout.vue'),
    redirect: '/reservations',
    children: [
      { path: 'reservations', component: () => import('../views/Reservations.vue'), meta: { title: '预约管理' } },
      { path: 'equipments', component: () => import('../views/Equipments.vue'), meta: { title: '设备管理' } },
      { path: 'labs', component: () => import('../views/Labs.vue'), meta: { title: '实验室管理' } },
      { path: 'users', component: () => import('../views/Users.vue'), meta: { title: '用户管理' } },
      { path: 'roles', component: () => import('../views/Roles.vue'), meta: { title: '角色管理' } },
      { path: 'profile', component: () => import('../views/Profile.vue'), meta: { title: '我的权限' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/reservations' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach(async (to) => {
  if (to.meta.public) {
    if (getToken()) {
      auth.token = getToken()
      if (!auth.loaded) {
        try {
          await fetchMe()
        } catch (e) {
          return true
        }
      }
      if (auth.user) {
        return { path: '/reservations' }
      }
    }
    return true
  }
  auth.token = getToken()
  if (!auth.token) {
    return { path: '/login' }
  }
  if (!auth.loaded || !auth.user) {
    try {
      await fetchMe()
    } catch (e) {
      return { path: '/login' }
    }
  }
  return true
})

export default router
