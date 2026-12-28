<template>
  <div class="card">
    <div v-if="message" class="alert success" style="margin-bottom: 12px">{{ message }}</div>
    <div v-if="error" class="alert" style="margin-bottom: 12px">{{ error }}</div>
    <div class="toolbar">
      <input v-model.trim="keyword" class="input" placeholder="角色编码 / 名称" style="width: 220px" @keyup.enter="search" />
      <button class="btn btn-primary" @click="search">查询</button>
      <button class="btn" @click="resetFilters">重置</button>
      <div class="spacer"></div>
      <button v-if="hasPerm('role:create')" class="btn btn-primary" @click="openCreate">+ 新增角色</button>
    </div>

    <div class="table-wrap">
      <table class="table">
        <thead>
          <tr>
            <th>ID</th>
            <th>角色编码</th>
            <th>角色名称</th>
            <th>描述</th>
            <th>权限数量</th>
            <th>创建时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="r in records" :key="r.id">
            <td>{{ r.id }}</td>
            <td><span class="tag">{{ r.code }}</span></td>
            <td>{{ r.name }}</td>
            <td>{{ r.description || '—' }}</td>
            <td>{{ r.permissions.length }} 项</td>
            <td>{{ r.createdAt }}</td>
            <td>
              <div class="ops">
                <button v-if="hasPerm('role:update')" class="btn btn-sm" @click="openEdit(r)">编辑</button>
                <button v-if="hasPerm('role:assign-permission')" class="btn btn-sm" @click="openPerms(r)">分配权限</button>
                <button v-if="hasPerm('role:delete')" class="btn btn-sm btn-danger" @click="doDelete(r)">删除</button>
              </div>
            </td>
          </tr>
          <tr v-if="!loading && !records.length">
            <td colspan="7" class="empty">暂无角色</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="pager">
      <span>共 {{ total }} 条，第 {{ page + 1 }} / {{ totalPages }} 页</span>
      <button class="btn btn-sm" :disabled="page <= 0" @click="go(page - 1)">上一页</button>
      <button class="btn btn-sm" :disabled="page >= totalPages - 1" @click="go(page + 1)">下一页</button>
    </div>

    <!-- 新增角色 -->
    <div v-if="showCreate" class="modal-mask" @click.self="showCreate = false">
      <div class="modal wide">
        <div class="modal-header">
          <span>新增角色</span>
          <button class="btn-link" @click="showCreate = false">关闭</button>
        </div>
        <div class="modal-body">
          <div v-if="formError" class="alert">{{ formError }}</div>
          <div class="form-item">
            <label>角色编码（2-30 位大写字母、数字或下划线）</label>
            <input v-model.trim="createForm.code" class="input" placeholder="如 RESEARCHER" />
          </div>
          <div class="form-item">
            <label>角色名称</label>
            <input v-model.trim="createForm.name" class="input" placeholder="如 科研助理" />
          </div>
          <div class="form-item">
            <label>描述</label>
            <input v-model.trim="createForm.description" class="input" placeholder="选填" />
          </div>
          <div class="form-item">
            <label>初始权限（选填，可稍后分配）</label>
            <div class="check-grid">
              <template v-for="g in groupedPermissions" :key="g.title">
                <div class="perm-group-title">{{ g.title }}</div>
                <label v-for="p in g.items" :key="p.id">
                  <input type="checkbox" :value="p.id" v-model="createForm.permissionIds" />
                  {{ p.name }}
                </label>
              </template>
            </div>
          </div>
        </div>
        <div class="modal-footer">
          <button class="btn" @click="showCreate = false">取消</button>
          <button class="btn btn-primary" @click="submitCreate">保存</button>
        </div>
      </div>
    </div>

    <!-- 编辑角色 -->
    <div v-if="showEdit" class="modal-mask" @click.self="showEdit = false">
      <div class="modal">
        <div class="modal-header">
          <span>编辑角色：{{ editTarget?.code }}</span>
          <button class="btn-link" @click="showEdit = false">关闭</button>
        </div>
        <div class="modal-body">
          <div v-if="formError" class="alert">{{ formError }}</div>
          <div class="form-item">
            <label>角色名称</label>
            <input v-model.trim="editForm.name" class="input" />
          </div>
          <div class="form-item">
            <label>描述</label>
            <input v-model.trim="editForm.description" class="input" />
          </div>
        </div>
        <div class="modal-footer">
          <button class="btn" @click="showEdit = false">取消</button>
          <button class="btn btn-primary" @click="submitEdit">保存</button>
        </div>
      </div>
    </div>

    <!-- 分配权限 -->
    <div v-if="showPerms" class="modal-mask" @click.self="showPerms = false">
      <div class="modal wide">
        <div class="modal-header">
          <span>给角色 {{ permTarget?.name }}（{{ permTarget?.code }}）分配权限</span>
          <button class="btn-link" @click="showPerms = false">关闭</button>
        </div>
        <div class="modal-body">
          <div v-if="formError" class="alert">{{ formError }}</div>
          <div class="check-grid">
            <template v-for="g in groupedPermissions" :key="g.title">
              <div class="perm-group-title">{{ g.title }}</div>
              <label v-for="p in g.items" :key="p.id">
                <input type="checkbox" :value="p.id" v-model="permForm.permissionIds" />
                {{ p.name }}（{{ p.code }}）
              </label>
            </template>
          </div>
          <div class="hint" style="margin-top: 10px">保存后立即生效：后端每次请求都会从数据库实时加载权限，无需重启服务。</div>
        </div>
        <div class="modal-footer">
          <button class="btn" @click="showPerms = false">取消</button>
          <button class="btn btn-primary" @click="submitPerms">保存</button>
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
const keyword = ref('')
const message = ref('')
const error = ref('')
const allPermissions = ref([])

const showCreate = ref(false)
const showEdit = ref(false)
const showPerms = ref(false)
const formError = ref('')
const editTarget = ref(null)
const permTarget = ref(null)
const createForm = reactive({ code: '', name: '', description: '', permissionIds: [] })
const editForm = reactive({ name: '', description: '' })
const permForm = reactive({ permissionIds: [] })

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size.value)))

const GROUP_TITLES = {
  user: '用户管理',
  role: '角色管理',
  lab: '实验室',
  equipment: '设备',
  reservation: '预约单'
}

const groupedPermissions = computed(() => {
  const map = new Map()
  for (const p of allPermissions.value) {
    const prefix = p.code.split(':')[0]
    const title = GROUP_TITLES[prefix] || prefix
    if (!map.has(title)) map.set(title, { title, items: [] })
    map.get(title).items.push(p)
  }
  return Array.from(map.values())
})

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
    const data = await request('/roles', { params: { page: page.value, size: size.value, keyword: keyword.value } })
    records.value = data.records
    total.value = data.total
    error.value = ''
  } catch (e) {
    fail(e)
  } finally {
    loading.value = false
  }
}

async function loadPermissions() {
  try {
    allPermissions.value = await request('/permissions')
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
  keyword.value = ''
  search()
}

function openCreate() {
  createForm.code = ''
  createForm.name = ''
  createForm.description = ''
  createForm.permissionIds = []
  formError.value = ''
  showCreate.value = true
}

async function submitCreate() {
  formError.value = ''
  if (!createForm.code || !createForm.name) {
    formError.value = '请填写角色编码和角色名称'
    return
  }
  try {
    const data = await request('/roles', {
      method: 'POST',
      body: {
        code: createForm.code,
        name: createForm.name,
        description: createForm.description,
        permissionIds: createForm.permissionIds
      }
    })
    showCreate.value = false
    flash('角色 ' + data.code + ' 创建成功')
    load()
  } catch (e) {
    formError.value = e.message || '创建失败'
  }
}

function openEdit(r) {
  editTarget.value = r
  editForm.name = r.name
  editForm.description = r.description || ''
  formError.value = ''
  showEdit.value = true
}

async function submitEdit() {
  formError.value = ''
  if (!editForm.name) {
    formError.value = '角色名称不能为空'
    return
  }
  try {
    await request('/roles/' + editTarget.value.id, {
      method: 'PUT',
      body: { name: editForm.name, description: editForm.description }
    })
    showEdit.value = false
    flash('角色 ' + editTarget.value.code + ' 修改成功')
    load()
  } catch (e) {
    formError.value = e.message || '保存失败'
  }
}

function openPerms(r) {
  permTarget.value = r
  permForm.permissionIds = r.permissions.map((p) => p.id)
  formError.value = ''
  showPerms.value = true
}

async function submitPerms() {
  formError.value = ''
  try {
    await request('/roles/' + permTarget.value.id + '/permissions', {
      method: 'PUT',
      body: { permissionIds: permForm.permissionIds }
    })
    showPerms.value = false
    flash('角色 ' + permTarget.value.code + ' 的权限已更新，立即生效')
    load()
  } catch (e) {
    formError.value = e.message || '保存失败'
  }
}

async function doDelete(r) {
  if (!window.confirm('确认删除角色 ' + r.name + '（' + r.code + '）？')) return
  try {
    await request('/roles/' + r.id, { method: 'DELETE' })
    flash('角色 ' + r.code + ' 已删除')
    load()
  } catch (e) {
    fail(e)
  }
}

onMounted(() => {
  loadPermissions()
  load()
})
</script>
