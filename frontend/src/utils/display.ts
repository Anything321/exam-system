import type { QuestionDifficulty, QuestionType } from '@/types/question'

export function formatDateTime(value?: string) {
  if (!value) {
    return '-'
  }
  return value.replace('T', ' ').slice(0, 19)
}

export function formatExamStatus(status?: string) {
  const labels: Record<string, string> = {
    DRAFT: '草稿',
    PUBLISHED: '已发布',
    ENDED: '已结束',
    FINISHED: '已结束',
  }
  return status ? labels[status] || status : '-'
}

export function formatRecordStatus(status?: string) {
  const labels: Record<string, string> = {
    DOING: '进行中',
    SUBMITTED: '已提交',
  }
  return status ? labels[status] || status : '-'
}

export function formatQuestionType(type?: QuestionType | '') {
  const labels: Record<QuestionType, string> = {
    SINGLE: '单选题',
    MULTIPLE: '多选题',
    JUDGE: '判断题',
    FILL: '填空题',
  }
  return type ? labels[type] : '-'
}

export function formatDifficulty(difficulty?: QuestionDifficulty | '') {
  const labels: Record<QuestionDifficulty, string> = {
    EASY: '简单',
    NORMAL: '普通',
    HARD: '困难',
  }
  return difficulty ? labels[difficulty] : '-'
}
