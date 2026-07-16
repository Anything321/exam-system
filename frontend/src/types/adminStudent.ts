export interface StudentVO {
  id: string
  username: string
  realName?: string
  studentNo?: string
  phone?: string
  email?: string
  role?: string
  status?: number
  createTime?: string
  updateTime?: string
}

export interface StudentQueryParams {
  current: number
  size: number
  username?: string
  realName?: string
  studentNo?: string
  status?: number | ''
}

export interface StudentPage {
  records: StudentVO[]
  total: number | string
  current?: number | string
  size?: number | string
}

export interface StudentCreateForm {
  username: string
  password?: string
  realName: string
  studentNo?: string
  phone?: string
  email?: string
  status: number
}

export interface StudentUpdateForm {
  realName: string
  studentNo?: string
  phone?: string
  email?: string
  status: number
}
