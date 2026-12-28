<template>
  <div class="auth-page">
    <div class="auth-card">
      <h1>高校实验室设备预约与审批系统</h1>
      <div class="subtitle">用户登录</div>
      <div v-if="error" class="alert">{{ error }}</div>
      <form @submit.prevent="onSubmit">
        <div class="form-row">
          <label>用户名</label>
          <input v-model.trim="form.username" placeholder="请输入用户名" autocomplete="username" />
        </div>
        <div class="form-row">
          <label>密码</label>
          <input v-model="form.password" type="password" placeholder="请输入密码" autocomplete="current-password" />
        </div>
        <button class="btn btn-primary" style="width: 100%; height: 40px" :disabled="loading">
          {{ loading ? '登录中...' : '登 录' }}
        </button>
      </form>
      <div class="switch">还没有账号？<router-link to="/register">立即注册</router-link></div>
      <div class="login-accounts">
        演示账号：<br />
        admin / admin123（超级管理员）<br />
        teacher / teacher123（实验室老师）<br />
        keeper / keeper123（设备管理员）<br />
        student / student123（学生）
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { login } from '../store/auth'

const router = useRouter()
const form = reactive({ username: '', password: '' })
const error = ref('')
const loading = ref(false)

async function onSubmit() {
  error.value = ''
  if (!form.username || !form.password) {
    error.value = '请输入用户名和密码'
    return
  }
  loading.value = true
  try {
    await login(form.username, form.password)
    router.push('/reservations')
  } catch (e) {
    error.value = e.message || '登录失败'
  } finally {
    loading.value = false
  }
}
</script>
