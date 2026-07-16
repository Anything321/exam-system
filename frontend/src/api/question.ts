import request from '@/api/request'
import type { QuestionFormPayload, QuestionItem, QuestionPage, QuestionQuery } from '@/types/question'

export function getQuestionPage(params: QuestionQuery) {
  return request.get<QuestionPage, QuestionPage>('/admin/questions/page', { params })
}

export function createQuestion(data: QuestionFormPayload) {
  return request.post<void, void>('/admin/questions', data)
}

export function getQuestionDetail(id: string) {
  return request.get<QuestionItem, QuestionItem>(`/admin/questions/${id}`)
}

export function updateQuestion(id: string, data: QuestionFormPayload) {
  return request.put<void, void>(`/admin/questions/${id}`, data)
}

export function deleteQuestion(id: string) {
  return request.delete<void, void>(`/admin/questions/${id}`)
}
