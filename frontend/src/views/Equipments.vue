<template>
  <div class="card">
    <div v-if="message" class="alert success" style="margin-bottom: 12px">{{ message }}</div>
    <div v-if="error" class="alert" style="margin-bottom: 12px">{{ error }}</div>
    <div class="toolbar">
      <input v-model.trim="filters.keyword" class="input" placeholder="设备名称 / 编号" style="width: 190px" @keyup.enter="search" />
      <select v-model="filters.labId" class="input" @change="search">
        <option value="">全部实验室</option>
        <option v-for="l in labs" :key="l.id" :value="l.id">{{ l.name }}</option>
      </select>
      <select v-model="filters.status" class="input" @change="search">
        <option value="">全部状态</option>
        <option value="AVAILABLE">可用</option>
        <option value="IN_USE">使用中</option>
        <option value="MAINTENANCE">维修中</option>
      </select>
      <button class="btn btn-primary" @click="search">查询</button>
      <button class="btn" @click="resetFilters">重置</button>
      <div class="spacer"></div>
      <button v-if="hasPerm('equipment:create')" class="btn btn-primary" @click="openCreate">+ 新增设备</button>
    </div>

    <div class="table-wrap">
      <table class="table">
        <thead>
          <tr>
            <th>ID</th>
            <th>设备编号</th>
            <th>设备名称</th>
            <th>型号</th>
            <th>所属实验室</th>
            <th>状态</th>
            <th>创建时间</th>
            <th v-if="hasPerm('equipment:update') || hasPerm('equipment:delete')">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="e in records" :key="e.id">
            <td>{{ e.id }}</td>
            <td>{{ e.code }}</td>
            <td>{{ e.name }}</td>
            <td>{{ e.model || '—' }}</td>
            <td>{{ e.labName }}</td>
            <td><span class="tag" :class="statusClass(e.status)">{{ STATUS_TEXT[e.status] || e.status }}</span></td>
            <td>{{ e.createdAt }}</td>
            <td v-if="hasPerm('equipment:update') || hasPerm('equipment:delete')">
              <div class="ops">
                <button v-if="hasPerm('equipment:update')" class="btn btn-sm" @click="openEdit(e)">编辑</button>
                <button v-if="hasPerm('equipment:delete')" class="btn btn-sm btn-danger" @click="doDelete(e)">删除</button>
              </div>
            </td>
          </tr>
          <tr v-if="!loading && !records.length">
            <td :colspan="hasPerm('equipment:update') || hasPerm('equipment:delete') ? 8 : 7" class="empty">暂无设备</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="pager">
      <span>共 {{ total }} 条，第 {{ page + 1 }} / {{ totalPages }} 页</span>
      <button class="btn btn-sm" :disabled="page <= 0" @click="go(page - 1)">上一页</button>
      <button class="btn btn-sm" :disabled="page >= totalPages - 1" @click="go(page + 1)">下一页</button>
    </div>

    <div v-if="showForm" class="modal-mask" @click.self="showForm = false">
      <div class="modal">
        <div class="modal-header">
          <span>{{ editingId ? '编辑设备 #' + editingId : '新增设备' }}</span>
          <button class="btn-link" @click="showForm = false">关闭</button>
        </div>
        <div class="modal-body">
          <div v-if="formError" class="alert">{{ formError }}</div>
          <div class="form-item">
            <label>所属实验室</label>
            <select v-model="form.labId" class="input">
              <option value="">请选择实验室</option>
              <option v-for="l in labs" :key="l.id" :value="l.id">{{ l.name }}（{{ l.location }}）</option>
            </select>
          </div>
          <div class="form-item">
            <label>设备编号</label>
            <input v-model.trim="form.code" class="input" placeholder="如 EQ-AI-004" />
          </div>
          <div class="form-item">
            <label>设备名称</label>
            <input v-model.trim="form.name" class="input" placeholder="如 高性能计算终端" />
          </div>
          <div class="form-item">
            <label>设备型号</label>
            <input v-model.trim="form.model" class="input" placeholder="选填" />
          </div>
          <div v-if="editingId" class="form-item">
            <label>设备状态</label>
            <select v-model="form.status" class="input" :disabled="lockStatus">
              <option value="AVAILABLE">可用</option>
              <option value="MAINTENANCE">维修中</option>
            </select>
            <div v-if="lockStatus" class="hint">设备使用中时不能手工修改状态，归还后自动恢复为可用。</div>
          </div>
        </div>
        <div class="modal-footer">
          <button class="btn" @click="showForm = false">取消</button>
          <button class="btn btn-primary" @click="submitForm">保存</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { request } from '../api/http'
import { hasPerm } from '../store/auth'

const STATUS_TEXT = { AVAILABLE: '可用', IN_USE: '使用中', MAINTENANCE: '维修中' }

const records = ref([])
const total = ref(0)
const page = ref(0)
const size = ref(10)
const loading = ref(false)
const message = ref('')
const error = ref('')
const filters = reactive({ keyword: '', labId: '', status: '' })
const labs = ref([])

const showForm = ref(false)
const editingId = ref(null)
const form = reactive({ labId: '', code: '', name: '', model: '', status: 'AVAILABLE' })
const formError = ref('')
const lockStatus = ref(false)

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size.value)))

function statusClass(s) {
  return { AVAILABLE: 'tag-green', IN_USE: 'tag-purple', MAINTENANCE: 'tag-orange' }[s] || 'tag-gray'
}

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
    const data = await request('/equipments', {
      params: { page: page.value, size: size.value, keyword: filters.keyword, labId: filters.labId, status: filters.status }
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

async function loadLabs() {
  try {
    const data = await request('/labs', { params: { page: 0, size: 100 } })
    labs.value = data.records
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
  filters.labId = ''
  filters.status = ''
  search()
}

function openCreate() {
  editingId.value = null
  form.labId = ''
  form.code = ''
  form.name = ''
  form.model = ''
  form.status = 'AVAILABLE'
  lockStatus.value = false
  formError.value = ''
  showForm.value = true
}

function openEdit(e) {
  editingId.value = e.id
  form.labId = e.labId
  form.code = e.code
  form.name = e.name
  form.model = e.model || ''
  form.status = e.status === 'MAINTENANCE' ? 'MAINTENANCE' : 'AVAILABLE'
  lockStatus.value = e.status === 'IN_USE'
  formError.value = ''
  showForm.value = true
}

async function submitForm() {
  formError.value = ''
  if (!form.labId || !form.code || !form.name) {
    formError.value = '请填写所属实验室、设备编号和设备名称'
    return
  }
  const body = {
    labId: Number(form.labId),
    code: form.code,
    name: form.name,
    model: form.model,
    status: editingId.value && lockStatus.value ? null : form.status
  }
  try {
    if (editingId.value) {
      await request('/equipments/' + editingId.value, { method: 'PUT', body })
      flash('设备 #' + editingId.value + ' 修改成功')
    } else {
      const data = await request('/equipments', { method: 'POST', body })
      flash('设备 ' + data.code + ' 新增成功')
    }
    showForm.value = false
    load()
  } catch (e) {
    formError.value = e.message || '保存失败'
  }
}

async function doDelete(e) {
  if (!window.confirm('确认删除设备 ' + e.code + ' ' + e.name + '？')) return
  try {
    await request('/equipments/' + e.id, { method: 'DELETE' })
    flash('设备 ' + e.code + ' 已删除')
    load()
  } catch (err) {
    fail(err)
  }
}

onMounted(() => {
  loadLabs()
  load()
})
</script>
