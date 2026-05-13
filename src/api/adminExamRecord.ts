import request from '@/api/request'
import type {
  AdminExamRecordDetail,
  AdminExamRecordPage,
  AdminExamRecordQuery,
} from '@/types/adminExamRecord'

export function getAdminExamRecordPage(examId: string, params: AdminExamRecordQuery) {
  return request.get<AdminExamRecordPage, AdminExamRecordPage>(`/admin/exams/${examId}/records/page`, { params })
}

export function getAdminExamRecordDetail(recordId: string) {
  return request.get<AdminExamRecordDetail, AdminExamRecordDetail>(`/admin/exams/records/${recordId}`)
}
