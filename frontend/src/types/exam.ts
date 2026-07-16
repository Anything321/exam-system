import type { QuestionDifficulty, QuestionType } from '@/types/question'

export type ExamStatus = 'DRAFT' | 'PUBLISHED' | 'FINISHED' | 'ENDED'

export interface ExamRule {
  questionType: QuestionType | ''
  difficulty?: QuestionDifficulty | ''
  questionCount: number
  scorePerQuestion: number
}

export interface ExamItem {
  id?: string
  examId?: string
  examName: string
  description?: string
  startTime: string
  endTime: string
  durationMinutes: number
  passScore: number
  status: ExamStatus
  createTime?: string
  rules?: ExamRule[]
}

export interface ExamQuery {
  pageNum: number
  pageSize: number
  examName?: string
  status?: ExamStatus | ''
}

export interface ExamPage {
  records: ExamItem[]
  total: number
  pageNum?: number
  pageSize?: number
}

export interface ExamFormPayload {
  examName: string
  description?: string
  startTime: string
  endTime: string
  durationMinutes: number
  passScore: number
  rules: ExamRule[]
}
