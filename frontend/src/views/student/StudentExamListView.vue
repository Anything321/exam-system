<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'

import { getStudentExamPage, startStudentExam } from '@/api/studentExam'
import type { ExamStatus } from '@/types/exam'
import type { StudentExamItem } from '@/types/studentExam'
import { formatDateTime, formatExamStatus } from '@/utils/display'

const router = useRouter()

const loading = ref(false)
const startingExamId = ref<string | null>(null)
const rows = ref<StudentExamItem[]>([])
const query = reactive({
  examName: '',
})
const pagination = reactive({
  current: 1,
  size: 10,
  total: 0,
})

function resolveExamId(item: StudentExamItem) {
  return item.examId || item.id || ''
}

function labelStatus(status: ExamStatus) {
  return formatExamStatus(status)
}

function normalizePageNumber(value: number | string | undefined, fallback: number) {
  const parsed = typeof value === 'string' ? Number(value) : value
  return typeof parsed === 'number' && Number.isFinite(parsed) && parsed > 0 ? parsed : fallback
}

function normalizeTotal(value: number | string | undefined) {
  const parsed = typeof value === 'string' ? Number(value) : value
  return typeof parsed === 'number' && Number.isFinite(parsed) && parsed >= 0 ? parsed : 0
}

async function fetchList() {
  loading.value = true
  try {
    const result = await getStudentExamPage({
      pageNum: pagination.current,
      pageSize: pagination.size,
      examName: query.examName || undefined,
    })
    rows.value = result.records || []
    pagination.total = normalizeTotal(result.total)
    pagination.current = normalizePageNumber(result.current ?? result.pageNum, pagination.current)
    pagination.size = normalizePageNumber(result.size ?? result.pageSize, pagination.size)
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.current = 1
  fetchList()
}

function handleReset() {
  query.examName = ''
  pagination.current = 1
  fetchList()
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

function resolveRecordId(result: {
  recordId?: string
  id?: string
  record?: { recordId?: string; id?: string }
}) {
  return result.recordId || result.id || result.record?.recordId || result.record?.id || ''
}

async function handleStartExam(row: StudentExamItem) {
  const examId = resolveExamId(row)
  if (!examId) {
    ElMessage.warning('考试 ID 缺失，无法开始考试')
    return
  }

  const confirmed = await ElMessageBox.confirm(`确认开始考试「${row.examName}」吗？`, '开始考试', {
    type: 'warning',
    confirmButtonText: '开始',
    cancelButtonText: '取消',
  }).catch(() => false)

  if (!confirmed) {
    return
  }

  startingExamId.value = examId
  try {
    const result = await startStudentExam(examId)
    const recordId = resolveRecordId(result)
    if (!recordId) {
      ElMessage.error('后端未返回考试记录 ID')
      return
    }
    await router.push(`/student/exams/records/${recordId}/paper`)
  } finally {
    startingExamId.value = null
  }
}

onMounted(fetchList)
</script>

<template>
  <section class="student-exam-page">
    <div class="panel query-panel">
      <el-form :inline="true" :model="query" class="query-form">
        <el-form-item label="考试名称">
          <el-input v-model="query.examName" clearable placeholder="请输入考试名称关键字" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="toolbar">
      <el-button @click="handleRefresh">刷新</el-button>
    </div>

    <div class="panel table-panel">
      <el-table v-loading="loading" :data="rows" border empty-text="暂无可参加考试">
        <el-table-column label="考试ID" width="190" show-overflow-tooltip>
          <template #default="{ row }">{{ resolveExamId(row) || '-' }}</template>
        </el-table-column>
        <el-table-column prop="examName" label="考试名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="description" label="描述" min-width="180" show-overflow-tooltip />
        <el-table-column label="开始时间" width="180">
          <template #default="{ row }">{{ formatDateTime(row.startTime) }}</template>
        </el-table-column>
        <el-table-column label="结束时间" width="180">
          <template #default="{ row }">{{ formatDateTime(row.endTime) }}</template>
        </el-table-column>
        <el-table-column prop="durationMinutes" label="考试时长" width="110" />
        <el-table-column prop="passScore" label="及格分" width="100" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag v-if="row.status === 'PUBLISHED'" type="success">{{ labelStatus(row.status) }}</el-tag>
            <el-tag v-else-if="row.status === 'FINISHED' || row.status === 'ENDED'" type="warning">{{ labelStatus(row.status) }}</el-tag>
            <el-tag v-else type="info">{{ labelStatus(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="140">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'PUBLISHED'"
              link
              type="primary"
              :loading="startingExamId === resolveExamId(row)"
              :disabled="startingExamId === resolveExamId(row)"
              @click="handleStartExam(row)"
            >
              开始考试
            </el-button>
          </template>
        </el-table-column>
      </el-table>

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
</template>

<style scoped>
.student-exam-page {
  display: grid;
  gap: 18px;
}

.panel {
  border: 1px solid #d1fae5;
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
}

.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
  overflow-x: auto;
}
</style>
