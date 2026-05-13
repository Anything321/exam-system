import request from '@/api/request'
import type {
  SaveStudentExamAnswersPayload,
  StartStudentExamResponse,
  StudentExamPaper,
  StudentExamPage,
  StudentExamQuery,
  StudentExamResult,
} from '@/types/studentExam'

export function getStudentExamPage(params: StudentExamQuery) {
  return request.get<StudentExamPage, StudentExamPage>('/student/exams/page', { params })
}

export function startStudentExam(examId: string) {
  return request.post<StartStudentExamResponse, StartStudentExamResponse>(`/student/exams/${examId}/start`)
}

export function getStudentExamPaper(recordId: string) {
  return request.get<StudentExamPaper, StudentExamPaper>(`/student/exams/records/${recordId}/paper`)
}

export function saveStudentExamAnswers(recordId: string, data: SaveStudentExamAnswersPayload) {
  return request.put<void, void>(`/student/exams/records/${recordId}/answers`, data)
}

export function submitStudentExam(recordId: string) {
  return request.post<void, void>(`/student/exams/records/${recordId}/submit`)
}

export function getStudentExamResult(recordId: string) {
  return request.get<StudentExamResult, StudentExamResult>(`/student/exams/records/${recordId}/result`)
}
