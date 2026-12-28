<template>
  <div class="profile-grid">
    <div class="card">
      <h3 style="margin-top: 0">账号信息</h3>
      <div class="kv"><div class="k">用户ID</div><div>{{ auth.user?.id }}</div></div>
      <div class="kv"><div class="k">用户名</div><div>{{ auth.user?.username }}</div></div>
      <div class="kv"><div class="k">昵称</div><div>{{ auth.user?.nickname }}</div></div>
      <div class="kv">
        <div class="k">角色</div>
        <div>
          <span v-for="r in auth.user?.roles" :key="r" class="tag">{{ r }}</span>
        </div>
      </div>
    </div>
    <div class="card">
      <h3 style="margin-top: 0">我的权限（共 {{ auth.user?.permissions?.length || 0 }} 项）</h3>
      <div class="hint" style="margin-bottom: 10px">
        数据来自 GET /api/auth/me，后端每次请求都会从数据库实时加载权限。
      </div>
      <div class="perm-list">
        <span v-for="p in auth.user?.permissions" :key="p">{{ p }}</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { auth } from '../store/auth'
</script>
