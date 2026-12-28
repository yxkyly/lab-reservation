<template>
  <div class="card">
    <div v-if="message" class="alert success" style="margin-bottom: 12px">{{ message }}</div>
    <div v-if="error" class="alert" style="margin-bottom: 12px">{{ error }}</div>
    <div class="toolbar">
      <input v-model.trim="keyword" class="input" placeholder="实验室名称 / 位置" style="width: 220px" @keyup.enter="search" />
      <button class="btn btn-primary" @click="search">查询</button>
      <button class="btn" @click="resetFilters">重置</button>
      <div class="spacer"></div>
      <button v-if="hasPerm('lab:create')" class="btn btn-primary" @click="openCreate">+ 新增实验室</button>
    </div>

    <div class="table-wrap">
      <table class="table">
        <thead>
          <tr>
            <th>ID</th>
            <th>实验室名称</th>
            <th>位置</th>
            <th>可容纳人数</th>
            <th>简介</th>
            <th>创建时间</th>
            <th v-if="hasPerm('lab:update') || hasPerm('lab:delete')">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="l in records" :key="l.id">
            <td>{{ l.id }}</td>
            <td>{{ l.name }}</td>
            <td>{{ l.location }}</td>
            <td>{{ l.capacity }}</td>
            <td>{{ l.description || '—' }}</td>
            <td>{{ l.createdAt }}</td>
            <td v-if="hasPerm('lab:update') || hasPerm('lab:delete')">
              <div class="ops">
                <button v-if="hasPerm('lab:update')" class="btn btn-sm" @click="openEdit(l)">编辑</button>
                <button v-if="hasPerm('lab:delete')" class="btn btn-sm btn-danger" @click="doDelete(l)">删除</button>
              </div>
            </td>
          </tr>
          <tr v-if="!loading && !records.length">
            <td :colspan="hasPerm('lab:update') || hasPerm('lab:delete') ? 7 : 6" class="empty">暂无实验室</td>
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
          <span>{{ editingId ? '编辑实验室 #' + editingId : '新增实验室' }}</span>
          <button class="btn-link" @click="showForm = false">关闭</button>
        </div>
        <div class="modal-body">
          <div v-if="formError" class="alert">{{ formError }}</div>
          <div class="form-item">
            <label>实验室名称</label>
            <input v-model.trim="form.name" class="input" placeholder="如 工业互联网实验室" />
          </div>
          <div class="form-item">
            <label>所在位置</label>
            <input v-model.trim="form.location" class="input" placeholder="如 实训楼C401" />
          </div>
          <div class="form-item">
            <label>可容纳人数</label>
            <input v-model.number="form.capacity" type="number" min="1" max="500" class="input" />
          </div>
          <div class="form-item">
            <label>简介</label>
            <textarea v-model.trim="form.description" rows="3" class="input" placeholder="选填"></textarea>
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

const records = ref([])
const total = ref(0)
const page = ref(0)
const size = ref(10)
const loading = ref(false)
const keyword = ref('')
const message = ref('')
const error = ref('')

const showForm = ref(false)
const editingId = ref(null)
const form = reactive({ name: '', location: '', capacity: 30, description: '' })
const formError = ref('')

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
    const data = await request('/labs', { params: { page: page.value, size: size.value, keyword: keyword.value } })
    records.value = data.records
    total.value = data.total
    error.value = ''
  } catch (e) {
    fail(e)
  } finally {
    loading.value = false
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
  editingId.value = null
  form.name = ''
  form.location = ''
  form.capacity = 30
  form.description = ''
  formError.value = ''
  showForm.value = true
}

function openEdit(l) {
  editingId.value = l.id
  form.name = l.name
  form.location = l.location
  form.capacity = l.capacity
  form.description = l.description || ''
  formError.value = ''
  showForm.value = true
}

async function submitForm() {
  formError.value = ''
  if (!form.name || !form.location) {
    formError.value = '请填写实验室名称和所在位置'
    return
  }
  if (!form.capacity || form.capacity < 1) {
    formError.value = '可容纳人数必须大于 0'
    return
  }
  const body = { name: form.name, location: form.location, capacity: form.capacity, description: form.description }
  try {
    if (editingId.value) {
      await request('/labs/' + editingId.value, { method: 'PUT', body })
      flash('实验室 #' + editingId.value + ' 修改成功')
    } else {
      const data = await request('/labs', { method: 'POST', body })
      flash('实验室“' + data.name + '”新增成功')
    }
    showForm.value = false
    load()
  } catch (e) {
    formError.value = e.message || '保存失败'
  }
}

async function doDelete(l) {
  if (!window.confirm('确认删除实验室“' + l.name + '”？')) return
  try {
    await request('/labs/' + l.id, { method: 'DELETE' })
    flash('实验室“' + l.name + '”已删除')
    load()
  } catch (e) {
    fail(e)
  }
}

onMounted(load)
</script>
