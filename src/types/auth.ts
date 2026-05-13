export type UserRole = 'ADMIN' | 'TEACHER' | 'STUDENT'

export interface LoginPayload {
  username: string
  password: string
}

export interface LoginResponse {
  token: string
  userId: string
  username: string
  realName: string
  role: UserRole
}

export interface CurrentUser {
  userId: string
  username: string
  realName: string
  role: UserRole
}
