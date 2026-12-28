<template>
  <div class="layout">
    <aside class="sidebar">
      <div class="brand">
        <div class="logo">实验室设备预约系统</div>
        <div class="sub">Vue 3 + Spring Boot 3</div>
      </div>
      <nav>
        <router-link v-if="hasPerm('reservation:list')" to="/reservations">预约管理</router-link>
        <router-link v-if="hasPerm('equipment:list')" to="/equipments">设备管理</router-link>
        <router-link v-if="hasPerm('lab:list')" to="/labs">实验室管理</router-link>
        <router-link v-if="hasPerm('user:list')" to="/users">用户管理</router-link>
        <router-link v-if="hasPerm('role:list')" to="/roles">角色管理</router-link>
        <router-link to="/profile">我的权限</router-link>
      </nav>
      <div class="user-box">
        <div class="name">{{ auth.user?.nickname || auth.user?.username }}</div>
        <div class="roles">{{ roleText }}</div>
        <button class="btn btn-sm" @click="onLogout">退出登录</button>
      </div>
    </aside>
    <div class="main">
      <header class="topbar">
        <div class="title">{{ route.meta.title || '实验室设备预约系统' }}</div>
        <div class="hint">当前登录：{{ auth.user?.username }}</div>
      </header>
      <section class="content">
        <router-view />
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { auth, hasPerm, logout } from '../store/auth'

const route = useRoute()
const router = useRouter()

const ROLE_NAMES = {
  SUPER_ADMIN: '超级管理员',
  LAB_TEACHER: '实验室老师',
  EQUIPMENT_ADMIN: '设备管理员',
  STUDENT: '学生'
}

const roleText = computed(() => {
  const roles = auth.user?.roles || []
  return roles.map((r) => ROLE_NAMES[r] || r).join(' / ')
})

async function onLogout() {
  await logout()
  router.push('/login')
}
</script>
