<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRouter } from 'vue-router'

import {
  createExam,
  finishExam,
  getExamDetail,
  getExamPage,
  publishExam,
  updateExam,
} from '@/api/exam'
import type { ExamFormPayload, ExamItem, ExamRule, ExamStatus } from '@/types/exam'
import type { QuestionDifficulty, QuestionType } from '@/types/question'
import { formatDateTime, formatDifficulty, formatExamStatus, formatQuestionType } from '@/utils/display'

const statusOptions: Array<{ label: string; value: ExamStatus }> = [
  { label: '草稿', value: 'DRAFT' },
  { label: '已发布', value: 'PUBLISHED' },
  { label: '已结束', value: 'FINISHED' },
]

const router = useRouter()

const questionTypeOptions: Array<{ label: string; value: QuestionType }> = [
  { label: '单选题', value: 'SINGLE' },
  { label: '多选题', value: 'MULTIPLE' },
  { label: '判断题', value: 'JUDGE' },
  { label: '填空题', value: 'FILL' },
]

const difficultyOptions: Array<{ label: string; value: QuestionDifficulty }> = [
  { label: '简单', value: 'EASY' },
  { label: '普通', value: 'NORMAL' },
  { label: '困难', value: 'HARD' },
]

function createRule(): ExamRule {
  return {
    questionType: '',
    difficulty: '',
    questionCount: 1,
    scorePerQuestion: 1,
  }
}

function createEmptyForm(): ExamFormPayload {
  return {
    examName: '',
    description: '',
    startTime: '',
    endTime: '',
    durationMinutes: 60,
    passScore: 60,
    rules: [createRule()],
  }
}

const loading = ref(false)
const rows = ref<ExamItem[]>([])
const total = ref(0)
const query = reactive({
  examName: '',
  status: '' as ExamStatus | '',
  pageNum: 1,
  pageSize: 10,
})

const dialogVisible = ref(false)
const dialogSubmitting = ref(false)
const editingId = ref<string | null>(null)
const formRef = ref<FormInstance>()
const form = reactive<ExamFormPayload>(createEmptyForm())

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<ExamItem | null>(null)
const publishingExamId = ref<string | null>(null)

const dialogTitle = computed(() => (editingId.value ? '编辑考试' : '新增考试'))

const rules: FormRules<ExamFormPayload> = {
  examName: [{ required: true, message: '请输入考试名称', trigger: 'blur' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  endTime: [
    { required: true, message: '请选择结束时间', trigger: 'change' },
    {
      validator: (_rule, value, callback) => {
        if (value && form.startTime && !isEndTimeAfterStartTime(form.startTime, String(value))) {
          callback(new Error('结束时间必须大于开始时间'))
          return
        }
        callback()
      },
      trigger: 'change',
    },
  ],
  durationMinutes: [
    { required: true, message: '请输入考试时长', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (typeof value !== 'number' || Number.isNaN(value) || value <= 0) {
          callback(new Error('考试时长必须大于 0'))
          return
        }
        callback()
      },
      trigger: ['blur', 'change'],
    },
  ],
  passScore: [
    { required: true, message: '请输入及格分', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (typeof value !== 'number' || Number.isNaN(value) || value < 0) {
          callback(new Error('及格分必须大于等于 0'))
          return
        }
        callback()
      },
      trigger: ['blur', 'change'],
    },
  ],
}

function resolveExamId(item: ExamItem) {
  return item.examId || item.id || ''
}

function isEndTimeAfterStartTime(startTime: string, endTime: string) {
  return new Date(endTime).getTime() > new Date(startTime).getTime()
}

function normalizeRules(source?: ExamRule[]): ExamRule[] {
  const sourceRules: ExamRule[] = source?.length ? source : [createRule()]
  return sourceRules.map((rule): ExamRule => ({
    questionType: rule.questionType || '',
    difficulty: rule.difficulty || '',
    questionCount: rule.questionCount,
    scorePerQuestion: rule.scorePerQuestion,
  }))
}

function assignForm(payload: ExamFormPayload) {
  form.examName = payload.examName
  form.description = payload.description || ''
  form.startTime = payload.startTime
  form.endTime = payload.endTime
  form.durationMinutes = payload.durationMinutes
  form.passScore = payload.passScore
  form.rules = normalizeRules(payload.rules)
}

async function fetchList() {
  loading.value = true
  try {
    const result = await getExamPage({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      examName: query.examName || undefined,
      status: query.status,
    })
    rows.value = result.records || []
    total.value = result.total || 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  fetchList()
}

function handleReset() {
  query.examName = ''
  query.status = ''
  query.pageNum = 1
  fetchList()
}

function handleRefresh() {
  fetchList()
}

function handlePageChange(pageNum: number) {
  query.pageNum = pageNum
  fetchList()
}

function handlePageSizeChange(pageSize: number) {
  query.pageSize = pageSize
  query.pageNum = 1
  fetchList()
}

function openCreateDialog() {
  editingId.value = null
  assignForm(createEmptyForm())
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

async function openEditDialog(row: ExamItem) {
  const id = resolveExamId(row)
  if (!id) {
    ElMessage.warning('考试 ID 缺失，无法编辑')
    return
  }

  const result = await getExamDetail(id)
  editingId.value = resolveExamId(result) || id
  assignForm({
    examName: result.examName,
    description: result.description,
    startTime: result.startTime,
    endTime: result.endTime,
    durationMinutes: result.durationMinutes,
    passScore: result.passScore,
    rules: normalizeRules(result.rules),
  })
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function addRule() {
  form.rules.push(createRule())
}

function removeRule(index: number) {
  if (form.rules.length === 1) {
    ElMessage.warning('至少保留一条抽题规则')
    return
  }
  form.rules.splice(index, 1)
}

function validateRules() {
  if (!form.rules.length) {
    return '至少添加一条抽题规则'
  }

  for (const rule of form.rules) {
    if (!rule.questionType) {
      return '抽题规则的题型不能为空'
    }
    if (typeof rule.questionCount !== 'number' || Number.isNaN(rule.questionCount) || rule.questionCount <= 0) {
      return '抽题数量必须大于 0'
    }
    if (
      typeof rule.scorePerQuestion !== 'number' ||
      Number.isNaN(rule.scorePerQuestion) ||
      rule.scorePerQuestion <= 0
    ) {
      return '每题分值必须大于 0'
    }
  }

  const ruleKeys = form.rules.map((rule) => `${rule.questionType}__${rule.difficulty || ''}`)
  if (new Set(ruleKeys).size !== ruleKeys.length) {
    return '相同题型和难度的抽题规则不能重复'
  }

  return ''
}

function buildSubmitPayload(): ExamFormPayload {
  return {
    examName: form.examName.trim(),
    description: form.description?.trim() || '',
    startTime: form.startTime,
    endTime: form.endTime,
    durationMinutes: form.durationMinutes,
    passScore: form.passScore,
    rules: form.rules.map((rule) => ({
      questionType: rule.questionType,
      ...(rule.difficulty ? { difficulty: rule.difficulty } : {}),
      questionCount: rule.questionCount,
      scorePerQuestion: rule.scorePerQuestion,
    })),
  }
}

async function submitForm() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }

  if (!isEndTimeAfterStartTime(form.startTime, form.endTime)) {
    ElMessage.warning('结束时间必须大于开始时间')
    return
  }

  const ruleError = validateRules()
  if (ruleError) {
    ElMessage.warning(ruleError)
    return
  }

  dialogSubmitting.value = true
  try {
    const payload = buildSubmitPayload()
    if (editingId.value) {
      await updateExam(editingId.value, payload)
      ElMessage.success('考试已更新')
    } else {
      await createExam(payload)
      ElMessage.success('考试已新增')
    }
    dialogVisible.value = false
    await fetchList()
  } finally {
    dialogSubmitting.value = false
  }
}

async function openDetail(row: ExamItem) {
  const id = resolveExamId(row)
  if (!id) {
    ElMessage.warning('考试 ID 缺失，无法查看详情')
    return
  }

  detailVisible.value = true
  detailLoading.value = true
  try {
    detail.value = await getExamDetail(id)
  } finally {
    detailLoading.value = false
  }
}

async function handlePublish(row: ExamItem) {
  const id = resolveExamId(row)
  if (!id) {
    ElMessage.warning('考试 ID 缺失，无法发布')
    return
  }

  const confirmed = await ElMessageBox.confirm(`确认发布考试「${row.examName}」吗？`, '发布确认', {
    type: 'warning',
    confirmButtonText: '发布',
    cancelButtonText: '取消',
  }).catch(() => false)

  if (!confirmed) {
    return
  }

  publishingExamId.value = id
  try {
    await publishExam(id)
    ElMessage.success('考试已发布')
    await fetchList()
  } finally {
    publishingExamId.value = null
  }
}

async function handleFinish(row: ExamItem) {
  const id = resolveExamId(row)
  if (!id) {
    ElMessage.warning('考试 ID 缺失，无法结束')
    return
  }

  const confirmed = await ElMessageBox.confirm(`确认结束考试「${row.examName}」吗？`, '结束确认', {
    type: 'warning',
    confirmButtonText: '结束',
    cancelButtonText: '取消',
  }).catch(() => false)

  if (!confirmed) {
    return
  }

  await finishExam(id)
  ElMessage.success('考试已结束')
  await fetchList()
}

async function openExamRecords(row: ExamItem) {
  const id = resolveExamId(row)
  if (!id) {
    ElMessage.warning('考试 ID 缺失，无法查看考试记录')
    return
  }

  await router.push(`/admin/exams/${id}/records`)
}

onMounted(fetchList)
</script>

<template>
  <section class="exam-page">
    <div class="panel query-panel">
      <el-form :inline="true" :model="query" class="query-form">
        <el-form-item label="考试名称">
          <el-input v-model="query.examName" clearable placeholder="请输入考试名称关键字" @keyup.enter="handleSearch" />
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

    <div class="toolbar">
      <el-button type="primary" @click="openCreateDialog">新增</el-button>
      <el-button @click="handleRefresh">刷新</el-button>
    </div>

    <div class="panel table-panel">
      <div class="table-scroll">
        <el-table
          v-loading="loading"
          :data="rows"
          border
          empty-text="暂无数据"
          style="width: 100%"
          table-layout="fixed"
        >
          <el-table-column label="考试ID" min-width="180" show-overflow-tooltip>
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
              <el-tag v-if="row.status === 'DRAFT'" type="info">{{ formatExamStatus(row.status) }}</el-tag>
              <el-tag v-else-if="row.status === 'PUBLISHED'" type="success">{{ formatExamStatus(row.status) }}</el-tag>
              <el-tag v-else type="warning">{{ formatExamStatus(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="创建时间" width="180">
            <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" fixed="right" width="350">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDetail(row)">详情</el-button>
              <el-button link type="primary" @click="openExamRecords(row)">考试记录</el-button>
              <el-button v-if="row.status === 'DRAFT'" link type="primary" @click="openEditDialog(row)">编辑</el-button>
              <el-button
                v-if="row.status === 'DRAFT'"
                link
                type="success"
                :loading="publishingExamId === resolveExamId(row)"
                :disabled="publishingExamId === resolveExamId(row)"
                @click="handlePublish(row)"
              >
                发布
              </el-button>
              <el-button v-if="row.status === 'PUBLISHED'" link type="warning" @click="handleFinish(row)">结束</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="pagination">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next, jumper"
          :current-page="query.pageNum"
          :page-size="query.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          @current-change="handlePageChange"
          @size-change="handlePageSizeChange"
        />
      </div>
    </div>
  </section>

  <el-dialog v-model="dialogVisible" :title="dialogTitle" width="980px" destroy-on-close>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
      <el-form-item label="考试名称" prop="examName">
        <el-input v-model="form.examName" placeholder="请输入考试名称" />
      </el-form-item>
      <el-form-item label="描述">
        <el-input v-model="form.description" :rows="3" placeholder="请输入描述" type="textarea" />
      </el-form-item>
      <div class="form-grid">
        <el-form-item label="开始时间" prop="startTime">
          <el-date-picker
            v-model="form.startTime"
            type="datetime"
            value-format="YYYY-MM-DDTHH:mm:ss"
            format="YYYY-MM-DD HH:mm:ss"
            placeholder="请选择开始时间"
          />
        </el-form-item>
        <el-form-item label="结束时间" prop="endTime">
          <el-date-picker
            v-model="form.endTime"
            type="datetime"
            value-format="YYYY-MM-DDTHH:mm:ss"
            format="YYYY-MM-DD HH:mm:ss"
            placeholder="请选择结束时间"
          />
        </el-form-item>
      </div>
      <div class="form-grid">
        <el-form-item label="考试时长" prop="durationMinutes">
          <el-input-number v-model="form.durationMinutes" :min="1" :step="5" />
        </el-form-item>
        <el-form-item label="及格分" prop="passScore">
          <el-input-number v-model="form.passScore" :min="0" :step="1" />
        </el-form-item>
      </div>

      <el-form-item label="抽题规则">
        <div class="rules-editor">
          <el-table :data="form.rules" border>
            <el-table-column label="题型" min-width="170">
              <template #default="{ row }">
                <el-select v-model="row.questionType" placeholder="请选择题型">
                  <el-option
                    v-for="item in questionTypeOptions"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="难度" min-width="150">
              <template #default="{ row }">
                <el-select v-model="row.difficulty" clearable placeholder="可选">
                  <el-option
                    v-for="item in difficultyOptions"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="抽题数量" width="160">
              <template #default="{ row }">
                <el-input-number v-model="row.questionCount" :min="1" />
              </template>
            </el-table-column>
            <el-table-column label="每题分值" width="160">
              <template #default="{ row }">
                <el-input-number v-model="row.scorePerQuestion" :min="0.5" :precision="1" :step="0.5" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100">
              <template #default="{ $index }">
                <el-button link type="danger" @click="removeRule($index)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-button plain type="primary" @click="addRule">新增规则</el-button>
        </div>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="dialogSubmitting" :disabled="dialogSubmitting" @click="submitForm">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="detailVisible" title="考试详情" width="900px">
    <div v-loading="detailLoading" class="detail-body">
      <template v-if="detail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="考试ID">{{ resolveExamId(detail) || '-' }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ formatExamStatus(detail.status) }}</el-descriptions-item>
          <el-descriptions-item label="考试名称" :span="2">{{ detail.examName }}</el-descriptions-item>
          <el-descriptions-item label="描述" :span="2">{{ detail.description || '-' }}</el-descriptions-item>
          <el-descriptions-item label="开始时间">{{ formatDateTime(detail.startTime) }}</el-descriptions-item>
          <el-descriptions-item label="结束时间">{{ formatDateTime(detail.endTime) }}</el-descriptions-item>
          <el-descriptions-item label="考试时长">{{ detail.durationMinutes }}</el-descriptions-item>
          <el-descriptions-item label="及格分">{{ detail.passScore }}</el-descriptions-item>
          <el-descriptions-item label="创建时间" :span="2">{{ formatDateTime(detail.createTime) }}</el-descriptions-item>
        </el-descriptions>

        <div class="detail-rules">
          <h3>抽题规则</h3>
          <el-table :data="detail.rules || []" border>
            <el-table-column label="题型" min-width="160">
              <template #default="{ row }">{{ formatQuestionType(row.questionType) }}</template>
            </el-table-column>
            <el-table-column label="难度" min-width="140">
              <template #default="{ row }">{{ formatDifficulty(row.difficulty) }}</template>
            </el-table-column>
            <el-table-column prop="questionCount" label="抽题数量" width="140" />
            <el-table-column prop="scorePerQuestion" label="每题分值" width="140" />
          </el-table>
        </div>
      </template>
    </div>
  </el-dialog>
</template>

<style scoped>
.exam-page {
  width: 100%;
  max-width: 100%;
  min-width: 0;
  display: grid;
  gap: 18px;
}

.panel {
  width: 100%;
  max-width: 100%;
  min-width: 0;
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
  max-width: 100%;
  min-width: 0;
  overflow-x: auto;
  overflow-y: hidden;
}

.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.rules-editor {
  width: 100%;
  display: grid;
  gap: 12px;
}

.detail-body {
  min-height: 180px;
}

.detail-rules {
  margin-top: 20px;
}

.detail-rules h3 {
  margin: 0 0 12px;
  font-size: 16px;
}

@media (max-width: 960px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
