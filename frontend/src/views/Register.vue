<template>
  <div class="auth-page">
    <div class="auth-card">
      <h1>高校实验室设备预约与审批系统</h1>
      <div class="subtitle">新用户注册</div>
      <div v-if="error" class="alert">{{ error }}</div>
      <div v-if="success" class="alert success">{{ success }}</div>
      <form @submit.prevent="onSubmit">
        <div class="form-row">
          <label>用户名</label>
          <input v-model.trim="form.username" placeholder="4-20 位字母、数字或下划线" autocomplete="username" />
        </div>
        <div class="form-row">
          <label>密码</label>
          <input v-model="form.password" type="password" placeholder="6-20 位，需同时包含字母和数字" autocomplete="new-password" />
        </div>
        <div class="form-row">
          <label>昵称（选填）</label>
          <input v-model.trim="form.nickname" placeholder="用于页面展示的姓名" />
        </div>
        <button class="btn btn-primary" style="width: 100%; height: 40px" :disabled="loading">
          {{ loading ? '提交中...' : '注 册' }}
        </button>
      </form>
      <div class="switch">已有账号？<router-link to="/login">返回登录</router-link></div>
      <div class="login-accounts">注册成功后默认分配“学生（STUDENT）”角色，可使用预约功能。</div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { register } from '../store/auth'

const router = useRouter()
const form = reactive({ username: '', password: '', nickname: '' })
const error = ref('')
const success = ref('')
const loading = ref(false)

async function onSubmit() {
  error.value = ''
  success.value = ''
  if (!form.username || !form.password) {
    error.value = '请输入用户名和密码'
    return
  }
  loading.value = true
  try {
    const data = await register(form.username, form.password, form.nickname)
    success.value = `注册成功：${data.username}，正在跳转到登录页...`
    setTimeout(() => router.push('/login'), 900)
  } catch (e) {
    error.value = e.message || '注册失败'
  } finally {
    loading.value = false
  }
}
</script>
