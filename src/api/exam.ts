import request from '@/api/request'
import type { ExamFormPayload, ExamItem, ExamPage, ExamQuery } from '@/types/exam'

export function getExamPage(params: ExamQuery) {
  return request.get<ExamPage, ExamPage>('/admin/exams/page', { params })
}

export function createExam(data: ExamFormPayload) {
  return request.post<void, void>('/admin/exams', data)
}

export function updateExam(id: string, data: ExamFormPayload) {
  return request.put<void, void>(`/admin/exams/${id}`, data)
}

export function getExamDetail(id: string) {
  return request.get<ExamItem, ExamItem>(`/admin/exams/${id}`)
}

export function publishExam(id: string) {
  return request.post<void, void>(`/admin/exams/${id}/publish`)
}

export function finishExam(id: string) {
  return request.post<void, void>(`/admin/exams/${id}/finish`)
}
