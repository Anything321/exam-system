export type QuestionType = 'SINGLE' | 'MULTIPLE' | 'JUDGE' | 'FILL'
export type QuestionDifficulty = 'EASY' | 'NORMAL' | 'HARD'

export interface QuestionOption {
  optionKey: string
  optionContent: string
  sortNo: number
}

export interface QuestionItem {
  id: string
  title: string
  questionType: QuestionType
  difficulty: QuestionDifficulty
  score: number
  answer: string
  analysis?: string
  createTime?: string
  options?: QuestionOption[]
}

export interface QuestionQuery {
  pageNum: number
  pageSize: number
  title?: string
  questionType?: QuestionType | ''
  difficulty?: QuestionDifficulty | ''
}

export interface QuestionPage {
  records: QuestionItem[]
  total: number | string
  current?: number | string
  size?: number | string
  pageNum?: number
  pageSize?: number
}

export interface QuestionFormPayload {
  title: string
  questionType: QuestionType
  difficulty: QuestionDifficulty
  score: number
  answer: string
  analysis?: string
  options?: QuestionOption[]
}
