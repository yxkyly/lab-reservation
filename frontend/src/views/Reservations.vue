<template>
  <div class="card">
    <div v-if="message" class="alert success" style="margin-bottom: 12px">{{ message }}</div>
    <div v-if="error" class="alert" style="margin-bottom: 12px">{{ error }}</div>
    <div class="toolbar">
      <select v-model="filters.status" class="input" @change="search">
        <option value="">全部状态</option>
        <option v-for="(text, key) in STATUS" :key="key" :value="key">{{ text }}</option>
      </select>
      <input v-model.trim="filters.keyword" class="input" placeholder="搜索用途 / 设备 / 申请人" style="width: 220px" @keyup.enter="search" />
      <button class="btn btn-primary" @click="search">查询</button>
      <button class="btn" @click="resetFilters">重置</button>
      <div class="spacer"></div>
      <button v-if="hasPerm('reservation:create')" class="btn btn-primary" @click="openCreate">+ 提交预约</button>
    </div>

    <div class="table-wrap">
      <table class="table">
        <thead>
          <tr>
            <th>ID</th>
            <th>设备</th>
            <th>实验室</th>
            <th>申请人</th>
            <th>使用时间</th>
            <th>用途</th>
            <th>状态</th>
            <th>审核意见</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="r in records" :key="r.id">
            <td>{{ r.id }}</td>
            <td>
              <div>{{ r.equipmentName }}</div>
              <div class="hint">{{ r.equipmentCode }}</div>
            </td>
            <td>{{ r.labName }}</td>
            <td>
              <div>{{ r.nickname || r.username }}</div>
              <div class="hint">{{ r.username }}</div>
            </td>
            <td style="white-space: nowrap">
              <div>{{ short(r.startTime) }}</div>
              <div class="hint">~ {{ short(r.endTime) }}</div>
            </td>
            <td>{{ r.purpose }}</td>
            <td><span class="tag" :class="statusClass(r.status)">{{ r.statusText }}</span></td>
            <td>
              <template v-if="r.reviewerName">
                <div>{{ r.reviewComment || '—' }}</div>
                <div class="hint">{{ r.reviewerName }} · {{ short(r.reviewTime) }}</div>
              </template>
              <span v-else class="hint">—</span>
            </td>
            <td>
              <div class="ops">
                <template v-if="hasPerm('reservation:audit') && r.status === 'PENDING'">
                  <button class="btn btn-sm btn-success" @click="openAudit(r, true)">通过</button>
                  <button class="btn btn-sm btn-danger" @click="openAudit(r, false)">驳回</button>
                </template>
                <button v-if="hasPerm('reservation:use') && r.status === 'APPROVED'" class="btn btn-sm btn-primary" @click="doUse(r)">领用</button>
                <button v-if="hasPerm('reservation:complete') && r.status === 'IN_USE'" class="btn btn-sm btn-primary" @click="doComplete(r)">归还</button>
                <button v-if="isOwner(r) && hasPerm('reservation:update') && r.status === 'PENDING'" class="btn btn-sm" @click="openEdit(r)">编辑</button>
                <button v-if="isOwner(r) && hasPerm('reservation:cancel') && ['PENDING', 'APPROVED'].includes(r.status)" class="btn btn-sm" @click="doCancel(r)">取消</button>
                <button v-if="isOwner(r) && hasPerm('reservation:delete') && r.status === 'PENDING'" class="btn btn-sm btn-danger" @click="doDelete(r)">删除</button>
                <span
                  v-if="!canOperate(r)"
                  class="hint"
                >—</span>
              </div>
            </td>
          </tr>
          <tr v-if="!loading && !records.length">
            <td colspan="9" class="empty">暂无预约单</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="pager">
      <span>共 {{ total }} 条，第 {{ page + 1 }} / {{ totalPages }} 页</span>
      <button class="btn btn-sm" :disabled="page <= 0" @click="go(page - 1)">上一页</button>
      <button class="btn btn-sm" :disabled="page >= totalPages - 1" @click="go(page + 1)">下一页</button>
    </div>

    <!-- 新增 / 编辑预约 -->
    <div v-if="showForm" class="modal-mask" @click.self="showForm = false">
      <div class="modal">
        <div class="modal-header">
          <span>{{ editingId ? '编辑预约单 #' + editingId : '提交预约申请' }}</span>
          <button class="btn-link" @click="showForm = false">关闭</button>
        </div>
        <div class="modal-body">
          <div v-if="formError" class="alert">{{ formError }}</div>
          <div class="form-item">
            <label>预约设备</label>
            <select v-model="form.equipmentId" class="input">
              <option value="">请选择设备</option>
              <option v-for="e in equipmentOptions" :key="e.id" :value="e.id" :disabled="e.status === 'MAINTENANCE'">
                {{ e.code }} {{ e.name }}（{{ labName(e.labId) }} · {{ EQUIP_TEXT[e.status] || e.status }}）
              </option>
            </select>
          </div>
          <div class="form-item">
            <label>开始时间</label>
            <input v-model="form.startTime" type="datetime-local" class="input" />
          </div>
          <div class="form-item">
            <label>结束时间</label>
            <input v-model="form.endTime" type="datetime-local" class="input" />
          </div>
          <div class="form-item">
            <label>使用用途</label>
            <textarea v-model.trim="form.purpose" rows="3" class="input" placeholder="请填写实验内容或用途"></textarea>
          </div>
          <div class="hint">同一设备在相同时间段内不能有重复的有效预约；维修中的设备不可预约。</div>
        </div>
        <div class="modal-footer">
          <button class="btn" @click="showForm = false">取消</button>
          <button class="btn btn-primary" @click="submitForm">{{ editingId ? '保存修改' : '提交申请' }}</button>
        </div>
      </div>
    </div>

    <!-- 审核弹窗 -->
    <div v-if="showAudit" class="modal-mask" @click.self="showAudit = false">
      <div class="modal">
        <div class="modal-header">
          <span>审核预约单 #{{ auditTarget?.id }}（{{ auditForm.approved ? '通过' : '驳回' }}）</span>
          <button class="btn-link" @click="showAudit = false">关闭</button>
        </div>
        <div class="modal-body">
          <div v-if="auditError" class="alert">{{ auditError }}</div>
          <div class="kv"><div class="k">申请人</div><div>{{ auditTarget?.nickname }}（{{ auditTarget?.username }}）</div></div>
          <div class="kv"><div class="k">设备</div><div>{{ auditTarget?.equipmentName }}（{{ auditTarget?.equipmentCode }}）</div></div>
          <div class="kv"><div class="k">时间</div><div>{{ auditTarget?.startTime }} ~ {{ auditTarget?.endTime }}</div></div>
          <div class="kv"><div class="k">用途</div><div>{{ auditTarget?.purpose }}</div></div>
          <div class="form-item" style="margin-top: 14px">
            <label>审核意见（选填）</label>
            <textarea v-model.trim="auditForm.comment" rows="3" class="input" placeholder="请输入审核意见"></textarea>
          </div>
        </div>
        <div class="modal-footer">
          <button class="btn" @click="showAudit = false">取消</button>
          <button class="btn" :class="auditForm.approved ? 'btn-success' : 'btn-danger'" @click="submitAudit">确定{{ auditForm.approved ? '通过' : '驳回' }}</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { request } from '../api/http'
import { auth, hasPerm } from '../store/auth'

const STATUS = {
  PENDING: '待审核',
  APPROVED: '已通过',
  REJECTED: '已驳回',
  IN_USE: '使用中',
  COMPLETED: '已完成',
  CANCELLED: '已取消'
}

const EQUIP_TEXT = { AVAILABLE: '可用', IN_USE: '使用中', MAINTENANCE: '维修中' }

const records = ref([])
const total = ref(0)
const page = ref(0)
const size = ref(10)
const loading = ref(false)
const message = ref('')
const error = ref('')
const filters = reactive({ status: '', keyword: '' })

const equipmentOptions = ref([])
const labs = ref([])

const showForm = ref(false)
const editingId = ref(null)
const form = reactive({ equipmentId: '', startTime: '', endTime: '', purpose: '' })
const formError = ref('')

const showAudit = ref(false)
const auditTarget = ref(null)
const auditForm = reactive({ approved: true, comment: '' })
const auditError = ref('')

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size.value)))

function statusClass(status) {
  return {
    PENDING: 'tag-orange',
    APPROVED: 'tag-blue',
    REJECTED: 'tag-red',
    IN_USE: 'tag-purple',
    COMPLETED: 'tag-green',
    CANCELLED: 'tag-gray'
  }[status] || 'tag-gray'
}

function short(time) {
  return time ? String(time).slice(5, 16) : ''
}

function isOwner(r) {
  return auth.user && r.userId === auth.user.id
}

function canOperate(r) {
  const owner = isOwner(r)
  return (
    (hasPerm('reservation:audit') && r.status === 'PENDING') ||
    (hasPerm('reservation:use') && r.status === 'APPROVED') ||
    (hasPerm('reservation:complete') && r.status === 'IN_USE') ||
    (owner && hasPerm('reservation:update') && r.status === 'PENDING') ||
    (owner && hasPerm('reservation:cancel') && ['PENDING', 'APPROVED'].includes(r.status)) ||
    (owner && hasPerm('reservation:delete') && r.status === 'PENDING')
  )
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
    const data = await request('/reservations', {
      params: { page: page.value, size: size.value, status: filters.status, keyword: filters.keyword }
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

function go(p) {
  page.value = p
  load()
}

function search() {
  page.value = 0
  load()
}

function resetFilters() {
  filters.status = ''
  filters.keyword = ''
  search()
}

async function loadRefData() {
  try {
    const [eq, lb] = await Promise.all([
      request('/equipments', { params: { page: 0, size: 100 } }),
      request('/labs', { params: { page: 0, size: 100 } })
    ])
    equipmentOptions.value = eq.records
    labs.value = lb.records
  } catch (e) {
    fail(e)
  }
}

function labName(id) {
  const lab = labs.value.find((l) => l.id === id)
  return lab ? lab.name : ''
}

function toInputTime(t) {
  return t ? String(t).replace(' ', 'T').slice(0, 16) : ''
}

function toApiTime(v) {
  if (!v) return v
  const s = v.replace('T', ' ')
  return s.length === 16 ? s + ':00' : s
}

function openCreate() {
  editingId.value = null
  form.equipmentId = ''
  form.startTime = ''
  form.endTime = ''
  form.purpose = ''
  formError.value = ''
  loadRefData()
  showForm.value = true
}

function openEdit(r) {
  editingId.value = r.id
  form.equipmentId = r.equipmentId
  form.startTime = toInputTime(r.startTime)
  form.endTime = toInputTime(r.endTime)
  form.purpose = r.purpose
  formError.value = ''
  loadRefData()
  showForm.value = true
}

async function submitForm() {
  formError.value = ''
  if (!form.equipmentId || !form.startTime || !form.endTime || !form.purpose) {
    formError.value = '请完整填写设备、开始时间、结束时间和用途'
    return
  }
  const body = {
    equipmentId: Number(form.equipmentId),
    startTime: toApiTime(form.startTime),
    endTime: toApiTime(form.endTime),
    purpose: form.purpose
  }
  try {
    if (editingId.value) {
      await request('/reservations/' + editingId.value, { method: 'PUT', body })
      flash('预约单 #' + editingId.value + ' 修改成功')
    } else {
      const data = await request('/reservations', { method: 'POST', body })
      flash('预约提交成功，预约单号 #' + data.id + '，等待实验室老师审核')
    }
    showForm.value = false
    load()
  } catch (e) {
    formError.value = e.message || '提交失败'
  }
}

function openAudit(r, approved) {
  auditTarget.value = r
  auditForm.approved = approved
  auditForm.comment = ''
  auditError.value = ''
  showAudit.value = true
}

async function submitAudit() {
  auditError.value = ''
  try {
    await request('/reservations/' + auditTarget.value.id + '/audit', {
      method: 'POST',
      body: { approved: auditForm.approved, comment: auditForm.comment }
    })
    showAudit.value = false
    flash('预约单 #' + auditTarget.value.id + ' 已' + (auditForm.approved ? '通过' : '驳回'))
    load()
  } catch (e) {
    auditError.value = e.message || '审核失败'
  }
}

async function doUse(r) {
  if (!window.confirm('确认为预约单 #' + r.id + ' 办理设备领用？')) return
  try {
    await request('/reservations/' + r.id + '/use', { method: 'POST' })
    flash('预约单 #' + r.id + ' 已办理领用，状态变为使用中')
    load()
  } catch (e) {
    fail(e)
  }
}

async function doComplete(r) {
  if (!window.confirm('确认为预约单 #' + r.id + ' 办理设备归还？')) return
  try {
    await request('/reservations/' + r.id + '/complete', { method: 'POST' })
    flash('预约单 #' + r.id + ' 已办理归还，设备恢复可用')
    load()
  } catch (e) {
    fail(e)
  }
}

async function doCancel(r) {
  if (!window.confirm('确认取消预约单 #' + r.id + '？')) return
  try {
    await request('/reservations/' + r.id + '/cancel', { method: 'POST' })
    flash('预约单 #' + r.id + ' 已取消')
    load()
  } catch (e) {
    fail(e)
  }
}

async function doDelete(r) {
  if (!window.confirm('确认删除预约单 #' + r.id + '？删除后不可恢复')) return
  try {
    await request('/reservations/' + r.id, { method: 'DELETE' })
    flash('预约单 #' + r.id + ' 已删除')
    load()
  } catch (e) {
    fail(e)
  }
}

onMounted(load)
</script>
