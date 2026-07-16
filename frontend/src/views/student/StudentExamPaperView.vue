<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'

import {
  getStudentExamPaper,
  saveStudentExamAnswers,
  submitStudentExam,
} from '@/api/studentExam'
import type {
  SaveStudentExamAnswerItem,
  StudentExamPaper,
  StudentExamPaperQuestion,
} from '@/types/studentExam'
import type { QuestionType } from '@/types/question'
import { formatDateTime, formatQuestionType } from '@/utils/display'

type PaperQuestionView = StudentExamPaperQuestion & {
  studentAnswer: string
}

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const saving = ref(false)
const submitting = ref(false)
const paper = ref<StudentExamPaper | null>(null)
const questions = ref<PaperQuestionView[]>([])
const remainSeconds = ref(0)
const multipleAnswers = reactive<Record<string, string[]>>({})
let countdownTimer: ReturnType<typeof setInterval> | null = null
let autoSubmitRunning = false

const recordId = computed(() => {
  const value = route.params.recordId
  return Array.isArray(value) ? value[0] || '' : value || ''
})

const formattedRemainTime = computed(() => {
  const safeSeconds = Math.max(remainSeconds.value, 0)
  const hours = Math.floor(safeSeconds / 3600)
  const minutes = Math.floor((safeSeconds % 3600) / 60)
  const seconds = safeSeconds % 60
  return [hours, minutes, seconds].map((part) => String(part).padStart(2, '0')).join(':')
})

const unansweredCount = computed(() => questions.value.filter((question) => !hasAnswer(question)).length)

function normalizeRemainSeconds(value: number | string | undefined) {
  const parsed = typeof value === 'string' ? Number(value) : value
  return typeof parsed === 'number' && Number.isFinite(parsed) && parsed > 0 ? Math.floor(parsed) : 0
}

function sortOptions<T extends { sortNo?: number }>(items?: T[]) {
  return [...(items || [])].sort((left, right) => (left.sortNo || 0) - (right.sortNo || 0))
}

function sortQuestions(items?: StudentExamPaperQuestion[]) {
  return [...(items || [])].sort((left, right) => (left.sortNo || 0) - (right.sortNo || 0))
}

function normalizeQuestions(items?: StudentExamPaperQuestion[]) {
  Object.keys(multipleAnswers).forEach((key) => {
    delete multipleAnswers[key]
  })

  questions.value = sortQuestions(items).map((question) => {
    const studentAnswer = question.studentAnswer || ''
    if (question.questionType === 'MULTIPLE') {
      multipleAnswers[question.recordQuestionId] = studentAnswer
        .split(',')
        .map((answer) => answer.trim())
        .filter(Boolean)
    }
    return {
      ...question,
      options: sortOptions(question.options),
      studentAnswer,
    }
  })
}

function hasAnswer(question: PaperQuestionView) {
  if (question.questionType === 'MULTIPLE') {
    return Boolean(multipleAnswers[question.recordQuestionId]?.length)
  }
  return Boolean(question.studentAnswer.trim())
}

function getStudentAnswer(question: PaperQuestionView) {
  if (question.questionType === 'MULTIPLE') {
    return (multipleAnswers[question.recordQuestionId] || []).join(',')
  }
  return question.studentAnswer.trim()
}

function buildAnswersPayload() {
  const answers: SaveStudentExamAnswerItem[] = []
  for (const question of questions.value) {
    if (!question.recordQuestionId) {
      continue
    }
    const studentAnswer = getStudentAnswer(question)
    if (studentAnswer) {
      answers.push({
        recordQuestionId: question.recordQuestionId,
        studentAnswer,
      })
    }
  }
  return { answers }
}

function getErrorMessage(error: unknown) {
  if (error instanceof Error) {
    return error.message
  }
  return ''
}

async function loadPaper() {
  if (!recordId.value) {
    ElMessage.error('考试记录 ID 缺失')
    return
  }

  loading.value = true
  try {
    const result = await getStudentExamPaper(recordId.value)
    paper.value = result
    remainSeconds.value = normalizeRemainSeconds(result.remainSeconds)
    normalizeQuestions(result.questions)
    startCountdown()
  } catch (error) {
    const message = getErrorMessage(error)
    if (message.includes('已提交')) {
      await router.replace(`/student/exams/records/${recordId.value}/result`)
    }
    throw error
  } finally {
    loading.value = false
  }
}

function stopCountdown() {
  if (countdownTimer) {
    clearInterval(countdownTimer)
    countdownTimer = null
  }
}

function startCountdown() {
  stopCountdown()
  countdownTimer = setInterval(async () => {
    if (remainSeconds.value > 0) {
      remainSeconds.value -= 1
    }
    if (remainSeconds.value <= 0) {
      stopCountdown()
      await autoSubmitExam().catch(() => undefined)
    }
  }, 1000)
}

async function handleSaveAnswers(showSuccess = true) {
  if (!recordId.value) {
    ElMessage.error('考试记录 ID 缺失')
    return false
  }

  saving.value = true
  try {
    await saveStudentExamAnswers(recordId.value, buildAnswersPayload())
    if (showSuccess) {
      ElMessage.success('保存成功')
    }
    return true
  } finally {
    saving.value = false
  }
}

async function submitExamCore() {
  if (!recordId.value) {
    ElMessage.error('考试记录 ID 缺失')
    return
  }

  submitting.value = true
  try {
    await submitStudentExam(recordId.value)
    stopCountdown()
    await router.replace(`/student/exams/records/${recordId.value}/result`)
  } catch (error) {
    const message = getErrorMessage(error)
    if (message.includes('已提交')) {
      await router.replace(`/student/exams/records/${recordId.value}/result`)
    }
    throw error
  } finally {
    submitting.value = false
  }
}

async function handleSubmitExam() {
  const message =
    unansweredCount.value > 0
      ? `还有 ${unansweredCount.value} 道题未作答，确认提交吗？`
      : '确认提交考试吗？提交后不能修改答案。'
  const confirmed = await ElMessageBox.confirm(message, '提交考试', {
    type: 'warning',
    confirmButtonText: '提交',
    cancelButtonText: '取消',
  }).catch(() => false)

  if (!confirmed) {
    return
  }

  await submitExamCore()
}

async function autoSubmitExam() {
  if (autoSubmitRunning || submitting.value) {
    return
  }

  autoSubmitRunning = true
  try {
    await handleSaveAnswers(false)
    await submitExamCore()
  } finally {
    autoSubmitRunning = false
  }
}

onMounted(() => {
  loadPaper().catch(() => undefined)
})

onBeforeUnmount(() => {
  stopCountdown()
})
</script>

<template>
  <section v-loading="loading" class="paper-page">
    <div class="summary-panel">
      <div class="summary-main">
        <div>
          <h1>{{ paper?.examName || '考试试卷' }}</h1>
          <div class="meta">
            <span>开始时间：{{ formatDateTime(paper?.startTime) }}</span>
            <span>截止时间：{{ formatDateTime(paper?.deadlineTime) }}</span>
          </div>
        </div>
        <div class="remain-time">
          <span>剩余时间</span>
          <strong>{{ formattedRemainTime }}</strong>
        </div>
      </div>
      <div class="actions">
        <el-button :loading="saving" :disabled="submitting" @click="handleSaveAnswers()">保存答案</el-button>
        <el-button type="primary" :loading="submitting" :disabled="saving" @click="handleSubmitExam">提交考试</el-button>
      </div>
    </div>

    <div class="questions">
      <el-empty v-if="!questions.length && !loading" description="暂无数据" />
      <el-card v-for="(question, index) in questions" :key="question.recordQuestionId" shadow="never" class="question-card">
        <div class="question-head">
          <div class="question-title">
            <span class="question-index">{{ index + 1 }}</span>
            <span>{{ formatQuestionType(question.questionType) }}</span>
            <el-tag size="small" type="info">{{ question.questionScore }} 分</el-tag>
          </div>
        </div>

        <div class="stem">{{ question.questionTitle }}</div>

        <div class="answer-zone">
          <el-radio-group v-if="question.questionType === 'SINGLE'" v-model="question.studentAnswer">
            <el-radio
              v-for="option in question.options || []"
              :key="option.optionKey"
              :label="option.optionKey"
            >
              {{ option.optionKey }}. {{ option.optionContent }}
            </el-radio>
          </el-radio-group>

          <el-checkbox-group
            v-else-if="question.questionType === 'MULTIPLE'"
            v-model="multipleAnswers[question.recordQuestionId]"
          >
            <el-checkbox
              v-for="option in question.options || []"
              :key="option.optionKey"
              :label="option.optionKey"
            >
              {{ option.optionKey }}. {{ option.optionContent }}
            </el-checkbox>
          </el-checkbox-group>

          <el-radio-group v-else-if="question.questionType === 'JUDGE'" v-model="question.studentAnswer">
            <el-radio label="TRUE">TRUE</el-radio>
            <el-radio label="FALSE">FALSE</el-radio>
          </el-radio-group>

          <el-input
            v-else
            v-model="question.studentAnswer"
            :rows="3"
            placeholder="请输入答案"
            type="textarea"
          />
        </div>
      </el-card>
    </div>

    <div class="footer-actions">
      <el-button :loading="saving" :disabled="submitting" @click="handleSaveAnswers()">保存答案</el-button>
      <el-button type="primary" :loading="submitting" :disabled="saving" @click="handleSubmitExam">提交考试</el-button>
    </div>
  </section>
</template>

<style scoped>
.paper-page {
  display: grid;
  gap: 18px;
  min-height: 320px;
}

.summary-panel,
.footer-actions {
  border: 1px solid #d1fae5;
  border-radius: 8px;
  background: #fff;
}

.summary-panel {
  display: grid;
  gap: 18px;
  padding: 24px;
}

.summary-main,
.actions,
.footer-actions,
.question-head,
.question-title,
.meta {
  display: flex;
}

.summary-main,
.question-head {
  justify-content: space-between;
}

.summary-main {
  gap: 18px;
  align-items: flex-start;
}

.summary-main h1 {
  margin: 0 0 10px;
  font-size: 28px;
}

.meta {
  flex-wrap: wrap;
  gap: 16px;
  color: #475569;
}

.remain-time {
  min-width: 180px;
  display: grid;
  gap: 8px;
  justify-items: end;
}

.remain-time span {
  color: #64748b;
}

.remain-time strong {
  font-size: 30px;
  color: #dc2626;
}

.actions,
.footer-actions {
  justify-content: flex-end;
  gap: 12px;
}

.footer-actions {
  position: sticky;
  bottom: 16px;
  padding: 16px 20px;
  z-index: 2;
  box-shadow: 0 12px 30px rgb(15 23 42 / 8%);
}

.questions {
  display: grid;
  gap: 16px;
}

.question-card {
  border-radius: 8px;
}

.question-title {
  align-items: center;
  gap: 10px;
  color: #0f172a;
  font-weight: 600;
}

.question-index {
  width: 28px;
  height: 28px;
  display: inline-grid;
  place-items: center;
  border-radius: 999px;
  color: #fff;
  background: #059669;
}

.stem {
  margin: 16px 0;
  line-height: 1.7;
  white-space: pre-wrap;
}

.answer-zone :deep(.el-radio-group),
.answer-zone :deep(.el-checkbox-group) {
  display: grid;
  gap: 12px;
}

@media (max-width: 860px) {
  .summary-main,
  .actions,
  .footer-actions {
    flex-direction: column;
    align-items: stretch;
  }

  .remain-time {
    justify-items: start;
  }
}
</style>
