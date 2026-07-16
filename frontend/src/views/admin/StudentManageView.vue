<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'

import {
  createStudent,
  deleteStudent,
  getStudentPage,
  resetStudentPassword,
  updateStudent,
  updateStudentStatus,
} from '@/api/adminStudent'
import type {
  StudentCreateForm,
  StudentQueryParams,
  StudentUpdateForm,
  StudentVO,
} from '@/types/adminStudent'
import { formatDateTime } from '@/utils/display'

type StudentDialogMode = 'create' | 'edit'

interface StudentEditorForm {
  username: string
  password: string
  realName: string
  studentNo: string
  phone: string
  email: string
  status: number
}

const DEFAULT_PASSWORD = '123456'

const rows = ref<StudentVO[]>([])
const loading = ref(false)
const searchLoading = ref(false)
const pagination = reactive({
  current: 1,
  size: 10,
  total: 0,
})
const query = reactive({
  username: '',
  realName: '',
  studentNo: '',
  status: '' as number | '',
})

const dialogVisible = ref(false)
const dialogMode = ref<StudentDialogMode>('create')
const dialogSubmitting = ref(false)
const editingStudentId = ref<string | null>(null)
const formRef = ref<FormInstance>()
const form = reactive<StudentEditorForm>({
  username: '',
  password: DEFAULT_PASSWORD,
  realName: '',
  studentNo: '',
  phone: '',
  email: '',
  status: 1,
})

const statusChangingId = ref<string | null>(null)
const resetPasswordId = ref<string | null>(null)
const deletingId = ref<string | null>(null)

const dialogTitle = computed(() => (dialogMode.value === 'create' ? '新增学生' : '编辑学生'))
const isCreateMode = computed(() => dialogMode.value === 'create')

const rules: FormRules<StudentEditorForm> = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  email: [
    {
      validator: (_rule, value, callback) => {
        const email = String(value || '').trim()
        if (!email) {
          callback()
          return
        }
        const valid = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)
        callback(valid ? undefined : new Error('请输入正确的邮箱地址'))
      },
      trigger: 'blur',
    },
  ],
}

function normalizePageNumber(value: number | string | undefined, fallback: number) {
  const parsed = typeof value === 'string' ? Number(value) : value
  return typeof parsed === 'number' && Number.isFinite(parsed) && parsed > 0 ? parsed : fallback
}

function normalizeTotal(value: number | string | undefined) {
  const parsed = typeof value === 'string' ? Number(value) : value
  return typeof parsed === 'number' && Number.isFinite(parsed) && parsed >= 0 ? parsed : 0
}

function statusLabel(status?: number) {
  if (status === 1) {
    return '启用'
  }
  if (status === 0) {
    return '禁用'
  }
  return '未知'
}

function statusTagType(status?: number) {
  if (status === 1) {
    return 'success'
  }
  if (status === 0) {
    return 'danger'
  }
  return 'info'
}

function clearEditorForm() {
  form.username = ''
  form.password = DEFAULT_PASSWORD
  form.realName = ''
  form.studentNo = ''
  form.phone = ''
  form.email = ''
  form.status = 1
  editingStudentId.value = null
}

function openCreateDialog() {
  dialogMode.value = 'create'
  clearEditorForm()
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function openEditDialog(row: StudentVO) {
  dialogMode.value = 'edit'
  editingStudentId.value = row.id
  form.username = row.username
  form.password = ''
  form.realName = row.realName || ''
  form.studentNo = row.studentNo || ''
  form.phone = row.phone || ''
  form.email = row.email || ''
  form.status = row.status ?? 1
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function buildQueryParams(): StudentQueryParams {
  return {
    current: pagination.current,
    size: pagination.size,
    username: query.username || undefined,
    realName: query.realName || undefined,
    studentNo: query.studentNo || undefined,
    status: query.status,
  }
}

async function fetchList() {
  loading.value = true
  try {
    const result = await getStudentPage(buildQueryParams())
    rows.value = result.records || []
    pagination.total = normalizeTotal(result.total)
    pagination.current = normalizePageNumber(result.current, pagination.current)
    pagination.size = normalizePageNumber(result.size, pagination.size)
  } finally {
    loading.value = false
  }
}

async function handleSearch() {
  pagination.current = 1
  searchLoading.value = true
  try {
    await fetchList()
  } finally {
    searchLoading.value = false
  }
}

async function handleReset() {
  query.username = ''
  query.realName = ''
  query.studentNo = ''
  query.status = ''
  pagination.current = 1
  searchLoading.value = true
  try {
    await fetchList()
  } finally {
    searchLoading.value = false
  }
}

function handleRefresh() {
  fetchList()
}

function handleCurrentChange(current: number) {
  pagination.current = current
  fetchList()
}

function handleSizeChange(size: number) {
  pagination.size = size
  pagination.current = 1
  fetchList()
}

function buildCreatePayload(): StudentCreateForm {
  return {
    username: form.username.trim(),
    password: form.password.trim() || DEFAULT_PASSWORD,
    realName: form.realName.trim(),
    studentNo: form.studentNo.trim() || undefined,
    phone: form.phone.trim() || undefined,
    email: form.email.trim() || undefined,
    status: form.status,
  }
}

function buildUpdatePayload(): StudentUpdateForm {
  return {
    realName: form.realName.trim(),
    studentNo: form.studentNo.trim() || undefined,
    phone: form.phone.trim() || undefined,
    email: form.email.trim() || undefined,
    status: form.status,
  }
}

async function submitForm() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }

  dialogSubmitting.value = true
  try {
    if (isCreateMode.value) {
      await createStudent(buildCreatePayload())
      ElMessage.success('新增成功，初始密码为 123456')
      dialogVisible.value = false
      clearEditorForm()
      pagination.current = 1
      await fetchList()
      return
    }

    if (!editingStudentId.value) {
      ElMessage.warning('学生 ID 缺失，无法保存')
      return
    }

    await updateStudent(editingStudentId.value, buildUpdatePayload())
    ElMessage.success('保存成功')
    dialogVisible.value = false
    await fetchList()
  } finally {
    dialogSubmitting.value = false
  }
}

async function handleStatusChange(row: StudentVO) {
  const studentId = row.id
  const nextStatus = row.status === 1 ? 0 : 1
  const confirmed = await ElMessageBox.confirm(
    nextStatus === 0
      ? '确认禁用该学生账号吗？禁用后该学生将不能登录。'
      : '确认启用该学生账号吗？',
    nextStatus === 0 ? '禁用确认' : '启用确认',
    {
      type: 'warning',
      confirmButtonText: nextStatus === 0 ? '禁用' : '启用',
      cancelButtonText: '取消',
    },
  ).catch(() => false)

  if (!confirmed) {
    return
  }

  statusChangingId.value = studentId
  try {
    await updateStudentStatus(studentId, nextStatus)
    ElMessage.success(nextStatus === 0 ? '禁用成功' : '启用成功')
    await fetchList()
  } finally {
    statusChangingId.value = null
  }
}

async function handleResetPassword(row: StudentVO) {
  const confirmed = await ElMessageBox.confirm('确认将该学生密码重置为 123456 吗？', '重置密码', {
    type: 'warning',
    confirmButtonText: '重置',
    cancelButtonText: '取消',
  }).catch(() => false)

  if (!confirmed) {
    return
  }

  resetPasswordId.value = row.id
  try {
    await resetStudentPassword(row.id)
    ElMessage.success('密码已重置为 123456')
    await fetchList()
  } finally {
    resetPasswordId.value = null
  }
}

async function handleDelete(row: StudentVO) {
  const confirmed = await ElMessageBox.confirm(
    '确认删除该学生账号吗？如果该学生已有考试记录，系统将保留历史记录。',
    '删除确认',
    {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    },
  ).catch(() => false)

  if (!confirmed) {
    return
  }

  deletingId.value = row.id
  try {
    await deleteStudent(row.id)
    ElMessage.success('删除成功')
    if (rows.value.length === 1 && pagination.current > 1) {
      pagination.current -= 1
    }
    await fetchList()
  } finally {
    deletingId.value = null
  }
}

onMounted(fetchList)
</script>

<template>
  <section class="student-page">
    <div class="panel query-panel">
      <el-form :inline="true" :model="query" class="query-form">
        <el-form-item label="学生姓名">
          <el-input v-model="query.realName" clearable placeholder="请输入学生姓名" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="用户名">
          <el-input v-model="query.username" clearable placeholder="请输入用户名" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="学号">
          <el-input v-model="query.studentNo" clearable placeholder="请输入学号" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable placeholder="全部">
            <el-option label="启用" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="searchLoading" :disabled="searchLoading" @click="handleSearch">
            查询
          </el-button>
          <el-button :disabled="searchLoading" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="toolbar">
      <el-button type="primary" @click="openCreateDialog">新增学生</el-button>
      <el-button @click="handleRefresh">刷新</el-button>
    </div>

    <div class="panel table-panel">
      <div class="table-scroll">
        <el-table v-loading="loading" :data="rows" border table-layout="fixed" empty-text="暂无数据">
          <el-table-column prop="id" label="用户ID" width="190" show-overflow-tooltip />
          <el-table-column prop="username" label="用户名" min-width="150" show-overflow-tooltip />
          <el-table-column prop="realName" label="姓名" min-width="140" show-overflow-tooltip />
          <el-table-column prop="studentNo" label="学号" min-width="150" show-overflow-tooltip />
          <el-table-column prop="phone" label="手机号" min-width="150" show-overflow-tooltip />
          <el-table-column prop="email" label="邮箱" min-width="220" show-overflow-tooltip />
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <el-tag :type="statusTagType(row.status)">{{ statusLabel(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="创建时间" width="180" show-overflow-tooltip>
            <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" fixed="right" width="330">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEditDialog(row)">编辑</el-button>
              <el-button
                link
                :type="row.status === 1 ? 'warning' : 'success'"
                :loading="statusChangingId === row.id"
                :disabled="statusChangingId === row.id"
                @click="handleStatusChange(row)"
              >
                {{ row.status === 1 ? '禁用' : '启用' }}
              </el-button>
              <el-button
                link
                type="primary"
                :loading="resetPasswordId === row.id"
                :disabled="resetPasswordId === row.id"
                @click="handleResetPassword(row)"
              >
                重置密码
              </el-button>
              <el-button
                link
                type="danger"
                :loading="deletingId === row.id"
                :disabled="deletingId === row.id"
                @click="handleDelete(row)"
              >
                删除
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="pagination.current"
          v-model:page-size="pagination.size"
          background
          layout="total, sizes, prev, pager, next, jumper"
          :page-sizes="[10, 20, 50, 100]"
          :total="pagination.total"
          @current-change="handleCurrentChange"
          @size-change="handleSizeChange"
        />
      </div>
    </div>
  </section>

  <el-dialog v-model="dialogVisible" :title="dialogTitle" width="760px" destroy-on-close>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="用户名" prop="username">
        <el-input v-model="form.username" :disabled="!isCreateMode" placeholder="请输入用户名" />
      </el-form-item>
      <el-form-item v-if="isCreateMode" label="初始密码">
        <el-input v-model="form.password" placeholder="不填默认 123456" show-password type="password" />
      </el-form-item>
      <el-form-item label="姓名" prop="realName">
        <el-input v-model="form.realName" placeholder="请输入姓名" />
      </el-form-item>
      <el-form-item label="学号">
        <el-input v-model="form.studentNo" placeholder="请输入学号" />
      </el-form-item>
      <el-form-item label="手机号">
        <el-input v-model="form.phone" placeholder="请输入手机号" />
      </el-form-item>
      <el-form-item label="邮箱" prop="email">
        <el-input v-model="form.email" placeholder="请输入邮箱" />
      </el-form-item>
      <el-form-item label="状态">
        <el-radio-group v-model="form.status">
          <el-radio :label="1">启用</el-radio>
          <el-radio :label="0">禁用</el-radio>
        </el-radio-group>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button :disabled="dialogSubmitting" @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="dialogSubmitting" :disabled="dialogSubmitting" @click="submitForm">
        保存
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.student-page {
  display: grid;
  gap: 18px;
  overflow-x: hidden;
}

.panel {
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #fff;
}

.query-panel {
  padding: 20px 20px 2px;
}

.query-form {
  display: flex;
  flex-wrap: wrap;
}

.toolbar {
  display: flex;
  gap: 12px;
}

.table-panel {
  padding: 20px;
  overflow: hidden;
}

.table-scroll {
  width: 100%;
  overflow-x: auto;
  overflow-y: hidden;
}

.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
  overflow-x: auto;
}
</style>
