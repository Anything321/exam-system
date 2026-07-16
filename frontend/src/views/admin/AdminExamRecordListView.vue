<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

import { getAdminExamRecordDetail, getAdminExamRecordPage } from '@/api/adminExamRecord'
import type {
  AdminExamRecordCorrectFlag,
  AdminExamRecordDetail,
  AdminExamRecordItem,
  AdminExamRecordQuestion,
} from '@/types/adminExamRecord'
import type { QuestionType } from '@/types/question'
import { formatDateTime, formatQuestionType, formatRecordStatus } from '@/utils/display'

const route = useRoute()
const router = useRouter()

const statusOptions = [
  { label: '进行中', value: 'DOING' },
  { label: '已提交', value: 'SUBMITTED' },
]

const loading = ref(false)
const rows = ref<AdminExamRecordItem[]>([])
const query = reactive({
  studentName: '',
  username: '',
  status: '',
})
const pagination = reactive({
  current: 1,
  size: 10,
  total: 0,
})

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<AdminExamRecordDetail | null>(null)

const examId = computed(() => {
  const value = route.params.examId
  return Array.isArray(value) ? value[0] || '' : value || ''
})

const detailQuestions = computed(() => {
  if (!detail.value) {
    return []
  }

  const candidates = [detail.value.questions, detail.value.recordQuestions, detail.value.details]
  const populated = candidates.find((items) => Array.isArray(items) && items.length > 0)
  if (populated) {
    return populated
  }

  return candidates.find((items) => Array.isArray(items)) || []
})

const orderedDetailQuestions = computed(() =>
  [...detailQuestions.value].sort((left, right) => (left.sortNo || 0) - (right.sortNo || 0)),
)

const currentPageStats = computed(() => {
  const scoreValues = rows.value
    .map((item) => {
      const score = typeof item.totalScore === 'number' ? item.totalScore : Number(item.totalScore)
      return Number.isFinite(score) ? score : null
    })
    .filter((score): score is number => score !== null)

  const submittedCount = rows.value.filter((item) => item.status === 'SUBMITTED').length
  const doingCount = rows.value.filter((item) => item.status === 'DOING').length
  const passedCount = rows.value.filter((item) => item.passed === true).length
  const failedCount = rows.value.filter((item) => item.passed === false).length
  const scoreTotal = scoreValues.reduce((sum, score) => sum + score, 0)
  const averageScore = scoreValues.length ? scoreTotal / scoreValues.length : null
  const maxScore = scoreValues.length ? Math.max(...scoreValues) : null
  const minScore = scoreValues.length ? Math.min(...scoreValues) : null
  const passRate = submittedCount ? (passedCount / submittedCount) * 100 : 0

  return {
    totalRecords: pagination.total,
    submittedCount,
    doingCount,
    passedCount,
    failedCount,
    averageScore,
    maxScore,
    minScore,
    passRate,
  }
})

function resolveRecordId(item: AdminExamRecordItem | AdminExamRecordDetail) {
  return item.recordId || item.id || ''
}

function normalizePageNumber(value: number | string | undefined, fallback: number) {
  const parsed = typeof value === 'string' ? Number(value) : value
  return typeof parsed === 'number' && Number.isFinite(parsed) && parsed > 0 ? parsed : fallback
}

function normalizeTotal(value: number | string | undefined) {
  const parsed = typeof value === 'string' ? Number(value) : value
  return typeof parsed === 'number' && Number.isFinite(parsed) && parsed >= 0 ? parsed : 0
}

function formatScore(value: number | null) {
  return value === null ? '-' : value.toFixed(1)
}

function formatPassRate(value: number) {
  return `${value.toFixed(1)}%`
}

function passedTagType(passed?: boolean) {
  if (passed === true) {
    return 'success'
  }
  if (passed === false) {
    return 'danger'
  }
  return 'info'
}

function passedLabel(passed?: boolean) {
  if (passed === true) {
    return '通过'
  }
  if (passed === false) {
    return '未通过'
  }
  return '-'
}

function studentDisplayName(item: AdminExamRecordItem | AdminExamRecordDetail) {
  return item.studentName || item.username || item.studentId || '-'
}

function isCorrect(flag?: AdminExamRecordCorrectFlag) {
  return flag === true || flag === 1
}

function correctTagType(flag?: AdminExamRecordCorrectFlag) {
  if (flag === undefined || flag === null) {
    return 'info'
  }
  return isCorrect(flag) ? 'success' : 'danger'
}

function correctLabel(flag?: AdminExamRecordCorrectFlag) {
  if (flag === undefined || flag === null) {
    return '待判分'
  }
  return isCorrect(flag) ? '正确' : '错误'
}

function studentAnswerLabel(answer?: string) {
  return answer?.trim() ? answer : '未作答'
}

function sortOptions(question: AdminExamRecordQuestion) {
  return [...(question.options || [])].sort((left, right) => left.sortNo - right.sortNo)
}

async function fetchList() {
  if (!examId.value) {
    ElMessage.error('考试 ID 缺失')
    return
  }

  loading.value = true
  try {
    const result = await getAdminExamRecordPage(examId.value, {
      pageNum: pagination.current,
      pageSize: pagination.size,
      studentName: query.studentName || undefined,
      username: query.username || undefined,
      status: query.status || undefined,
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
  query.studentName = ''
  query.username = ''
  query.status = ''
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

function handleBackToExams() {
  router.push('/admin/exams')
}

async function openDetail(row: AdminExamRecordItem) {
  const recordId = resolveRecordId(row)
  if (!recordId) {
    ElMessage.warning('考试记录 ID 缺失，无法查看详情')
    return
  }

  detailVisible.value = true
  detailLoading.value = true
  try {
    detail.value = await getAdminExamRecordDetail(recordId)
  } finally {
    detailLoading.value = false
  }
}

onMounted(fetchList)
</script>

<template>
  <section class="record-page">
    <div class="toolbar">
      <el-button @click="handleBackToExams">返回考试管理</el-button>
      <el-button @click="handleRefresh">刷新</el-button>
    </div>

    <div class="panel query-panel">
      <el-form :inline="true" :model="query" class="query-form">
        <el-form-item label="学生姓名">
          <el-input v-model="query.studentName" clearable placeholder="请输入学生姓名" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="用户名">
          <el-input v-model="query.username" clearable placeholder="请输入用户名" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable placeholder="请选择状态">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="stats-section">
      <div class="stats-caption">当前页统计</div>
      <el-row :gutter="16">
        <el-col :xs="24" :sm="12" :md="8" :lg="6">
          <el-card shadow="never" class="stat-card">
            <span>总记录数</span>
            <strong>{{ currentPageStats.totalRecords }}</strong>
          </el-card>
        </el-col>
        <el-col :xs="24" :sm="12" :md="8" :lg="6">
          <el-card shadow="never" class="stat-card">
            <span>已提交人数</span>
            <strong>{{ currentPageStats.submittedCount }}</strong>
          </el-card>
        </el-col>
        <el-col :xs="24" :sm="12" :md="8" :lg="6">
          <el-card shadow="never" class="stat-card">
            <span>进行中人数</span>
            <strong>{{ currentPageStats.doingCount }}</strong>
          </el-card>
        </el-col>
        <el-col :xs="24" :sm="12" :md="8" :lg="6">
          <el-card shadow="never" class="stat-card">
            <span>通过率</span>
            <strong>{{ formatPassRate(currentPageStats.passRate) }}</strong>
          </el-card>
        </el-col>
        <el-col :xs="24" :sm="12" :md="8" :lg="6">
          <el-card shadow="never" class="stat-card">
            <span>通过人数</span>
            <strong>{{ currentPageStats.passedCount }}</strong>
          </el-card>
        </el-col>
        <el-col :xs="24" :sm="12" :md="8" :lg="6">
          <el-card shadow="never" class="stat-card">
            <span>未通过人数</span>
            <strong>{{ currentPageStats.failedCount }}</strong>
          </el-card>
        </el-col>
        <el-col :xs="24" :sm="12" :md="8" :lg="6">
          <el-card shadow="never" class="stat-card">
            <span>平均分</span>
            <strong>{{ formatScore(currentPageStats.averageScore) }}</strong>
          </el-card>
        </el-col>
        <el-col :xs="24" :sm="12" :md="8" :lg="6">
          <el-card shadow="never" class="stat-card">
            <span>最高分 / 最低分</span>
            <strong>{{ formatScore(currentPageStats.maxScore) }} / {{ formatScore(currentPageStats.minScore) }}</strong>
          </el-card>
        </el-col>
      </el-row>
    </div>

    <div class="panel table-panel">
      <div class="table-scroll">
        <el-table v-loading="loading" :data="rows" border table-layout="fixed" empty-text="暂无考试记录">
          <el-table-column label="recordId" width="180" show-overflow-tooltip>
            <template #default="{ row }">{{ resolveRecordId(row) || '-' }}</template>
          </el-table-column>
          <el-table-column prop="examId" label="examId" width="180" show-overflow-tooltip />
          <el-table-column prop="examName" label="考试名称" min-width="180" show-overflow-tooltip />
          <el-table-column prop="studentId" label="studentId" width="180" show-overflow-tooltip />
          <el-table-column label="学生" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">{{ studentDisplayName(row) }}</template>
          </el-table-column>
          <el-table-column label="状态" width="110">
            <template #default="{ row }">{{ formatRecordStatus(row.status) }}</template>
          </el-table-column>
          <el-table-column label="开始时间" width="180" show-overflow-tooltip>
            <template #default="{ row }">{{ formatDateTime(row.startTime) }}</template>
          </el-table-column>
          <el-table-column label="提交时间" width="180" show-overflow-tooltip>
            <template #default="{ row }">{{ formatDateTime(row.submitTime) }}</template>
          </el-table-column>
          <el-table-column prop="totalScore" label="总分" width="100" />
          <el-table-column prop="passScore" label="及格分" width="100" />
          <el-table-column label="是否通过" width="110">
            <template #default="{ row }">
              <el-tag :type="passedTagType(row.passed)">{{ passedLabel(row.passed) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" fixed="right" width="110">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDetail(row)">详情</el-button>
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

  <el-dialog v-model="detailVisible" title="考试记录详情" width="1040px">
    <div v-loading="detailLoading" class="detail-body">
      <template v-if="detail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="考试名称">{{ detail.examName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="学生信息">{{ studentDisplayName(detail) }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ formatRecordStatus(detail.status) }}</el-descriptions-item>
          <el-descriptions-item label="是否通过">
            <el-tag :type="passedTagType(detail.passed)">{{ passedLabel(detail.passed) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="总分">{{ detail.totalScore ?? '-' }}</el-descriptions-item>
          <el-descriptions-item label="及格分">{{ detail.passScore ?? '-' }}</el-descriptions-item>
          <el-descriptions-item label="开始时间">{{ formatDateTime(detail.startTime) }}</el-descriptions-item>
          <el-descriptions-item label="提交时间">{{ formatDateTime(detail.submitTime) }}</el-descriptions-item>
        </el-descriptions>

        <div class="detail-questions">
          <el-alert
            v-if="!orderedDetailQuestions.length"
            title="当前接口未返回题目明细。"
            type="warning"
            :closable="false"
            show-icon
          />

          <el-card
            v-for="(question, index) in orderedDetailQuestions"
            :key="question.recordQuestionId"
            shadow="never"
            class="question-card"
          >
            <div class="question-head">
              <div class="question-title">
                <span class="question-index">{{ question.sortNo ?? index + 1 }}</span>
                <span>{{ formatQuestionType(question.questionType) }}</span>
                <el-tag size="small" type="info">{{ question.questionScore }} 分</el-tag>
                <el-tag size="small" type="success">得分 {{ question.actualScore ?? 0 }}</el-tag>
              </div>
              <el-tag :type="correctTagType(question.isCorrect)">
                {{ correctLabel(question.isCorrect) }}
              </el-tag>
            </div>

            <div class="stem">{{ question.questionTitle }}</div>

            <div v-if="question.options?.length" class="options">
              <div v-for="option in sortOptions(question)" :key="option.optionKey" class="option-row">
                <strong>{{ option.optionKey }}.</strong>
                <span>{{ option.optionContent }}</span>
              </div>
            </div>

            <el-descriptions :column="1" border class="answer-detail">
              <el-descriptions-item label="学生答案">{{ studentAnswerLabel(question.studentAnswer) }}</el-descriptions-item>
              <el-descriptions-item label="标准答案">{{ question.standardAnswer || '-' }}</el-descriptions-item>
              <el-descriptions-item label="解析">{{ question.analysis || '-' }}</el-descriptions-item>
            </el-descriptions>
          </el-card>
        </div>
      </template>
    </div>
  </el-dialog>
</template>

<style scoped>
.record-page {
  display: grid;
  gap: 18px;
  overflow-x: hidden;
}

.toolbar {
  display: flex;
  gap: 12px;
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

.table-panel {
  padding: 20px;
  overflow: hidden;
}

.stats-section {
  display: grid;
  gap: 12px;
}

.stats-caption {
  color: #64748b;
  font-size: 14px;
}

.stat-card :deep(.el-card__body) {
  min-height: 108px;
  display: grid;
  align-content: center;
  gap: 10px;
}

.stat-card span {
  color: #64748b;
}

.stat-card strong {
  font-size: 28px;
  line-height: 1.2;
  color: #0f172a;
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

.detail-body {
  min-height: 180px;
}

.detail-questions {
  display: grid;
  gap: 16px;
  margin-top: 20px;
}

.question-card {
  border-radius: 8px;
}

.question-head,
.question-title,
.option-row {
  display: flex;
}

.question-head {
  justify-content: space-between;
  gap: 16px;
}

.question-title {
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  font-weight: 600;
}

.question-index {
  width: 28px;
  height: 28px;
  display: inline-grid;
  place-items: center;
  border-radius: 999px;
  color: #fff;
  background: #7c3aed;
}

.stem {
  margin: 16px 0;
  line-height: 1.7;
  white-space: pre-wrap;
}

.options {
  display: grid;
  gap: 10px;
  margin-bottom: 16px;
}

.option-row {
  gap: 8px;
  line-height: 1.6;
}

.answer-detail {
  margin-top: 16px;
}

@media (max-width: 960px) {
  .question-head {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
