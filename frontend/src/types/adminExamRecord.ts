import type { QuestionOption, QuestionType } from '@/types/question'

export type AdminExamRecordStatus = 'DOING' | 'SUBMITTED' | string
export type AdminExamRecordCorrectFlag = boolean | 0 | 1

export interface AdminExamRecordItem {
  recordId?: string
  id?: string
  examId: string
  examName?: string
  studentId: string
  studentName?: string
  username?: string
  status: AdminExamRecordStatus
  startTime?: string
  submitTime?: string
  totalScore?: number
  passScore?: number
  passed?: boolean
}

export interface AdminExamRecordQuery {
  pageNum: number
  pageSize: number
  studentName?: string
  username?: string
  status?: string
}

export interface AdminExamRecordPage {
  records: AdminExamRecordItem[]
  total: number | string
  current?: number | string
  size?: number | string
  pageNum?: number
  pageSize?: number
}

export interface AdminExamRecordQuestion {
  recordQuestionId: string
  questionId?: string
  questionType: QuestionType
  questionTitle: string
  questionScore: number
  studentAnswer?: string
  standardAnswer?: string
  isCorrect?: AdminExamRecordCorrectFlag
  actualScore?: number
  sortNo?: number
  options?: QuestionOption[]
  analysis?: string
}

export interface AdminExamRecordDetail {
  recordId?: string
  id?: string
  examId?: string
  examName?: string
  studentId?: string
  studentName?: string
  username?: string
  status?: AdminExamRecordStatus
  startTime?: string
  submitTime?: string
  totalScore?: number
  passScore?: number
  passed?: boolean
  questions?: AdminExamRecordQuestion[]
  recordQuestions?: AdminExamRecordQuestion[]
  details?: AdminExamRecordQuestion[]
}
