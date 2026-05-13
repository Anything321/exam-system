import { defineStore } from 'pinia'

import request, { TOKEN_KEY } from '@/api/request'
import type { CurrentUser, LoginPayload, LoginResponse, UserRole } from '@/types/auth'

interface UserState {
  token: string
  userId: string | null
  username: string
  realName: string
  role: UserRole | ''
}

const USER_STORAGE_KEY = 'exam-system-user'

function readStoredUser(): Omit<UserState, 'token'> {
  const raw = localStorage.getItem(USER_STORAGE_KEY)
  if (!raw) {
    return {
      userId: null,
      username: '',
      realName: '',
      role: '',
    }
  }

  try {
    return JSON.parse(raw) as Omit<UserState, 'token'>
  } catch {
    localStorage.removeItem(USER_STORAGE_KEY)
    return {
      userId: null,
      username: '',
      realName: '',
      role: '',
    }
  }
}

export const useUserStore = defineStore('user', {
  state: (): UserState => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    ...readStoredUser(),
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.token),
  },
  actions: {
    persistUser() {
      localStorage.setItem(
        USER_STORAGE_KEY,
        JSON.stringify({
          userId: this.userId,
          username: this.username,
          realName: this.realName,
          role: this.role,
        }),
      )
    },
    applyUser(user: CurrentUser | LoginResponse) {
      this.userId = user.userId
      this.username = user.username
      this.realName = user.realName
      this.role = user.role
      this.persistUser()
    },
    async login(payload: LoginPayload) {
      const result = await request.post<LoginResponse, LoginResponse>('/auth/login', payload)
      this.token = result.token
      localStorage.setItem(TOKEN_KEY, result.token)
      this.applyUser(result)
      return result
    },
    async getCurrentUser() {
      const result = await request.get<CurrentUser, CurrentUser>('/auth/current-user')
      this.applyUser(result)
      return result
    },
    logout() {
      this.token = ''
      this.userId = null
      this.username = ''
      this.realName = ''
      this.role = ''
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_STORAGE_KEY)
    },
  },
})
