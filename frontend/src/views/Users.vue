<template>
  <div class="card">
    <div v-if="message" class="alert success" style="margin-bottom: 12px">{{ message }}</div>
    <div v-if="error" class="alert" style="margin-bottom: 12px">{{ error }}</div>
    <div class="toolbar">
      <input v-model.trim="filters.keyword" class="input" placeholder="用户名 / 昵称" style="width: 200px" @keyup.enter="search" />
      <select v-model="filters.status" class="input" @change="search">
        <option value="">全部状态</option>
        <option value="1">启用</option>
        <option value="0">禁用</option>
      </select>
      <button class="btn btn-primary" @click="search">查询</button>
      <button class="btn" @click="resetFilters">重置</button>
      <div class="spacer"></div>
      <button v-if="hasPerm('user:create')" class="btn btn-primary" @click="openCreate">+ 新增用户</button>
    </div>

    <div class="table-wrap">
      <table class="table">
        <thead>
          <tr>
            <th>ID</th>
            <th>用户名</th>
            <th>昵称</th>
            <th>邮箱</th>
            <th>角色</th>
            <th>状态</th>
            <th>创建时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="u in records" :key="u.id">
            <td>{{ u.id }}</td>
            <td>{{ u.username }}</td>
            <td>{{ u.nickname || '—' }}</td>
            <td>{{ u.email || '—' }}</td>
            <td>
              <span v-for="r in u.roles" :key="r" class="tag">{{ r }}</span>
            </td>
            <td>
              <span class="tag" :class="u.status === 1 ? 'tag-green' : 'tag-red'">{{ u.status === 1 ? '启用' : '禁用' }}</span>
            </td>
            <td>{{ u.createdAt }}</td>
            <td>
              <div class="ops">
                <button v-if="hasPerm('user:update')" class="btn btn-sm" @click="openEdit(u)">编辑</button>
                <button v-if="hasPerm('user:assign-role')" class="btn btn-sm" @click="openRoles(u)">分配角色</button>
                <button v-if="hasPerm('user:status')" class="btn btn-sm" @click="toggleStatus(u)">
                  {{ u.status === 1 ? '禁用' : '启用' }}
                </button>
                <button v-if="hasPerm('user:delete')" class="btn btn-sm btn-danger" @click="doDelete(u)">删除</button>
              </div>
            </td>
          </tr>
          <tr v-if="!loading && !records.length">
            <td colspan="8" class="empty">暂无用户</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="pager">
      <span>共 {{ total }} 条，第 {{ page + 1 }} / {{ totalPages }} 页</span>
      <button class="btn btn-sm" :disabled="page <= 0" @click="go(page - 1)">上一页</button>
      <button class="btn btn-sm" :disabled="page >= totalPages - 1" @click="go(page + 1)">下一页</button>
    </div>

    <!-- 新增用户 -->
    <div v-if="showCreate" class="modal-mask" @click.self="showCreate = false">
      <div class="modal">
        <div class="modal-header">
          <span>新增用户</span>
          <button class="btn-link" @click="showCreate = false">关闭</button>
        </div>
        <div class="modal-body">
          <div v-if="formError" class="alert">{{ formError }}</div>
          <div class="form-item">
            <label>用户名</label>
            <input v-model.trim="createForm.username" class="input" placeholder="4-20 位字母、数字或下划线" />
          </div>
          <div class="form-item">
            <label>初始密码</label>
            <input v-model="createForm.password" type="password" class="input" placeholder="6-20 位，需同时包含字母和数字" />
          </div>
          <div class="form-item">
            <label>昵称</label>
            <input v-model.trim="createForm.nickname" class="input" placeholder="选填" />
          </div>
          <div class="form-item">
            <label>邮箱</label>
            <input v-model.trim="createForm.email" class="input" placeholder="选填" />
          </div>
          <div class="form-item">
            <label>角色（不选默认分配 STUDENT）</label>
            <div class="check-grid">
              <label v-for="r in roles" :key="r.id">
                <input type="checkbox" :value="r.id" v-model="createForm.roleIds" />
                {{ r.name }}（{{ r.code }}）
              </label>
            </div>
          </div>
        </div>
        <div class="modal-footer">
          <button class="btn" @click="showCreate = false">取消</button>
          <button class="btn btn-primary" @click="submitCreate">保存</button>
        </div>
      </div>
    </div>

    <!-- 编辑用户 -->
    <div v-if="showEdit" class="modal-mask" @click.self="showEdit = false">
      <div class="modal">
        <div class="modal-header">
          <span>编辑用户：{{ editTarget?.username }}</span>
          <button class="btn-link" @click="showEdit = false">关闭</button>
        </div>
        <div class="modal-body">
          <div v-if="formError" class="alert">{{ formError }}</div>
          <div class="form-item">
            <label>昵称</label>
            <input v-model.trim="editForm.nickname" class="input" />
          </div>
          <div class="form-item">
            <label>邮箱</label>
            <input v-model.trim="editForm.email" class="input" />
          </div>
        </div>
        <div class="modal-footer">
          <button class="btn" @click="showEdit = false">取消</button>
          <button class="btn btn-primary" @click="submitEdit">保存</button>
        </div>
      </div>
    </div>

    <!-- 分配角色 -->
    <div v-if="showRoles" class="modal-mask" @click.self="showRoles = false">
      <div class="modal">
        <div class="modal-header">
          <span>给用户 {{ roleTarget?.username }} 分配角色</span>
          <button class="btn-link" @click="showRoles = false">关闭</button>
        </div>
        <div class="modal-body">
          <div v-if="formError" class="alert">{{ formError }}</div>
          <div class="check-grid" style="grid-template-columns: 1fr">
            <label v-for="r in roles" :key="r.id">
              <input type="checkbox" :value="r.id" v-model="roleForm.roleIds" />
              {{ r.name }}（{{ r.code }}）— {{ r.description }}
            </label>
          </div>
          <div class="hint" style="margin-top: 10px">一个用户可以同时拥有多个角色，权限为所有角色权限的并集。</div>
        </div>
        <div class="modal-footer">
          <button class="btn" @click="showRoles = false">取消</button>
          <button class="btn btn-primary" @click="submitRoles">保存</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { request } from '../api/http'
import { hasPerm } from '../store/auth'

const records = ref([])
const total = ref(0)
const page = ref(0)
const size = ref(10)
const loading = ref(false)
const message = ref('')
const error = ref('')
const filters = reactive({ keyword: '', status: '' })
const roles = ref([])

const showCreate = ref(false)
const showEdit = ref(false)
const showRoles = ref(false)
const formError = ref('')
const editTarget = ref(null)
const roleTarget = ref(null)
const createForm = reactive({ username: '', password: '', nickname: '', email: '', roleIds: [] })
const editForm = reactive({ nickname: '', email: '' })
const roleForm = reactive({ roleIds: [] })

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size.value)))

function flash(msg) {
  message.value = msg
  error.value = ''
  setTimeout(() => {
    if (message.value === msg) message.value = ''
  }, 3500)
}

function fail(e) {
  error.value = e.message || '操作失败'
  message.value = ''
}

async function load() {
  loading.value = true
  try {
    const data = await request('/users', {
      params: {
        page: page.value,
        size: size.value,
        keyword: filters.keyword,
        status: filters.status === '' ? '' : Number(filters.status)
      }
    })
    records.value = data.records
    total.value = data.total
    error.value = ''
  } catch (e) {
    fail(e)
  } finally {
    loading.value = false
  }
}

async function loadRoles() {
  try {
    const data = await request('/roles', { params: { page: 0, size: 100 } })
    roles.value = data.records
  } catch (e) {
    fail(e)
  }
}

function go(p) {
  page.value = p
  load()
}

function search() {
  page.value = 0
  load()
}

function resetFilters() {
  filters.keyword = ''
  filters.status = ''
  search()
}

function openCreate() {
  createForm.username = ''
  createForm.password = ''
  createForm.nickname = ''
  createForm.email = ''
  createForm.roleIds = []
  formError.value = ''
  showCreate.value = true
}

async function submitCreate() {
  formError.value = ''
  if (!createForm.username || !createForm.password) {
    formError.value = '请填写用户名和密码'
    return
  }
  try {
    const data = await request('/users', {
      method: 'POST',
      body: {
        username: createForm.username,
        password: createForm.password,
        nickname: createForm.nickname,
        email: createForm.email || null,
        roleIds: createForm.roleIds
      }
    })
    showCreate.value = false
    flash('用户 ' + data.username + ' 创建成功')
    load()
  } catch (e) {
    formError.value = e.message || '创建失败'
  }
}

function openEdit(u) {
  editTarget.value = u
  editForm.nickname = u.nickname || ''
  editForm.email = u.email || ''
  formError.value = ''
  showEdit.value = true
}

async function submitEdit() {
  formError.value = ''
  try {
    await request('/users/' + editTarget.value.id, {
      method: 'PUT',
      body: { nickname: editForm.nickname, email: editForm.email || null }
    })
    showEdit.value = false
    flash('用户 ' + editTarget.value.username + ' 修改成功')
    load()
  } catch (e) {
    formError.value = e.message || '保存失败'
  }
}

function openRoles(u) {
  roleTarget.value = u
  roleForm.roleIds = roles.value.filter((r) => u.roles.includes(r.code)).map((r) => r.id)
  formError.value = ''
  showRoles.value = true
}

async function submitRoles() {
  formError.value = ''
  if (!roleForm.roleIds.length) {
    formError.value = '至少选择一个角色'
    return
  }
  try {
    await request('/users/' + roleTarget.value.id + '/roles', { method: 'PUT', body: { roleIds: roleForm.roleIds } })
    showRoles.value = false
    flash('用户 ' + roleTarget.value.username + ' 的角色已更新')
    load()
  } catch (e) {
    formError.value = e.message || '保存失败'
  }
}

async function toggleStatus(u) {
  const target = u.status === 1 ? 0 : 1
  if (!window.confirm('确认' + (target === 0 ? '禁用' : '启用') + '用户 ' + u.username + '？')) return
  try {
    await request('/users/' + u.id + '/status', { method: 'PATCH', body: { status: target } })
    flash('用户 ' + u.username + ' 已' + (target === 0 ? '禁用' : '启用'))
    load()
  } catch (e) {
    fail(e)
  }
}

async function doDelete(u) {
  if (!window.confirm('确认删除用户 ' + u.username + '？')) return
  try {
    await request('/users/' + u.id, { method: 'DELETE' })
    flash('用户 ' + u.username + ' 已删除')
    load()
  } catch (e) {
    fail(e)
  }
}

onMounted(() => {
  loadRoles()
  load()
})
</script>
