import request from '@/api/request'
import type {
  StudentCreateForm,
  StudentPage,
  StudentQueryParams,
  StudentUpdateForm,
} from '@/types/adminStudent'

export function getStudentPage(params: StudentQueryParams) {
  return request.get<StudentPage, StudentPage>('/admin/students/page', { params })
}

export function createStudent(data: StudentCreateForm) {
  return request.post<void, void>('/admin/students', data)
}

export function updateStudent(studentId: string, data: StudentUpdateForm) {
  return request.put<void, void>(`/admin/students/${studentId}`, data)
}

export function updateStudentStatus(studentId: string, status: number) {
  return request.put<void, void>(`/admin/students/${studentId}/status`, { status })
}

export function resetStudentPassword(studentId: string) {
  return request.put<void, void>(`/admin/students/${studentId}/password/reset`)
}

export function deleteStudent(studentId: string) {
  return request.delete<void, void>(`/admin/students/${studentId}`)
}
