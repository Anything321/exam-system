<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

import { getStudentExamResult } from '@/api/studentExam'
import type { StudentExamCorrectFlag, StudentExamResult, StudentExamResultQuestion } from '@/types/studentExam'
import type { QuestionType } from '@/types/question'
import { formatDateTime, formatQuestionType, formatRecordStatus } from '@/utils/display'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const result = ref<StudentExamResult | null>(null)

const recordId = computed(() => {
  const value = route.params.recordId
  return Array.isArray(value) ? value[0] || '' : value || ''
})

const resultQuestions = computed(() => {
  if (!result.value) {
    return []
  }

  const candidates = [
    result.value.questions,
    result.value.questionList,
    result.value.details,
    result.value.recordQuestions,
  ]
  const populated = candidates.find((items) => Array.isArray(items) && items.length > 0)
  if (populated) {
    return populated
  }

  return candidates.find((items) => Array.isArray(items)) || []
})

const orderedQuestions = computed(() =>
  [...resultQuestions.value].sort((left, right) => (left.sortNo || 0) - (right.sortNo || 0)),
)

function sortOptions(question: StudentExamResultQuestion) {
  return [...(question.options || [])].sort((left, right) => left.sortNo - right.sortNo)
}

function isCorrect(flag?: StudentExamCorrectFlag) {
  return flag === true || flag === 1
}

function correctLabel(flag?: StudentExamCorrectFlag) {
  if (flag === undefined || flag === null) {
    return '待判分'
  }
  return isCorrect(flag) ? '正确' : '错误'
}

function correctTagType(flag?: StudentExamCorrectFlag) {
  if (flag === undefined || flag === null) {
    return 'info'
  }
  return isCorrect(flag) ? 'success' : 'danger'
}

function studentAnswerLabel(answer?: string) {
  return answer?.trim() ? answer : '未作答'
}

function handleBackToExams() {
  router.push('/student/exams')
}

async function loadResult() {
  if (!recordId.value) {
    ElMessage.error('考试记录 ID 缺失')
    return
  }

  loading.value = true
  try {
    result.value = await getStudentExamResult(recordId.value)
  } finally {
    loading.value = false
  }
}

onMounted(loadResult)
</script>

<template>
  <section v-loading="loading" class="result-page">
    <div class="toolbar">
      <el-button @click="handleBackToExams">返回我的考试</el-button>
    </div>

    <div class="summary-panel">
      <div class="summary-title">
        <div>
          <h1>{{ result?.examName || '考试结果' }}</h1>
          <p>{{ formatRecordStatus(result?.status) }}</p>
        </div>
        <el-tag v-if="result?.passed === true" type="success" size="large">已通过</el-tag>
        <el-tag v-else-if="result?.passed === false" type="danger" size="large">未通过</el-tag>
      </div>

      <el-descriptions :column="2" border>
        <el-descriptions-item label="总分">{{ result?.totalScore ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="及格分">{{ result?.passScore ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="提交时间" :span="2">{{ formatDateTime(result?.submitTime) }}</el-descriptions-item>
      </el-descriptions>
    </div>

    <div class="questions">
      <el-alert
        v-if="!orderedQuestions.length"
        title="当前接口未返回题目明细，请检查后端 result 接口。"
        type="warning"
        :closable="false"
        show-icon
      />

      <el-card
        v-for="(question, index) in orderedQuestions"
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
  </section>
</template>

<style scoped>
.result-page {
  display: grid;
  gap: 18px;
  min-height: 320px;
}

.toolbar {
  display: flex;
}

.summary-panel {
  display: grid;
  gap: 18px;
  padding: 24px;
  border: 1px solid #d1fae5;
  border-radius: 8px;
  background: #fff;
}

.summary-title,
.question-head,
.question-title,
.option-row {
  display: flex;
}

.summary-title,
.question-head {
  justify-content: space-between;
  gap: 16px;
}

.summary-title h1,
.summary-title p {
  margin: 0;
}

.summary-title h1 {
  font-size: 28px;
}

.summary-title p {
  margin-top: 8px;
  color: #64748b;
}

.questions {
  display: grid;
  gap: 16px;
}

.question-card {
  border-radius: 8px;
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
  background: #2563eb;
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

@media (max-width: 860px) {
  .summary-title,
  .question-head {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
