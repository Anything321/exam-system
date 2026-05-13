import type { ExamStatus } from '@/types/exam'
import type { QuestionOption, QuestionType } from '@/types/question'

export interface StudentExamItem {
  id?: string
  examId?: string
  examName: string
  description?: string
  startTime: string
  endTime: string
  durationMinutes: number
  passScore: number
  status: ExamStatus
}

export interface StudentExamQuery {
  pageNum: number
  pageSize: number
  examName?: string
}

export interface StudentExamPage {
  records: StudentExamItem[]
  total: number | string
  current?: number | string
  size?: number | string
  pageNum?: number
  pageSize?: number
}

export interface StudentExamRecordSummary {
  id?: string
  recordId?: string
}

export interface StartStudentExamResponse {
  recordId?: string
  id?: string
  record?: StudentExamRecordSummary
}

export interface StudentExamPaperQuestion {
  recordQuestionId: string
  questionId?: string
  questionType: QuestionType
  questionTitle: string
  questionScore: number
  studentAnswer?: string
  sortNo?: number
  options?: QuestionOption[]
}

export interface StudentExamPaper {
  recordId: string
  examId?: string
  examName: string
  startTime?: string
  deadlineTime?: string
  remainSeconds: number | string
  questions: StudentExamPaperQuestion[]
}

export interface SaveStudentExamAnswerItem {
  recordQuestionId: string
  studentAnswer: string
}

export interface SaveStudentExamAnswersPayload {
  answers: SaveStudentExamAnswerItem[]
}

export type StudentExamCorrectFlag = boolean | 0 | 1

export interface StudentExamResultQuestion {
  recordQuestionId: string
  questionId?: string
  questionType: QuestionType
  questionTitle: string
  questionScore: number
  studentAnswer?: string
  standardAnswer?: string
  isCorrect?: StudentExamCorrectFlag
  actualScore?: number
  sortNo?: number
  options?: QuestionOption[]
  analysis?: string
}

export interface StudentExamResult {
  recordId: string
  examId?: string
  examName: string
  status?: string
  totalScore?: number
  passScore?: number
  passed?: boolean
  submitTime?: string
  questions?: StudentExamResultQuestion[]
  questionList?: StudentExamResultQuestion[]
  details?: StudentExamResultQuestion[]
  recordQuestions?: StudentExamResultQuestion[]
}
