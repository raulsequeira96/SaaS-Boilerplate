import api from '@/lib/api'
import type { AuthTokens, LoginPayload, RegisterPayload } from '@/types/auth.types'

export const authService = {
  login: (payload: LoginPayload) =>
    api.post<AuthTokens>('/auth/login', payload).then((r) => r.data),

  register: (payload: RegisterPayload) =>
    api.post<AuthTokens>('/auth/register', payload).then((r) => r.data),
}
