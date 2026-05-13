<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'

import {
  createQuestion,
  deleteQuestion,
  getQuestionDetail,
  getQuestionPage,
  updateQuestion,
} from '@/api/question'
import type {
  QuestionDifficulty,
  QuestionFormPayload,
  QuestionItem,
  QuestionOption,
  QuestionType,
} from '@/types/question'
import { formatDateTime, formatDifficulty, formatQuestionType } from '@/utils/display'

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

const judgeOptions: QuestionOption[] = [
  { optionKey: 'TRUE', optionContent: '正确', sortNo: 1 },
  { optionKey: 'FALSE', optionContent: '错误', sortNo: 2 },
]

function createDefaultChoiceOptions() {
  return ['A', 'B', 'C', 'D'].map((key, index) => ({
    optionKey: key,
    optionContent: '',
    sortNo: index + 1,
  }))
}

function createEmptyForm(): QuestionFormPayload {
  return {
    title: '',
    questionType: 'SINGLE',
    difficulty: 'NORMAL',
    score: 1,
    answer: '',
    analysis: '',
    options: createDefaultChoiceOptions(),
  }
}

const loading = ref(false)
const rows = ref<QuestionItem[]>([])
const query = reactive({
  title: '',
  questionType: '' as QuestionType | '',
  difficulty: '' as QuestionDifficulty | '',
})
const pagination = reactive({
  current: 1,
  size: 10,
  total: 0,
})

const dialogVisible = ref(false)
const dialogSubmitting = ref(false)
const editingId = ref<string | null>(null)
const formRef = ref<FormInstance>()
const form = reactive<QuestionFormPayload>(createEmptyForm())

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<QuestionItem | null>(null)

const dialogTitle = computed(() => (editingId.value ? '编辑题目' : '新增题目'))
const hasOptions = computed(() => form.questionType !== 'FILL')
const isJudge = computed(() => form.questionType === 'JUDGE')
const answerPlaceholder = computed(() => {
  if (form.questionType === 'MULTIPLE') return '例如 A,C'
  if (form.questionType === 'JUDGE') return '请输入 TRUE 或 FALSE'
  if (form.questionType === 'FILL') return '请输入标准答案文本'
  return '例如 A'
})

const rules: FormRules<QuestionFormPayload> = {
  title: [{ required: true, message: '请输入题干', trigger: 'blur' }],
  questionType: [{ required: true, message: '请选择题型', trigger: 'change' }],
  difficulty: [{ required: true, message: '请选择难度', trigger: 'change' }],
  score: [
    { required: true, message: '请输入分值', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (typeof value !== 'number' || Number.isNaN(value) || value <= 0) {
          callback(new Error('分值必须大于 0'))
          return
        }
        callback()
      },
      trigger: ['blur', 'change'],
    },
  ],
  answer: [
    { required: true, message: '请输入标准答案', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        const error = validateAnswer(String(value || ''))
        if (error) {
          callback(new Error(error))
          return
        }
        callback()
      },
      trigger: ['blur', 'change'],
    },
  ],
}

function optionKeys() {
  return (form.options || []).map((option) => option.optionKey.trim()).filter(Boolean)
}

function validateAnswer(answer: string) {
  const value = answer.trim()
  if (!value) {
    return '请输入标准答案'
  }

  if (form.questionType === 'FILL') {
    return ''
  }

  const keys = optionKeys()
  if (!keys.length) {
    return '当前题型必须配置选项'
  }

  if (form.questionType === 'SINGLE' || form.questionType === 'JUDGE') {
    return keys.includes(value) ? '' : '答案必须属于现有选项 key'
  }

  const answers = value
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean)

  if (!answers.length || answers.length !== value.split(',').length) {
    return '多选答案格式必须使用英文逗号分隔'
  }

  return answers.every((item) => keys.includes(item)) ? '' : '多选答案必须全部属于现有选项 key'
}

function normalizeOptions(options?: QuestionOption[]) {
  return (options || []).map((option, index) => ({
    optionKey: option.optionKey,
    optionContent: option.optionContent,
    sortNo: option.sortNo ?? index + 1,
  }))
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
    const result = await getQuestionPage({
      pageNum: pagination.current,
      pageSize: pagination.size,
      title: query.title || undefined,
      questionType: query.questionType,
      difficulty: query.difficulty,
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
  query.title = ''
  query.questionType = ''
  query.difficulty = ''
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

function assignForm(payload: QuestionFormPayload) {
  form.title = payload.title
  form.questionType = payload.questionType
  form.difficulty = payload.difficulty
  form.score = payload.score
  form.answer = payload.answer
  form.analysis = payload.analysis || ''
  form.options = payload.questionType === 'FILL' ? [] : normalizeOptions(payload.options)
}

function openCreateDialog() {
  editingId.value = null
  assignForm(createEmptyForm())
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

async function openEditDialog(row: QuestionItem) {
  const result = await getQuestionDetail(row.id)
  editingId.value = result.id
  assignForm({
    title: result.title,
    questionType: result.questionType,
    difficulty: result.difficulty,
    score: result.score,
    answer: result.answer,
    analysis: result.analysis,
    options: result.options,
  })
  if (form.questionType === 'JUDGE') {
    form.options = normalizeOptions(result.options?.length ? result.options : judgeOptions)
  }
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function handleQuestionTypeChange(type: QuestionType) {
  form.answer = ''
  if (type === 'FILL') {
    form.options = []
    return
  }

  if (type === 'JUDGE') {
    form.options = normalizeOptions(judgeOptions)
    return
  }

  form.options = createDefaultChoiceOptions()
}

function addOption() {
  const nextIndex = (form.options?.length || 0) + 1
  form.options = [
    ...(form.options || []),
    {
      optionKey: '',
      optionContent: '',
      sortNo: nextIndex,
    },
  ]
}

function removeOption(index: number) {
  form.options = (form.options || [])
    .filter((_option, optionIndex) => optionIndex !== index)
    .map((option, optionIndex) => ({
      ...option,
      sortNo: optionIndex + 1,
    }))
}

function validateOptions() {
  if (form.questionType === 'FILL') {
    return ''
  }

  if (!form.options?.length) {
    return '当前题型必须配置选项'
  }

  const invalidOption = form.options.find((option) => !option.optionKey.trim() || !option.optionContent.trim())
  if (invalidOption) {
    return '选项 key 和选项内容不能为空'
  }

  const keys = optionKeys()
  if (new Set(keys).size !== keys.length) {
    return '选项 key 不能重复'
  }

  if (form.questionType === 'JUDGE') {
    const validJudgeKeys = keys.length === 2 && keys[0] === 'TRUE' && keys[1] === 'FALSE'
    if (!validJudgeKeys) {
      return '判断题选项 key 必须固定为 TRUE 和 FALSE'
    }
  }

  return ''
}

function buildSubmitPayload(): QuestionFormPayload {
  return {
    title: form.title.trim(),
    questionType: form.questionType,
    difficulty: form.difficulty,
    score: form.score,
    answer: form.answer.trim(),
    analysis: form.analysis?.trim() || '',
    ...(form.questionType === 'FILL'
      ? {}
      : {
          options: normalizeOptions(form.options),
        }),
  }
}

async function submitForm() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }

  const optionError = validateOptions()
  if (optionError) {
    ElMessage.warning(optionError)
    return
  }

  dialogSubmitting.value = true
  try {
    const payload = buildSubmitPayload()
    if (editingId.value) {
      await updateQuestion(editingId.value, payload)
      ElMessage.success('题目已更新')
    } else {
      await createQuestion(payload)
      ElMessage.success('题目已新增')
    }
    dialogVisible.value = false
    await fetchList()
  } finally {
    dialogSubmitting.value = false
  }
}

async function openDetail(row: QuestionItem) {
  detailVisible.value = true
  detailLoading.value = true
  try {
    detail.value = await getQuestionDetail(row.id)
  } finally {
    detailLoading.value = false
  }
}

async function handleDelete(row: QuestionItem) {
  const confirmed = await ElMessageBox.confirm(`确认删除题目「${row.title}」吗？`, '删除确认', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消',
  }).catch(() => false)

  if (!confirmed) {
    return
  }

  await deleteQuestion(row.id)
  ElMessage.success('题目已删除')
  if (rows.value.length === 1 && pagination.current > 1) {
    pagination.current -= 1
  }
  await fetchList()
}

onMounted(fetchList)
</script>

<template>
  <section class="question-page">
    <div class="panel query-panel">
      <el-form :inline="true" :model="query" class="query-form">
        <el-form-item label="题干">
          <el-input v-model="query.title" clearable placeholder="请输入题干关键字" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="题型">
          <el-select v-model="query.questionType" clearable placeholder="请选择题型">
            <el-option v-for="item in questionTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度">
          <el-select v-model="query.difficulty" clearable placeholder="请选择难度">
            <el-option v-for="item in difficultyOptions" :key="item.value" :label="item.label" :value="item.value" />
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
      <el-table v-loading="loading" :data="rows" border empty-text="请先新增题目">
        <el-table-column prop="id" label="题目ID" width="180" show-overflow-tooltip />
        <el-table-column prop="title" label="题干" min-width="240" show-overflow-tooltip />
        <el-table-column label="题型" width="120">
          <template #default="{ row }">{{ formatQuestionType(row.questionType) }}</template>
        </el-table-column>
        <el-table-column label="难度" width="110">
          <template #default="{ row }">{{ formatDifficulty(row.difficulty) }}</template>
        </el-table-column>
        <el-table-column prop="score" label="分值" width="90" />
        <el-table-column prop="analysis" label="解析" min-width="180" show-overflow-tooltip />
        <el-table-column label="创建时间" width="180">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="220">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button link type="primary" @click="openEditDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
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

  <el-dialog v-model="dialogVisible" :title="dialogTitle" width="860px" destroy-on-close>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="题干" prop="title">
        <el-input v-model="form.title" :rows="3" placeholder="请输入题干" type="textarea" />
      </el-form-item>
      <div class="form-grid">
        <el-form-item label="题型" prop="questionType">
          <el-select v-model="form.questionType" placeholder="请选择题型" @change="handleQuestionTypeChange">
            <el-option v-for="item in questionTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度" prop="difficulty">
          <el-select v-model="form.difficulty" placeholder="请选择难度">
            <el-option v-for="item in difficultyOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="分值" prop="score">
          <el-input-number v-model="form.score" :min="0.5" :precision="1" :step="0.5" />
        </el-form-item>
      </div>
      <el-form-item label="标准答案" prop="answer">
        <el-input v-model="form.answer" :placeholder="answerPlaceholder" />
      </el-form-item>
      <el-form-item label="解析">
        <el-input v-model="form.analysis" :rows="3" placeholder="请输入解析" type="textarea" />
      </el-form-item>

      <el-form-item v-if="hasOptions" label="选项列表">
        <div class="options-editor">
          <div v-for="(option, index) in form.options" :key="`${option.sortNo}-${index}`" class="option-row">
            <el-input
              v-model="option.optionKey"
              class="option-key"
              :disabled="isJudge"
              placeholder="key"
            />
            <el-input v-model="option.optionContent" placeholder="请输入选项内容" />
            <el-input-number v-model="option.sortNo" :min="1" :disabled="isJudge" />
            <el-button v-if="!isJudge" type="danger" plain @click="removeOption(index)">删除</el-button>
          </div>
          <el-button v-if="!isJudge" plain type="primary" @click="addOption">新增选项</el-button>
        </div>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="dialogSubmitting" :disabled="dialogSubmitting" @click="submitForm">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="detailVisible" title="题目详情" width="780px">
    <div v-loading="detailLoading" class="detail-body">
      <template v-if="detail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="题目ID">{{ detail.id }}</el-descriptions-item>
          <el-descriptions-item label="题型">{{ formatQuestionType(detail.questionType) }}</el-descriptions-item>
          <el-descriptions-item label="难度">{{ formatDifficulty(detail.difficulty) }}</el-descriptions-item>
          <el-descriptions-item label="分值">{{ detail.score }}</el-descriptions-item>
          <el-descriptions-item label="创建时间" :span="2">{{ formatDateTime(detail.createTime) }}</el-descriptions-item>
          <el-descriptions-item label="题干" :span="2">{{ detail.title }}</el-descriptions-item>
          <el-descriptions-item label="标准答案" :span="2">{{ detail.answer }}</el-descriptions-item>
          <el-descriptions-item label="解析" :span="2">{{ detail.analysis || '-' }}</el-descriptions-item>
        </el-descriptions>

        <div v-if="detail.questionType !== 'FILL'" class="detail-options">
          <h3>选项</h3>
          <el-table :data="detail.options || []" border>
            <el-table-column prop="optionKey" label="optionKey" width="140" />
            <el-table-column prop="optionContent" label="optionContent" min-width="260" />
            <el-table-column prop="sortNo" label="sortNo" width="120" />
          </el-table>
        </div>
      </template>
    </div>
  </el-dialog>
</template>

<style scoped>
.question-page {
  display: grid;
  gap: 18px;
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
}

.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
  overflow-x: auto;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.options-editor {
  width: 100%;
  display: grid;
  gap: 12px;
}

.option-row {
  display: grid;
  grid-template-columns: 120px minmax(0, 1fr) 150px 88px;
  gap: 12px;
  align-items: center;
}

.option-key {
  width: 100%;
}

.detail-body {
  min-height: 160px;
}

.detail-options {
  margin-top: 20px;
}

.detail-options h3 {
  margin: 0 0 12px;
  font-size: 16px;
}

@media (max-width: 960px) {
  .form-grid,
  .option-row {
    grid-template-columns: 1fr;
  }
}
</style>
